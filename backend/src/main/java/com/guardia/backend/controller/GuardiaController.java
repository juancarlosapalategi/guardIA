package com.guardia.backend.controller;

import com.guardia.backend.dto.AsignarGuardiaDTO;
import com.guardia.backend.dto.CambiarGuardiaDTO;
import com.guardia.backend.dto.GuardiaDTO;
import com.guardia.backend.dto.GuardiasDelDiaDTO;
import com.guardia.backend.dto.ProfesorDTO;
import com.guardia.backend.entity.Guardia;
import com.guardia.backend.service.CoberturaService;
import com.guardia.backend.service.GuardiaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @PostMapping("/guardias")
    @ResponseStatus(HttpStatus.CREATED)
    public GuardiaDTO asignar(@Valid @RequestBody AsignarGuardiaDTO datos) {

        Guardia guardia = guardiaService.asignar(
                datos.coberturaId(), datos.profesorId());

        return GuardiaDTO.desde(guardia);
    }

    @PutMapping("/guardias/{id}")
    public GuardiaDTO cambiarProfesor(@PathVariable Long id,
                                      @Valid @RequestBody CambiarGuardiaDTO datos) {

        Guardia guardia = guardiaService.modificar(id, datos.profesorId());

        return GuardiaDTO.desde(guardia);
    }

    // La cobertura vuelve a pendiente
    @PostMapping("/guardias/{id}/cancelar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Long id) {
        guardiaService.cancelar(id);
    }
}
