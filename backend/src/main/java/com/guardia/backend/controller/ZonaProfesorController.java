package com.guardia.backend.controller;

import com.guardia.backend.dto.AusenciaDTO;
import com.guardia.backend.dto.GuardiaDTO;
import com.guardia.backend.dto.HorarioDTO;
import com.guardia.backend.dto.NuevaAusenciaDTO;
import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.service.AusenciaService;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.HorarioService;
import com.guardia.backend.service.ProfesorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// Siempre sobre el profesor autenticado: ninguna ruta recibe un profesorId
@RestController
@RequestMapping("/api/profesor")
public class ZonaProfesorController {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    private final ProfesorService profesorService;
    private final HorarioService horarioService;
    private final GuardiaService guardiaService;
    private final AusenciaService ausenciaService;

    public ZonaProfesorController(ProfesorService profesorService,
                                  HorarioService horarioService,
                                  GuardiaService guardiaService,
                                  AusenciaService ausenciaService) {

        this.profesorService = profesorService;
        this.horarioService = horarioService;
        this.guardiaService = guardiaService;
        this.ausenciaService = ausenciaService;
    }

    @GetMapping("/horario")
    public List<HorarioDTO> horario(Principal principal) {

        Long profesorId = profesorActual(principal).getId();

        return horarioService.listarPorProfesor(profesorId)
                .stream()
                .map(HorarioDTO::desde)
                .toList();
    }

    @GetMapping("/guardias")
    public List<GuardiaDTO> guardias(Principal principal) {

        Long profesorId = profesorActual(principal).getId();

        return guardiaService.listarAsignadasPorProfesor(profesorId)
                .stream()
                .map(GuardiaDTO::desde)
                .toList();
    }

    @GetMapping("/ausencias")
    public List<AusenciaDTO> ausencias(Principal principal) {

        Long profesorId = profesorActual(principal).getId();

        return ausenciaService.listarPorProfesor(profesorId)
                .stream()
                .map(AusenciaDTO::desde)
                .toList();
    }

    @PostMapping("/ausencias")
    @ResponseStatus(HttpStatus.CREATED)
    public AusenciaDTO registrarAusencia(Principal principal,
                                         @Valid @RequestBody NuevaAusenciaDTO datos) {

        Ausencia ausencia = ausenciaService.registrar(
                profesorActual(principal).getId(),
                datos.fecha(), datos.horaInicio(), datos.horaFin(),
                datos.observaciones(), LocalDate.now(ZONA));

        return AusenciaDTO.desde(ausencia);
    }

    private Profesor profesorActual(Principal principal) {

        Profesor profesor =
                profesorService.buscarPorEmail(principal.getName());

        if (profesor == null) {
            throw new NoEncontradoException("Profesor no encontrado");
        }

        return profesor;
    }
}
