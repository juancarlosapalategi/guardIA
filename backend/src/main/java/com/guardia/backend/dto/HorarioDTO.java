package com.guardia.backend.dto;

import com.guardia.backend.entity.Horario;

import java.time.LocalTime;

public record HorarioDTO(Long id, ProfesorDTO profesor, GrupoDTO grupo,
                         int diaSemana, LocalTime horaInicio,
                         LocalTime horaFin, String materia) {

    public static HorarioDTO desde(Horario h) {
        return new HorarioDTO(h.getId(), ProfesorDTO.desde(h.getProfesor()),
                GrupoDTO.desde(h.getGrupo()), h.getDiaSemana(),
                h.getHoraInicio(), h.getHoraFin(), h.getMateria());
    }
}
