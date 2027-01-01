package com.guardia.backend.dto;

import com.guardia.backend.entity.Guardia;

public record GuardiaDTO(Long id, String estado, ProfesorDTO profesor,
                         CoberturaDTO cobertura) {

    public static GuardiaDTO desde(Guardia guardia) {
        return new GuardiaDTO(guardia.getId(), guardia.getEstado(),
                ProfesorDTO.desde(guardia.getProfesor()),
                CoberturaDTO.desde(guardia.getCobertura()));
    }
}
