package com.guardia.backend.service;

import com.guardia.backend.entity.Usuario;
import com.guardia.backend.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public List<Usuario> listar() {
        return usuarioRepository.findAll();
    }

    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email).orElse(null);
    }

    public boolean existeEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    public void activar(Long id) {
        Usuario usuario = buscarPorId(id);

        if (usuario != null) {
            usuario.setActivo(true);
            usuarioRepository.save(usuario);
        }
    }

    public void desactivar(Long id) {
        Usuario usuario = buscarPorId(id);

        if (usuario != null) {
            usuario.setActivo(false);
            usuarioRepository.save(usuario);
        }
    }
}