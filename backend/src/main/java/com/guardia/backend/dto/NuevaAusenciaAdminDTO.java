package com.guardia.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

// Lo que envía jefatura al registrar una ausencia para un profesor.
// El id y el estado los pone el backend.
public record NuevaAusenciaAdminDTO(
        @NotNull(message = "Selecciona un profesor") Long profesorId,
        @NotNull(message = "Selecciona una fecha") LocalDate fecha,
        @NotNull(message = "Selecciona la hora de inicio") LocalTime horaInicio,
        @NotNull(message = "Selecciona la hora de fin") LocalTime horaFin,
        @Size(max = 500, message = "Las observaciones no pueden superar los 500 caracteres")
        String observaciones) {

    public NuevaAusenciaAdminDTO {
        observaciones = Textos.limpiarOpcional(observaciones);
    }
}
