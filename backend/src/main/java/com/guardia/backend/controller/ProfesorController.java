package com.guardia.backend.controller;

import com.guardia.backend.dto.ProfesorDTO;
import com.guardia.backend.dto.ProfesorFormDTO;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.ProfesorService;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// Jefatura: profesores del centro. Nunca se devuelve la contraseña (ProfesorDTO no la tiene)
@RestController
@RequestMapping("/api/admin/profesores")
public class ProfesorController {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

    private final ProfesorService profesorService;
    private final GuardiaService guardiaService;

    public ProfesorController(ProfesorService profesorService,
                              GuardiaService guardiaService) {
        this.profesorService = profesorService;
        this.guardiaService = guardiaService;
    }

    @GetMapping
    public List<ProfesorDTO> listar() {
        return profesorService.listar()
                .stream()
                .map(ProfesorDTO::desde)
                .toList();
    }

    @GetMapping("/{id}")
    public ProfesorDTO ver(@PathVariable Long id) {
        return ProfesorDTO.desde(profesorService.buscarPorId(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfesorDTO crear(@Valid @RequestBody ProfesorFormDTO datos) {
        return ProfesorDTO.desde(profesorService.crear(
                datos.nombre(), datos.apellidos(),
                datos.email(), datos.password()));
    }

    @PutMapping("/{id}")
    public ProfesorDTO editar(@PathVariable Long id,
                              @Valid @RequestBody ProfesorFormDTO datos) {

        return ProfesorDTO.desde(profesorService.modificar(id,
                datos.nombre(), datos.apellidos(),
                datos.email(), datos.password()));
    }

    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@PathVariable Long id) {
        profesorService.activar(id);
    }

    // Además de desactivarlo, se cancelan sus guardias desde hoy (en Madrid)
    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        guardiaService.desactivarProfesor(id, LocalDate.now(ZONA));
    }
}
