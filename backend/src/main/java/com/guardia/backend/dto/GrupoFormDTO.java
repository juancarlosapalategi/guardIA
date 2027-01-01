package com.guardia.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que envía jefatura al crear o editar un grupo: el id y el estado no se envían
public record GrupoFormDTO(
        @NotBlank(message = "Escribe el nombre del grupo")
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres")
        String nombre,
        @NotBlank(message = "Escribe la etapa")
        @Size(max = 50, message = "La etapa no puede superar los 50 caracteres")
        String etapa) {

    public GrupoFormDTO {
        nombre = Textos.limpiar(nombre);
        etapa = Textos.limpiar(etapa);
    }
}
