package com.guardia.backend.dto;

import jakarta.validation.constraints.NotNull;

// Lo que envía jefatura al asignar una cobertura pendiente a un profesor
public record AsignarGuardiaDTO(
        @NotNull(message = "Selecciona una cobertura") Long coberturaId,
        @NotNull(message = "Selecciona un profesor") Long profesorId) {
}
