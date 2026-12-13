package com.guardia.backend.controller;

import com.guardia.backend.dto.UsuarioDTO;
import com.guardia.backend.service.ProfesorService;
import com.guardia.backend.service.UsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final ProfesorService profesorService;

    public AuthController(UsuarioService usuarioService,
                          ProfesorService profesorService) {

        this.usuarioService = usuarioService;
        this.profesorService = profesorService;
    }

    // La app lo usa para hacer el login y saber qué zona abrir
    @GetMapping("/yo")
    public UsuarioDTO yo(Principal principal) {

        String email = principal.getName();

        return UsuarioDTO.desde(usuarioService.buscarPorEmail(email),
                profesorService.buscarPorEmail(email));
    }
}
