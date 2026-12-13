package com.guardia.backend.dto;

import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;

// Datos del usuario autenticado. profesorId es null para el admin
public record UsuarioDTO(Long id, String nombre, String apellidos,
                         String email, String rol, Long profesorId) {

    public static UsuarioDTO desde(Usuario usuario, Profesor profesor) {
        return new UsuarioDTO(usuario.getId(), usuario.getNombre(),
                usuario.getApellidos(), usuario.getEmail(), usuario.getRol(),
                profesor == null ? null : profesor.getId());
    }
}
