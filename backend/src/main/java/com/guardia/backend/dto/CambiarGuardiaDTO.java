package com.guardia.backend.dto;

import jakarta.validation.constraints.NotNull;

// Lo que envía jefatura al pasar una guardia asignada a otro profesor
public record CambiarGuardiaDTO(
        @NotNull(message = "Selecciona un profesor") Long profesorId) {
}
