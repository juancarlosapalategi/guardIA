package com.guardia.backend.controller;

import com.guardia.backend.dto.ErrorDTO;
import com.guardia.backend.exception.NoEncontradoException;
import org.hibernate.exception.SnapshotIsolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.lang.reflect.RecordComponent;
import java.util.Set;

// Traduce las excepciones de cualquier controlador a {"mensaje": "..."}.
// El 401 y el 403 los responde SecurityConfig con el mismo formato.
@RestControllerAdvice
public class ApiErrores {

    private static final Logger log = LoggerFactory.getLogger(ApiErrores.class);

    // Reglas de negocio: los servicios ya lanzan el mensaje en español
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDTO datoNoValido(IllegalArgumentException e) {
        return new ErrorDTO(e.getMessage());
    }

    @ExceptionHandler(NoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDTO noEncontrado(NoEncontradoException e) {
        return new ErrorDTO(e.getMessage());
    }

    // Falla una anotación de validación de un DTO de entrada (@Valid).
    // Hibernate Validator no da los errores en un orden fijo: se devuelve el del
    // primer campo con error según el orden del record, que es el del formulario.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDTO validacion(MethodArgumentNotValidException e) {

        BindingResult resultado = e.getBindingResult();
        Object datos = resultado.getTarget();

        if (datos != null && datos.getClass().isRecord()) {
            for (RecordComponent campo : datos.getClass().getRecordComponents()) {
                FieldError error = resultado.getFieldError(campo.getName());
                if (error != null) {
                    return new ErrorDTO(error.getDefaultMessage());
                }
            }
        }

        return new ErrorDTO(resultado.getAllErrors().get(0).getDefaultMessage());
    }

    // JSON mal formado, un número donde no toca ("1", 1.5, 1e2), o un parámetro
    // de la URL con otro tipo (?fecha=abc)
    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDTO formatoIncorrecto() {
        return new ErrorDTO("Datos con formato incorrecto");
    }

    // Dos peticiones a la vez sobre los mismos datos: la BD rechaza una por el
    // UNIQUE (dos altas con el mismo nombre o correo) o por un bloqueo cruzado
    // (dos asignaciones de la misma cobertura). Nunca queda nada a medias;
    // al reintentar, la app recibe el 400 de la regla de negocio.
    @ExceptionHandler({DataIntegrityViolationException.class,
            ConcurrencyFailureException.class})
    public ResponseEntity<ErrorDTO> conflicto(Exception e) {
        log.warn("Conflicto con otra petición simultánea: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorDTO("Otra persona ha cambiado estos datos a la vez. Vuelve a intentarlo"));
    }

    // MariaDB 11 avisa con el error 1020 («Record has changed since last read»)
    // cuando otra transacción ha cambiado la fila entre la lectura y la escritura
    // (dos ediciones de lo mismo a la vez). Spring no lo reconoce como conflicto y
    // lo envuelve en JpaSystemException: si es eso, 409; si no, un 500 normal.
    @ExceptionHandler(JpaSystemException.class)
    public ResponseEntity<ErrorDTO> errorDeJpa(JpaSystemException e) {

        if (e.getCause() instanceof SnapshotIsolationException) {
            return conflicto(e);
        }

        return inesperado(e);
    }

    // Ruta que no existe dentro de /api
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDTO rutaNoEncontrada() {
        return new ErrorDTO("Ruta no encontrada");
    }

    // La ruta existe pero no con ese método. La cabecera Allow dice cuáles valen.
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDTO> metodoNoPermitido(HttpRequestMethodNotSupportedException e) {

        Set<HttpMethod> metodos = e.getSupportedHttpMethods();

        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .allow(metodos == null ? new HttpMethod[0] : metodos.toArray(new HttpMethod[0]))
                .body(new ErrorDTO("Método no permitido"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ErrorDTO tipoNoSoportado() {
        return new ErrorDTO("Los datos deben enviarse en JSON");
    }

    // Cualquier otra cosa. Las excepciones de Spring que ya traen su código
    // (406, parámetro obligatorio que falta...) lo conservan; el resto es un
    // fallo nuestro: 500 sin detalles internos y la traza en el log.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> inesperado(Exception e) {

        if (e instanceof ErrorResponse respuesta) {
            return ResponseEntity.status(respuesta.getStatusCode())
                    .body(new ErrorDTO("No se ha podido atender la petición"));
        }

        log.error("Error no controlado", e);

        return ResponseEntity.internalServerError()
                .body(new ErrorDTO("Error interno del servidor"));
    }
}
