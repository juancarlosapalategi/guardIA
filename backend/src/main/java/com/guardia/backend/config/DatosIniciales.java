package com.guardia.backend.config;

import com.guardia.backend.entity.Usuario;
import com.guardia.backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${GUARDIA_ADMIN_PASSWORD:}")
    private String passwordAdmin;

    public DatosIniciales(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        String email = "admin@guardia.local";

        if (!usuarioRepository.existsByEmail(email)) {

            if (passwordAdmin.isBlank()) {
                throw new IllegalStateException(
                        "Configura GUARDIA_ADMIN_PASSWORD");
            }

            Usuario usuario = new Usuario();

            usuario.setNombre("Administrador");
            usuario.setApellidos("GuardIA");
            usuario.setEmail(email);
            usuario.setPassword(
                    passwordEncoder.encode(passwordAdmin));
            usuario.setRol("ADMIN");
            usuario.setActivo(true);

            usuarioRepository.save(usuario);

            log.info("Administrador inicial creado");
        }
    }
}