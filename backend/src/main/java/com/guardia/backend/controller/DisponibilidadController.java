package com.guardia.backend.controller;

import com.guardia.backend.dto.DisponibilidadDTO;
import com.guardia.backend.dto.DisponibilidadFormDTO;
import com.guardia.backend.entity.Disponibilidad;
import com.guardia.backend.service.DisponibilidadService;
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

// Jefatura: horas no lectivas en las que cada profesor puede hacer guardias
@RestController
@RequestMapping("/api/admin/disponibilidades")
public class DisponibilidadController {

    private final DisponibilidadService disponibilidadService;

    public DisponibilidadController(DisponibilidadService disponibilidadService) {
        this.disponibilidadService = disponibilidadService;
    }

    // Sin profesorId, todas; con profesorId, solo las de ese profesor
    // (si no existe, lista vacía)
    @GetMapping
    public List<DisponibilidadDTO> listar(@RequestParam(required = false) Long profesorId) {

        List<Disponibilidad> disponibilidades = profesorId == null
                ? disponibilidadService.listar()
                : disponibilidadService.listarPorProfesor(profesorId);

        return disponibilidades.stream()
                .map(DisponibilidadDTO::desde)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisponibilidadDTO crear(@Valid @RequestBody DisponibilidadFormDTO datos) {
        return DisponibilidadDTO.desde(
                disponibilidadService.crear(datos.profesorId(), datos.diaSemana(),
                        datos.horaInicio(), datos.horaFin(), datos.tipo()));
    }

    @PutMapping("/{id}")
    public DisponibilidadDTO editar(@PathVariable Long id,
                                    @Valid @RequestBody DisponibilidadFormDTO datos) {

        return DisponibilidadDTO.desde(
                disponibilidadService.modificar(id, datos.profesorId(),
                        datos.diaSemana(), datos.horaInicio(),
                        datos.horaFin(), datos.tipo()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        disponibilidadService.eliminar(id);
    }
}
