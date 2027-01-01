package com.guardia.backend.service;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.HorarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test unitario: no arranca Spring ni necesita base de datos.
// Los repositorios y servicios de los que depende son mocks que devuelven
// lo que se les indica en cada caso.
@ExtendWith(MockitoExtension.class)
class HorarioServiceTest {

    private static final int LUNES = 1;

    @Mock
    private HorarioRepository horarioRepository;

    @Mock
    private ProfesorService profesorService;

    @Mock
    private GrupoService grupoService;

    @InjectMocks
    private HorarioService horarioService;

    private Profesor profesor;
    private Grupo grupo;

    @BeforeEach
    void preparar() {
        profesor = new Profesor();
        profesor.setId(1L);

        grupo = new Grupo();
        grupo.setId(1L);
    }

    @Test
    void crearRechazaUnaClaseQueSolapaConOtraDelProfesor() {
        profesorYGrupoExisten();
        when(horarioRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(clase(10L, "09:00", "10:00")));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(LUNES, "09:30", "10:30"));

        assertEquals("El profesor ya tiene una clase en ese horario", error.getMessage());
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearAdmiteUnaClaseQueEmpiezaCuandoTerminaLaAnterior() {
        profesorYGrupoExisten();
        when(horarioRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(clase(10L, "09:00", "10:00")));
        when(horarioRepository.save(any(Horario.class)))
                .thenAnswer(i -> i.getArgument(0));

        Horario creada = crear(LUNES, "10:00", "11:00");

        assertEquals(LocalTime.parse("10:00"), creada.getHoraInicio());
        assertSame(profesor, creada.getProfesor());
        assertSame(grupo, creada.getGrupo());
    }

    @Test
    void crearQuitaLosSegundosDeLasHoras() {
        profesorYGrupoExisten();
        when(horarioRepository.save(any(Horario.class)))
                .thenAnswer(i -> i.getArgument(0));

        Horario creada = crear(LUNES, "09:00:00.999999999", "10:00:30");

        assertEquals(LocalTime.parse("09:00"), creada.getHoraInicio());
        assertEquals(LocalTime.parse("10:00"), creada.getHoraFin());
    }

    @Test
    void crearRechazaUnaClaseQueSolapaConOtraDelGrupo() {
        profesorYGrupoExisten();
        when(horarioRepository.findByGrupoIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(clase(10L, "09:00", "10:00")));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(LUNES, "09:30", "10:30"));

        assertEquals("El grupo ya tiene una clase en ese horario", error.getMessage());
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void crearRechazaUnDiaFueraDeLunesAViernes() {
        profesorYGrupoExisten();

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(6, "09:00", "10:00"));

        assertEquals("El día no es válido", error.getMessage());
    }

    @Test
    void crearRechazaHorasAlReves() {
        profesorYGrupoExisten();

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> crear(LUNES, "10:00", "09:00"));

        assertEquals("Las horas no son válidas", error.getMessage());
    }

    @Test
    void crearDaNoEncontradoSiNoExisteElProfesor() {
        when(profesorService.buscarPorId(1L))
                .thenThrow(new NoEncontradoException("Profesor no encontrado"));

        assertThrows(NoEncontradoException.class,
                () -> crear(LUNES, "09:00", "10:00"));

        verify(horarioRepository, never()).save(any());
    }

    @Test
    void modificarNoCuentaLaPropiaClaseComoSolape() {
        profesorYGrupoExisten();
        Horario existente = clase(10L, "09:00", "10:00");
        when(horarioRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(horarioRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(existente));
        when(horarioRepository.save(existente)).thenReturn(existente);

        // Alarga la clase de 09:00–10:00 a 09:00–10:30: solapa consigo misma
        horarioService.modificar(10L, 1L, 1L, LUNES,
                LocalTime.parse("09:00"), LocalTime.parse("10:30"), "Lengua");

        assertEquals(LocalTime.parse("10:30"), existente.getHoraFin());
        verify(horarioRepository).save(existente);
    }

    @Test
    void modificarDaNoEncontradoSiNoExisteElHorario() {
        when(horarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> horarioService.modificar(99L, 1L, 1L, LUNES,
                        LocalTime.parse("09:00"), LocalTime.parse("10:00"), "Lengua"));

        verify(horarioRepository, never()).save(any());
    }

    @Test
    void eliminarDaNoEncontradoSiNoExisteElHorario() {
        when(horarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> horarioService.eliminar(99L));

        verify(horarioRepository, never()).delete(any());
    }

    @Test
    void eliminarBorraElHorario() {
        Horario existente = clase(10L, "09:00", "10:00");
        when(horarioRepository.findById(10L)).thenReturn(Optional.of(existente));

        horarioService.eliminar(10L);

        verify(horarioRepository).delete(existente);
    }

    private void profesorYGrupoExisten() {
        when(profesorService.buscarPorId(1L)).thenReturn(profesor);
        when(grupoService.buscarPorId(1L)).thenReturn(grupo);
    }

    private Horario crear(int dia, String inicio, String fin) {
        return horarioService.crear(1L, 1L, dia,
                LocalTime.parse(inicio), LocalTime.parse(fin), "Lengua");
    }

    // Clase del lunes del profesor 1 con el grupo 1
    private Horario clase(Long id, String inicio, String fin) {
        Horario horario = new Horario();
        horario.setId(id);
        horario.setProfesor(profesor);
        horario.setGrupo(grupo);
        horario.setDiaSemana(LUNES);
        horario.setHoraInicio(LocalTime.parse(inicio));
        horario.setHoraFin(LocalTime.parse(fin));
        horario.setMateria("Lengua");
        return horario;
    }
}
