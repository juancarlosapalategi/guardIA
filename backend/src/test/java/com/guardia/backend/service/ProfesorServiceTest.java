package com.guardia.backend.service;

import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.ProfesorRepository;
import com.guardia.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfesorServiceTest {

    @Mock
    private ProfesorRepository profesorRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ProfesorService profesorService;

    @Test
    void buscarPorIdDeUnProfesorInexistenteEsNoEncontrado() {
        when(profesorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> profesorService.buscarPorId(99L));
    }

    @Test
    void crearRechazaUnCorreoRepetido() {
        when(usuarioRepository.existsByEmail("ana@centro.es")).thenReturn(true);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> profesorService.crear("Ana", "Pérez", "ana@centro.es", "clave"));

        assertEquals("El correo ya está registrado", e.getMessage());
        verify(profesorRepository, never()).save(any());
    }

    @Test
    void crearExigeContrasena() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> profesorService.crear("Ana", "Pérez", "ana@centro.es", " "));

        assertEquals("La contraseña es obligatoria", e.getMessage());
        verify(profesorRepository, never()).save(any());
    }

    @Test
    void crearGuardaLaContrasenaCifradaYDejaAlProfesorActivo() {
        when(passwordEncoder.encode("clave")).thenReturn("hash");
        when(profesorRepository.save(any(Profesor.class))).thenAnswer(i -> i.getArgument(0));

        Profesor profesor = profesorService.crear(
                " Ana ", " Pérez ", " ana@centro.es ", "clave");

        Usuario usuario = profesor.getUsuario();
        assertEquals("Ana", usuario.getNombre());
        assertEquals("Pérez", usuario.getApellidos());
        assertEquals("ana@centro.es", usuario.getEmail());
        assertEquals("hash", usuario.getPassword());
        assertEquals("PROFESOR", usuario.getRol());
        assertTrue(usuario.isActivo());
    }

    @Test
    void modificarUnProfesorInexistenteEsNoEncontrado() {
        when(profesorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> profesorService.modificar(99L, "Ana", "Pérez", "ana@centro.es", null));
    }

    @Test
    void modificarRechazaElCorreoDeOtroUsuario() {
        when(profesorRepository.findById(1L)).thenReturn(Optional.of(profesor("ana@centro.es")));
        when(usuarioRepository.existsByEmail("luis@centro.es")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> profesorService.modificar(1L, "Ana", "Pérez", "luis@centro.es", null));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void modificarSinContrasenaConservaLaActual() {
        Profesor profesor = profesor("ana@centro.es");
        when(profesorRepository.findById(1L)).thenReturn(Optional.of(profesor));

        profesorService.modificar(1L, "Ana María", "Pérez", "ana@centro.es", "");

        assertEquals("Ana María", profesor.getUsuario().getNombre());
        assertEquals("hash", profesor.getUsuario().getPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void modificarConContrasenaLaCifra() {
        Profesor profesor = profesor("ana@centro.es");
        when(profesorRepository.findById(1L)).thenReturn(Optional.of(profesor));
        when(passwordEncoder.encode("nueva")).thenReturn("hash2");

        profesorService.modificar(1L, "Ana", "Pérez", "ana@centro.es", "nueva");

        assertEquals("hash2", profesor.getUsuario().getPassword());
    }

    @Test
    void activarYDesactivarUnProfesorInexistenteSonNoEncontrado() {
        when(profesorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> profesorService.activar(99L));
        assertThrows(NoEncontradoException.class, () -> profesorService.desactivar(99L));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void desactivarYActivarCambianElEstado() {
        Profesor profesor = profesor("ana@centro.es");
        when(profesorRepository.findById(1L)).thenReturn(Optional.of(profesor));

        profesorService.desactivar(1L);
        assertFalse(profesor.getUsuario().isActivo());

        profesorService.activar(1L);
        assertTrue(profesor.getUsuario().isActivo());
    }

    private Profesor profesor(String email) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Ana");
        usuario.setApellidos("Pérez");
        usuario.setEmail(email);
        usuario.setPassword("hash");
        usuario.setRol("PROFESOR");
        usuario.setActivo(true);

        Profesor profesor = new Profesor();
        profesor.setUsuario(usuario);
        return profesor;
    }
}
