package com.guardia.backend.controller;

import com.guardia.backend.dto.ErrorDTO;
import com.guardia.backend.exception.NoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

// Traduce las excepciones de cualquier controlador a {"mensaje": "..."}.
// El 401 y el 403 los responde Spring Security, no pasan por aquí.
@RestControllerAdvice
public class ApiErrores {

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

    // Falla una anotación de validación de un DTO de entrada (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDTO validacion(MethodArgumentNotValidException e) {
        return new ErrorDTO(e.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }

    // JSON mal formado, o un parámetro de la URL con otro tipo (?fecha=abc)
    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorDTO formatoIncorrecto() {
        return new ErrorDTO("Datos con formato incorrecto");
    }
}
