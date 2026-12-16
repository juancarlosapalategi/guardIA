package com.guardia.backend.dto;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;

import java.time.LocalDate;
import java.time.LocalTime;

// fecha y profesorAusente salen de la ausencia
public record CoberturaDTO(Long id, Long ausenciaId, LocalDate fecha,
                           GrupoDTO grupo, String materia,
                           LocalTime horaInicio, LocalTime horaFin,
                           String estado, ProfesorDTO profesorAusente) {

    public static CoberturaDTO desde(Cobertura c) {
        Ausencia ausencia = c.getAusencia();
        return new CoberturaDTO(c.getId(), ausencia.getId(), ausencia.getFecha(),
                GrupoDTO.desde(c.getGrupo()), c.getMateria(),
                c.getHoraInicio(), c.getHoraFin(), c.getEstado(),
                ProfesorDTO.desde(ausencia.getProfesor()));
    }
}
