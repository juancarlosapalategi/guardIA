package com.guardia.backend.dto;

import com.guardia.backend.repository.ConteoGuardias;

public record EstadisticaGuardiasDTO(ProfesorDTO profesor, long guardias) {

    public static EstadisticaGuardiasDTO desde(ConteoGuardias conteo) {
        return new EstadisticaGuardiasDTO(
                ProfesorDTO.desde(conteo.profesor()), conteo.guardias());
    }
}
