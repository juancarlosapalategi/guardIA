package com.guardia.backend.service;

import com.guardia.backend.entity.Disponibilidad;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.DisponibilidadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test unitario: sin Spring ni base de datos.
@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    private static final int LUNES = 1;

    @Mock
    private DisponibilidadRepository disponibilidadRepository;

    @Mock
    private ProfesorService profesorService;

    // coincidenHoras es lógica pura: se usa la real, no un mock
    @Spy
    private HorarioService horarioService = new HorarioService(null, null, null);

    @InjectMocks
    private DisponibilidadService disponibilidadService;

    private Profesor profesor;

    @BeforeEach
    void preparar() {
        profesor = new Profesor();
        profesor.setId(1L);
    }

    @Test
    void crearMontaLaDisponibilidadConElProfesor() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(disponibilidadRepository.save(any(Disponibilidad.class)))
                .thenAnswer(i -> i.getArgument(0));

        Disponibilidad creada = crear(LUNES, "09:00", "10:00", "  Guardia ");

        assertSame(profesor, creada.getProfesor());
        assertEquals("Guardia", creada.getTipo());
        assertEquals(LocalTime.parse("10:00"), creada.getHoraFin());
    }

    @Test
    void crearQuitaLosSegundosDeLasHoras() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(disponibilidadRepository.save(any(Disponibilidad.class)))
                .thenAnswer(i -> i.getArgument(0));

        Disponibilidad creada = crear(LUNES, "09:00:59", "10:00:00.5", "Guardia");

        assertEquals(LocalTime.parse("09:00"), creada.getHoraInicio());
        assertEquals(LocalTime.parse("10:00"), creada.getHoraFin());
    }

    @Test
    void crearRechazaUnaDisponibilidadQueSolapaConOtra() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(disponibilidadRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(disponibilidad(10L, "09:00", "10:00")));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(LUNES, "09:30", "10:30", "Guardia"));

        assertEquals("Ya existe una disponibilidad en ese horario", error.getMessage());
        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void crearAdmiteUnaQueEmpiezaCuandoTerminaLaAnterior() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(disponibilidadRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(disponibilidad(10L, "09:00", "10:00")));
        when(disponibilidadRepository.save(any(Disponibilidad.class)))
                .thenAnswer(i -> i.getArgument(0));

        crear(LUNES, "10:00", "11:00", "Guardia");

        verify(disponibilidadRepository).save(any(Disponibilidad.class));
    }

    @Test
    void crearRechazaUnDiaFueraDeLunesAViernes() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(0, "09:00", "10:00", "Guardia"));

        assertEquals("El día no es válido", error.getMessage());
    }

    @Test
    void crearRechazaHorasAlReves() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(LUNES, "10:00", "09:00", "Guardia"));

        assertEquals("Las horas no son válidas", error.getMessage());
    }

    @Test
    void crearDaNoEncontradoSiNoExisteElProfesor() {
        when(profesorService.buscarPorId(1L))
                .thenThrow(new NoEncontradoException("Profesor no encontrado"));

        assertThrows(NoEncontradoException.class,
                () -> crear(LUNES, "09:00", "10:00", "Guardia"));

        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void modificarNoCuentaLaPropiaDisponibilidadComoSolape() {
        Disponibilidad existente = disponibilidad(10L, "09:00", "10:00");
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(disponibilidadRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(disponibilidadRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(existente));
        when(disponibilidadRepository.save(existente)).thenReturn(existente);

        disponibilidadService.modificar(10L, 1L, LUNES,
                LocalTime.parse("09:00"), LocalTime.parse("10:30"), "Guardia");

        assertEquals(LocalTime.parse("10:30"), existente.getHoraFin());
    }

    @Test
    void modificarDaNoEncontradoSiNoExisteLaDisponibilidad() {
        when(disponibilidadRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> disponibilidadService.modificar(99L, 1L, LUNES,
                        LocalTime.parse("09:00"), LocalTime.parse("10:00"), "Guardia"));

        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void eliminarDaNoEncontradoSiNoExisteLaDisponibilidad() {
        when(disponibilidadRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> disponibilidadService.eliminar(99L));

        verify(disponibilidadRepository, never()).delete(any());
    }

    @Test
    void eliminarBorraLaDisponibilidad() {
        Disponibilidad existente = disponibilidad(10L, "09:00", "10:00");
        when(disponibilidadRepository.findById(10L)).thenReturn(Optional.of(existente));

        disponibilidadService.eliminar(10L);

        verify(disponibilidadRepository).delete(existente);
    }

    private Disponibilidad crear(int dia, String inicio, String fin, String tipo) {
        return disponibilidadService.crear(1L, dia,
                LocalTime.parse(inicio), LocalTime.parse(fin), tipo);
    }

    // Disponibilidad del lunes del profesor 1
    private Disponibilidad disponibilidad(Long id, String inicio, String fin) {
        Disponibilidad d = new Disponibilidad();
        d.setId(id);
        d.setProfesor(profesor);
        d.setDiaSemana(LUNES);
        d.setHoraInicio(LocalTime.parse(inicio));
        d.setHoraFin(LocalTime.parse(fin));
        d.setTipo("Guardia");
        return d;
    }
}
