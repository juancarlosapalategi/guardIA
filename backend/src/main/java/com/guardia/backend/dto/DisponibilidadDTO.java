package com.guardia.backend.dto;

import com.guardia.backend.entity.Disponibilidad;

import java.time.LocalTime;

public record DisponibilidadDTO(Long id, ProfesorDTO profesor, int diaSemana,
                                LocalTime horaInicio, LocalTime horaFin,
                                String tipo) {

    public static DisponibilidadDTO desde(Disponibilidad d) {
        return new DisponibilidadDTO(d.getId(), ProfesorDTO.desde(d.getProfesor()),
                d.getDiaSemana(), d.getHoraInicio(), d.getHoraFin(), d.getTipo());
    }
}
