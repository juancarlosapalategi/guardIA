package com.guardia.backend.controller;

import com.guardia.backend.dto.EstadisticaGuardiasDTO;
import com.guardia.backend.service.GuardiaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

// Jefatura: estadísticas
@RestController
@RequestMapping("/api/admin/estadisticas")
public class EstadisticasController {

    private final GuardiaService guardiaService;

    public EstadisticasController(GuardiaService guardiaService) {
        this.guardiaService = guardiaService;
    }

    @GetMapping("/guardias")
    public List<EstadisticaGuardiasDTO> guardias(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {

        return guardiaService.estadisticas(desde, hasta)
                .stream()
                .map(EstadisticaGuardiasDTO::desde)
                .toList();
    }
}
