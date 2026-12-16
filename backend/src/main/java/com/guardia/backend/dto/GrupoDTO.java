package com.guardia.backend.dto;

import com.guardia.backend.entity.Grupo;

public record GrupoDTO(Long id, String nombre, String etapa, boolean activo) {

    public static GrupoDTO desde(Grupo grupo) {
        return new GrupoDTO(grupo.getId(), grupo.getNombre(),
                grupo.getEtapa(), grupo.isActivo());
    }
}
