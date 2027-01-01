package com.guardia.backend.dto;

import com.guardia.backend.entity.Horario;

import java.time.LocalTime;

public record HorarioDTO(Long id, ProfesorDTO profesor, GrupoDTO grupo,
                         int diaSemana, LocalTime horaInicio,
                         LocalTime horaFin, String materia) {

    public static HorarioDTO desde(Horario horario) {
        return new HorarioDTO(horario.getId(),
                ProfesorDTO.desde(horario.getProfesor()),
                GrupoDTO.desde(horario.getGrupo()),
                horario.getDiaSemana(), horario.getHoraInicio(),
                horario.getHoraFin(), horario.getMateria());
    }
}
