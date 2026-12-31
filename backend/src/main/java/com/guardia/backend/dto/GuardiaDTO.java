package com.guardia.backend.dto;

import com.guardia.backend.entity.Guardia;

public record GuardiaDTO(Long id, String estado, ProfesorDTO profesor,
                         CoberturaDTO cobertura) {

    public static GuardiaDTO desde(Guardia g) {
        return new GuardiaDTO(g.getId(), g.getEstado(),
                ProfesorDTO.desde(g.getProfesor()),
                CoberturaDTO.desde(g.getCobertura()));
    }
}
