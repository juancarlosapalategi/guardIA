package com.guardia.backend.controller;

import com.guardia.backend.dto.AusenciaDTO;
import com.guardia.backend.dto.NuevaAusenciaAdminDTO;
import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.service.AusenciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// Jefatura: ausencias de cualquier profesor
@RestController
@RequestMapping("/api/admin/ausencias")
public class AusenciaController {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    private final AusenciaService ausenciaService;

    public AusenciaController(AusenciaService ausenciaService) {
        this.ausenciaService = ausenciaService;
    }

    @GetMapping
    public List<AusenciaDTO> listar(
            @RequestParam(required = false) String estado) {

        return ausenciaService.listar(estado)
                .stream()
                .map(AusenciaDTO::desde)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AusenciaDTO registrar(@Valid @RequestBody NuevaAusenciaAdminDTO datos) {

        Ausencia ausencia = ausenciaService.registrar(
                datos.profesorId(),
                datos.fecha(), datos.horaInicio(), datos.horaFin(),
                datos.observaciones(), LocalDate.now(ZONA));

        return AusenciaDTO.desde(ausencia);
    }

    // ?asignar=true: además asigna las coberturas a su primer candidato (B6.b)
    @PostMapping("/{id}/aceptar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void aceptar(@PathVariable Long id,
                        @RequestParam(defaultValue = "false") boolean asignar) {

        ausenciaService.aceptar(id, asignar);
    }

    @PostMapping("/{id}/rechazar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable Long id) {
        ausenciaService.rechazar(id);
    }
}
