package com.guardia.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

// Lo que envía jefatura al crear o editar una disponibilidad para guardias.
// El rango de diaSemana (1 a 5) y que la hora de inicio sea anterior a la de fin
// los comprueba el servicio. El tipo es texto libre (p. ej. «Guardia»).
public record DisponibilidadFormDTO(
        @NotNull(message = "Selecciona un profesor")
        Long profesorId,
        @NotNull(message = "Selecciona el día")
        Integer diaSemana,
        @NotNull(message = "Selecciona la hora de inicio")
        LocalTime horaInicio,
        @NotNull(message = "Selecciona la hora de fin")
        LocalTime horaFin,
        @NotBlank(message = "Escribe el tipo")
        @Size(max = 50, message = "El tipo no puede superar los 50 caracteres")
        String tipo) {

    public DisponibilidadFormDTO {
        tipo = Textos.limpiar(tipo);
    }
}
