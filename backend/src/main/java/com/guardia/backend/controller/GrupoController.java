package com.guardia.backend.controller;

import com.guardia.backend.dto.GrupoDTO;
import com.guardia.backend.dto.GrupoFormDTO;
import com.guardia.backend.service.GrupoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Jefatura: grupos del centro (también sirve de plantilla para los demás)
@RestController
@RequestMapping("/api/admin/grupos")
public class GrupoController {

    private final GrupoService grupoService;

    public GrupoController(GrupoService grupoService) {
        this.grupoService = grupoService;
    }

    @GetMapping
    public List<GrupoDTO> listar() {
        return grupoService.listar()
                .stream()
                .map(GrupoDTO::desde)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GrupoDTO crear(@Valid @RequestBody GrupoFormDTO datos) {
        return GrupoDTO.desde(
                grupoService.crear(datos.nombre(), datos.etapa()));
    }

    @PutMapping("/{id}")
    public GrupoDTO editar(@PathVariable Long id,
                           @Valid @RequestBody GrupoFormDTO datos) {

        return GrupoDTO.desde(
                grupoService.modificar(id, datos.nombre(), datos.etapa()));
    }

    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        grupoService.activar(id);
    }

    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        grupoService.desactivar(id);
    }
}
