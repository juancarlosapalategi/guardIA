package com.guardia.backend.service;

import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.ProfesorRepository;
import com.guardia.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProfesorService {

    private final ProfesorRepository profesorRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfesorService(ProfesorRepository profesorRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder) {

        this.profesorRepository = profesorRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Profesor> listar() {
        return profesorRepository.findAllByOrderByUsuarioApellidosAsc();
    }

    public List<Profesor> listarActivos() {
        return profesorRepository.findByUsuarioActivoTrue();
    }

    // Si no existe, NoEncontradoException (404)
    public Profesor buscarPorId(Long id) {
        return profesorRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Profesor no encontrado"));
    }

    public Profesor buscarPorEmail(String email) {
        return profesorRepository.findByUsuarioEmail(email).orElse(null);
    }

    @Transactional
    public Profesor crear(String nombre, String apellidos,
                          String email, String password) {

        nombre = nombre.strip();
        apellidos = apellidos.strip();
        email = email.strip();

        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("El correo ya está registrado");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }

        Usuario usuario = new Usuario();

        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol("PROFESOR");
        usuario.setActivo(true);

        usuarioRepository.save(usuario);

        Profesor profesor = new Profesor();
        profesor.setUsuario(usuario);

        return profesorRepository.save(profesor);
    }

    @Transactional
    public Profesor modificar(Long id, String nombre,
                              String apellidos, String email,
                              String password) {

        Profesor profesor = buscarPorId(id);

        nombre = nombre.strip();
        apellidos = apellidos.strip();
        email = email.strip();

        Usuario usuario = profesor.getUsuario();

        if (!usuario.getEmail().equalsIgnoreCase(email)
                && usuarioRepository.existsByEmail(email)) {

            throw new IllegalArgumentException("El correo ya está registrado");
        }

        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setEmail(email);

        if (password != null && !password.isBlank()) {
            usuario.setPassword(passwordEncoder.encode(password));
        }

        usuarioRepository.save(usuario);

        return profesor;
    }

    @Transactional
    public void activar(Long id) {
        cambiarEstado(id, true);
    }

    @Transactional
    public void desactivar(Long id) {
        cambiarEstado(id, false);
    }

    private void cambiarEstado(Long id, boolean activo) {

        Usuario usuario = buscarPorId(id).getUsuario();

        usuario.setActivo(activo);
        usuarioRepository.save(usuario);
    }
}