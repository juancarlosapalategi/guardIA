package com.guardia.backend.dto;

import com.guardia.backend.entity.Ausencia;

import java.time.LocalDate;
import java.time.LocalTime;

public record AusenciaDTO(Long id, ProfesorDTO profesor, LocalDate fecha,
                          LocalTime horaInicio, LocalTime horaFin,
                          String observaciones, String estado) {

    public static AusenciaDTO desde(Ausencia ausencia) {
        return new AusenciaDTO(ausencia.getId(),
                ProfesorDTO.desde(ausencia.getProfesor()),
                ausencia.getFecha(), ausencia.getHoraInicio(),
                ausencia.getHoraFin(), ausencia.getObservaciones(),
                ausencia.getEstado());
    }
}
