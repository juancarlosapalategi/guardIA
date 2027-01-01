package com.guardia.backend.dto;

import com.guardia.backend.entity.Cobertura;

import java.time.LocalDate;
import java.time.LocalTime;

public record CoberturaDTO(Long id, Long ausenciaId, LocalDate fecha,
                           GrupoDTO grupo, String materia,
                           LocalTime horaInicio, LocalTime horaFin,
                           String estado, ProfesorDTO profesorAusente) {

    public static CoberturaDTO desde(Cobertura cobertura) {
        var ausencia = cobertura.getAusencia();
        return new CoberturaDTO(cobertura.getId(), ausencia.getId(),
                ausencia.getFecha(), GrupoDTO.desde(cobertura.getGrupo()),
                cobertura.getMateria(), cobertura.getHoraInicio(),
                cobertura.getHoraFin(), cobertura.getEstado(),
                ProfesorDTO.desde(ausencia.getProfesor()));
    }
}
