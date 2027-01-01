package com.guardia.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que envía jefatura al crear o editar un profesor.
// La contraseña es obligatoria al crear (lo comprueba el servicio) y al editar
// es opcional: vacía o ausente = no cambia. 72 es el máximo que admite BCrypt.
public record ProfesorFormDTO(
        @NotBlank(message = "Escribe el nombre")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,
        @NotBlank(message = "Escribe los apellidos")
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres")
        String apellidos,
        @NotBlank(message = "Escribe el correo")
        @Email(message = "El correo no es válido")
        @Size(max = 150, message = "El correo no puede superar los 150 caracteres")
        String email,
        @Size(max = 72, message = "La contraseña no puede superar los 72 caracteres")
        String password) {

    // La contraseña se deja tal cual: los espacios pueden ser parte de ella
    public ProfesorFormDTO {
        nombre = Textos.limpiar(nombre);
        apellidos = Textos.limpiar(apellidos);
        email = Textos.limpiar(email);
    }
}
