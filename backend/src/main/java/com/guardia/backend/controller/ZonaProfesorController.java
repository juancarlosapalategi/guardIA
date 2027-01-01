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
import java.util.List;

@RestController
@RequestMapping("/api/profesor")
public class ZonaProfesorController {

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
        Profesor profesor = profesorActual(principal);
        return horarioService.listarPorProfesor(profesor.getId()).stream()
                .map(HorarioDTO::desde)
                .toList();
    }

    @GetMapping("/guardias")
    public List<GuardiaDTO> guardias(Principal principal) {
        Profesor profesor = profesorActual(principal);
        return guardiaService.listarAsignadasPorProfesor(profesor.getId())
                .stream()
                .map(GuardiaDTO::desde)
                .toList();
    }

    @GetMapping("/ausencias")
    public List<AusenciaDTO> ausencias(Principal principal) {
        Profesor profesor = profesorActual(principal);
        return ausenciaService.listarPorProfesor(profesor.getId()).stream()
                .map(AusenciaDTO::desde)
                .toList();
    }

    @PostMapping("/ausencias")
    @ResponseStatus(HttpStatus.CREATED)
    public AusenciaDTO registrarAusencia(
            Principal principal,
            @Valid @RequestBody NuevaAusenciaDTO solicitud) {
        Profesor profesor = profesorActual(principal);

        Ausencia ausencia = new Ausencia();
        ausencia.setProfesor(profesor);
        ausencia.setFecha(solicitud.fecha());
        ausencia.setHoraInicio(solicitud.horaInicio());
        ausencia.setHoraFin(solicitud.horaFin());
        ausencia.setObservaciones(solicitud.observaciones());

        return AusenciaDTO.desde(ausenciaService.registrar(ausencia));
    }

    private Profesor profesorActual(Principal principal) {
        Profesor profesor = profesorService.buscarPorEmail(principal.getName());
        if (profesor == null) {
            throw new NoEncontradoException("Profesor no encontrado");
        }
        return profesor;
    }
}
