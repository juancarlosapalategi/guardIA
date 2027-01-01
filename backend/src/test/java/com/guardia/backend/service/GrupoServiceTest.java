package com.guardia.backend.service;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.GrupoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class GrupoServiceTest {

    @Mock
    private GrupoRepository grupoRepository;

    @InjectMocks
    private GrupoService grupoService;

    @Test
    void crearRechazaUnNombreRepetido() {
        when(grupoRepository.existsByNombre("1A")).thenReturn(true);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> grupoService.crear("1A", "ESO"));

        assertEquals("El grupo ya existe", e.getMessage());
        verify(grupoRepository, never()).save(any());
    }

    @Test
    void crearQuitaLosEspaciosYDejaElGrupoActivo() {
        when(grupoRepository.existsByNombre("1A")).thenReturn(false);
        when(grupoRepository.save(any(Grupo.class))).thenAnswer(i -> i.getArgument(0));

        Grupo grupo = grupoService.crear(" 1A ", " ESO ");

        assertEquals("1A", grupo.getNombre());
        assertEquals("ESO", grupo.getEtapa());
        assertTrue(grupo.isActivo());
    }

    @Test
    void modificarUnGrupoInexistenteEsNoEncontrado() {
        when(grupoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> grupoService.modificar(99L, "1A", "ESO"));
    }

    @Test
    void modificarRechazaElNombreDeOtroGrupo() {
        when(grupoRepository.findById(1L)).thenReturn(Optional.of(grupo(1L, "1A")));
        when(grupoRepository.findByNombre("2A")).thenReturn(Optional.of(grupo(2L, "2A")));

        assertThrows(IllegalArgumentException.class,
                () -> grupoService.modificar(1L, "2A", "ESO"));
        verify(grupoRepository, never()).save(any());
    }

    @Test
    void modificarPermiteCambiarSoloLasMayusculasDelPropioNombre() {
        Grupo propio = grupo(1L, "1a");
        when(grupoRepository.findById(1L)).thenReturn(Optional.of(propio));
        when(grupoRepository.findByNombre("1A")).thenReturn(Optional.of(propio));
        when(grupoRepository.save(any(Grupo.class))).thenAnswer(i -> i.getArgument(0));

        Grupo grupo = grupoService.modificar(1L, "1A", "ESO");

        assertEquals("1A", grupo.getNombre());
    }

    // La BD no distingue tildes: «Musica» y «Música» son el mismo nombre para ella,
    // pero el grupo que lo tiene es este mismo.
    @Test
    void modificarPermiteCambiarSoloLasTildesDelPropioNombre() {
        Grupo propio = grupo(1L, "Musica");
        when(grupoRepository.findById(1L)).thenReturn(Optional.of(propio));
        when(grupoRepository.findByNombre("Música")).thenReturn(Optional.of(propio));
        when(grupoRepository.save(any(Grupo.class))).thenAnswer(i -> i.getArgument(0));

        Grupo grupo = grupoService.modificar(1L, "Música", "ESO");

        assertEquals("Música", grupo.getNombre());
    }

    @Test
    void modificarRechazaElNombreDeOtroGrupoConOtrasTildes() {
        when(grupoRepository.findById(1L)).thenReturn(Optional.of(grupo(1L, "1A")));
        when(grupoRepository.findByNombre("Música")).thenReturn(Optional.of(grupo(2L, "Musica")));

        assertThrows(IllegalArgumentException.class,
                () -> grupoService.modificar(1L, "Música", "ESO"));
        verify(grupoRepository, never()).save(any());
    }

    @Test
    void activarYDesactivarUnGrupoInexistenteSonNoEncontrado() {
        when(grupoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> grupoService.activar(99L));
        assertThrows(NoEncontradoException.class, () -> grupoService.desactivar(99L));
        verify(grupoRepository, never()).save(any());
    }

    @Test
    void desactivarYActivarCambianElEstado() {
        Grupo grupo = grupo("1A");
        when(grupoRepository.findById(1L)).thenReturn(Optional.of(grupo));

        grupoService.desactivar(1L);
        assertFalse(grupo.isActivo());

        grupoService.activar(1L);
        assertTrue(grupo.isActivo());
    }

    private Grupo grupo(String nombre) {
        return grupo(1L, nombre);
    }

    private Grupo grupo(Long id, String nombre) {
        Grupo grupo = new Grupo();
        grupo.setId(id);
        grupo.setNombre(nombre);
        grupo.setEtapa("ESO");
        grupo.setActivo(true);
        return grupo;
    }
}
