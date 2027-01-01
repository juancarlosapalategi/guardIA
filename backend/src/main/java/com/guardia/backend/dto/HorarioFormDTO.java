package com.guardia.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

// Lo que envía jefatura al crear o editar una clase del horario.
// El rango de diaSemana (1 a 5) y que la hora de inicio sea anterior a la de fin
// los comprueba el servicio.
public record HorarioFormDTO(
        @NotNull(message = "Selecciona un profesor")
        Long profesorId,
        @NotNull(message = "Selecciona un grupo")
        Long grupoId,
        @NotNull(message = "Selecciona el día")
        Integer diaSemana,
        @NotNull(message = "Selecciona la hora de inicio")
        LocalTime horaInicio,
        @NotNull(message = "Selecciona la hora de fin")
        LocalTime horaFin,
        @NotBlank(message = "Escribe la materia")
        @Size(max = 100, message = "La materia no puede superar los 100 caracteres")
        String materia) {

    public HorarioFormDTO {
        materia = Textos.limpiar(materia);
    }
}
