package com.guardia.backend.dto;

import com.guardia.backend.entity.Ausencia;

import java.time.LocalDate;
import java.time.LocalTime;

public record AusenciaDTO(Long id, ProfesorDTO profesor, LocalDate fecha,
                          LocalTime horaInicio, LocalTime horaFin,
                          String observaciones, String estado) {

    public static AusenciaDTO desde(Ausencia a) {
        return new AusenciaDTO(a.getId(), ProfesorDTO.desde(a.getProfesor()),
                a.getFecha(), a.getHoraInicio(), a.getHoraFin(),
                a.getObservaciones(), a.getEstado());
    }
}
