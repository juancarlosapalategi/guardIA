package com.guardia.backend.controller;

import com.guardia.backend.dto.HorarioDTO;
import com.guardia.backend.dto.HorarioFormDTO;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.service.HorarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Jefatura: clases del horario de cada profesor
@RestController
@RequestMapping("/api/admin/horarios")
public class HorarioController {

    private final HorarioService horarioService;

    public HorarioController(HorarioService horarioService) {
        this.horarioService = horarioService;
    }

    // Sin profesorId, todas las clases; con profesorId, solo las de ese profesor
    // (si no existe, lista vacía)
    @GetMapping
    public List<HorarioDTO> listar(@RequestParam(required = false) Long profesorId) {

        List<Horario> horarios = profesorId == null
                ? horarioService.listar()
                : horarioService.listarPorProfesor(profesorId);

        return horarios.stream()
                .map(HorarioDTO::desde)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HorarioDTO crear(@Valid @RequestBody HorarioFormDTO datos) {
        return HorarioDTO.desde(
                horarioService.crear(datos.profesorId(), datos.grupoId(),
                        datos.diaSemana(), datos.horaInicio(),
                        datos.horaFin(), datos.materia()));
    }

    @PutMapping("/{id}")
    public HorarioDTO editar(@PathVariable Long id,
                             @Valid @RequestBody HorarioFormDTO datos) {

        return HorarioDTO.desde(
                horarioService.modificar(id, datos.profesorId(), datos.grupoId(),
                        datos.diaSemana(), datos.horaInicio(),
                        datos.horaFin(), datos.materia()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        horarioService.eliminar(id);
    }
}
