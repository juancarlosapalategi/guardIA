package com.guardia.backend.dto;

import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;

// id es el del profesor, no el del usuario
public record ProfesorDTO(Long id, String nombre, String apellidos,
                          String email, boolean activo) {

    public static ProfesorDTO desde(Profesor profesor) {
        Usuario usuario = profesor.getUsuario();
        return new ProfesorDTO(profesor.getId(), usuario.getNombre(),
                usuario.getApellidos(), usuario.getEmail(), usuario.isActivo());
    }
}
