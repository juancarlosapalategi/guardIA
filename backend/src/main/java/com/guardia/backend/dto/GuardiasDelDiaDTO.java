package com.guardia.backend.dto;

import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Guardia;

import java.util.List;

// Pantalla de guardias de jefatura: lo que falta por cubrir y lo ya asignado de un día
public record GuardiasDelDiaDTO(List<CoberturaDTO> coberturasPendientes,
                                List<GuardiaDTO> guardias) {

    public static GuardiasDelDiaDTO desde(List<Cobertura> coberturasPendientes,
                                          List<Guardia> guardias) {
        return new GuardiasDelDiaDTO(
                coberturasPendientes.stream().map(CoberturaDTO::desde).toList(),
                guardias.stream().map(GuardiaDTO::desde).toList());
    }
}
