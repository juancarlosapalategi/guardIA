package com.guardia.backend.controller;

import com.guardia.backend.dto.GuardiasDelDiaDTO;
import com.guardia.backend.dto.ProfesorDTO;
import com.guardia.backend.service.CoberturaService;
import com.guardia.backend.service.GuardiaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// Jefatura: coberturas y guardias
@RestController
@RequestMapping("/api/admin")
public class GuardiaController {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    private final GuardiaService guardiaService;
    private final CoberturaService coberturaService;

    public GuardiaController(GuardiaService guardiaService,
                             CoberturaService coberturaService) {

        this.guardiaService = guardiaService;
        this.coberturaService = coberturaService;
    }

    // Sin fecha, la de hoy en Madrid (no la del equipo donde corra el backend)
    @GetMapping("/guardias")
    public GuardiasDelDiaDTO guardiasDelDia(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {

        LocalDate dia = (fecha != null) ? fecha : LocalDate.now(ZONA);

        return GuardiasDelDiaDTO.desde(
                coberturaService.listarPendientesPorFecha(dia),
                guardiaService.listarAsignadasPorFecha(dia));
    }

    // Para asignar una cobertura pendiente
    @GetMapping("/coberturas/{id}/candidatos")
    public List<ProfesorDTO> candidatosDeCobertura(@PathVariable Long id) {

        return guardiaService.buscarCandidatos(id)
                .stream()
                .map(ProfesorDTO::desde)
                .toList();
    }

    // Para cambiar el profesor de una guardia asignada
    @GetMapping("/guardias/{id}/candidatos")
    public List<ProfesorDTO> candidatosDeGuardia(@PathVariable Long id) {

        return guardiaService.buscarCandidatosParaCambiar(id)
                .stream()
                .map(ProfesorDTO::desde)
                .toList();
    }
}
