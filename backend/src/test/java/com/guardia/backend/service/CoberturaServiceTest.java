package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Grupo;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.repository.CoberturaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CoberturaServiceTest {

    // Lunes
    private static final LocalDate LUNES = LocalDate.of(2027, 1, 4);

    @Mock
    private CoberturaRepository coberturaRepository;

    @Mock
    private HorarioService horarioService;

    @InjectMocks
    private CoberturaService coberturaService;

    private Profesor profesor;

    @BeforeEach
    void preparar() {
        profesor = new Profesor();
        profesor.setId(5L);
    }

    private Ausencia ausencia(String estado, String inicio, String fin) {
        Ausencia ausencia = new Ausencia();
        ausencia.setId(10L);
        ausencia.setProfesor(profesor);
        ausencia.setFecha(LUNES);
        ausencia.setHoraInicio(LocalTime.parse(inicio));
        ausencia.setHoraFin(LocalTime.parse(fin));
        ausencia.setEstado(estado);
        return ausencia;
    }

    private Horario horario(String grupo, String materia, String inicio, String fin) {
        Grupo g = new Grupo();
        g.setNombre(grupo);

        Horario horario = new Horario();
        horario.setProfesor(profesor);
        horario.setGrupo(g);
        horario.setDiaSemana(1);
        horario.setMateria(materia);
        horario.setHoraInicio(LocalTime.parse(inicio));
        horario.setHoraFin(LocalTime.parse(fin));
        return horario;
    }

    // HorarioService es un mock: se le pide la comparación real de horas
    private void conComparacionReal() {
        when(horarioService.coincidenHoras(any(), any(), any(), any()))
                .thenCallRealMethod();
    }

    private List<Cobertura> coberturasGuardadas(int veces) {
        ArgumentCaptor<Cobertura> captor = ArgumentCaptor.forClass(Cobertura.class);
        verify(coberturaRepository, times(veces)).save(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void rechazaUnaAusenciaQueNoEstaAceptada() {
        Ausencia pendiente = ausencia("PENDIENTE", "08:00", "15:00");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> coberturaService.generarCoberturas(pendiente));

        assertEquals("La ausencia debe estar aceptada", e.getMessage());
        verify(coberturaRepository, never()).save(any());
    }

    @Test
    void noGeneraNadaSiLaAusenciaYaTieneCoberturas() {
        when(coberturaRepository.existsByAusenciaId(10L)).thenReturn(true);

        List<Cobertura> creadas =
                coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:00", "15:00"));

        assertEquals(List.of(), creadas);
        verify(horarioService, never()).listarPorProfesorYDia(anyLong(), anyInt());
        verify(coberturaRepository, never()).save(any());
    }

    @Test
    void diaCompletoGeneraUnaCoberturaPorCadaClaseConSusHoras() {
        conComparacionReal();
        when(horarioService.listarPorProfesorYDia(5L, 1)).thenReturn(List.of(
                horario("1A", "Lengua", "08:00", "09:00"),
                horario("2B", "Inglés", "10:00", "11:00")));

        List<Cobertura> creadas =
                coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:00", "15:00"));

        List<Cobertura> coberturas = coberturasGuardadas(2);

        // Devuelve las que ha guardado (B6.b las asigna después)
        assertEquals(coberturas, creadas);

        assertEquals("1A", coberturas.get(0).getGrupo().getNombre());
        assertEquals("Lengua", coberturas.get(0).getMateria());
        assertEquals(LocalTime.of(8, 0), coberturas.get(0).getHoraInicio());
        assertEquals(LocalTime.of(9, 0), coberturas.get(0).getHoraFin());
        assertEquals("PENDIENTE", coberturas.get(0).getEstado());
        assertEquals("2B", coberturas.get(1).getGrupo().getNombre());
        assertEquals(LocalTime.of(10, 0), coberturas.get(1).getHoraInicio());
        assertEquals(LocalTime.of(11, 0), coberturas.get(1).getHoraFin());
    }

    @Test
    void ausenciaParcialRecortaLaCoberturaALasHorasDeLaAusencia() {
        conComparacionReal();
        // La ausencia empieza a mitad de la primera clase y acaba a mitad de la segunda
        when(horarioService.listarPorProfesorYDia(5L, 1)).thenReturn(List.of(
                horario("1A", "Lengua", "08:00", "09:00"),
                horario("2B", "Inglés", "09:00", "10:00")));

        coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:30", "09:30"));

        List<Cobertura> coberturas = coberturasGuardadas(2);

        assertEquals(LocalTime.of(8, 30), coberturas.get(0).getHoraInicio());
        assertEquals(LocalTime.of(9, 0), coberturas.get(0).getHoraFin());
        assertEquals(LocalTime.of(9, 0), coberturas.get(1).getHoraInicio());
        assertEquals(LocalTime.of(9, 30), coberturas.get(1).getHoraFin());
    }

    @Test
    void ignoraLasClasesQueNoCoincidenConLaAusencia() {
        conComparacionReal();
        when(horarioService.listarPorProfesorYDia(5L, 1)).thenReturn(List.of(
                horario("1A", "Lengua", "08:00", "09:00"),
                // Empieza justo cuando acaba la ausencia: no coincide
                horario("2B", "Inglés", "10:00", "11:00")));

        coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:00", "10:00"));

        List<Cobertura> coberturas = coberturasGuardadas(1);

        assertEquals("1A", coberturas.get(0).getGrupo().getNombre());
    }

    @Test
    void sinClasesEseDiaNoGeneraCoberturas() {
        when(horarioService.listarPorProfesorYDia(5L, 1)).thenReturn(List.of());

        coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:00", "15:00"));

        verify(coberturaRepository, never()).save(any());
    }

    @Test
    void buscaElHorarioDelDiaDeLaSemanaDeLaFecha() {
        when(horarioService.listarPorProfesorYDia(5L, 1)).thenReturn(List.of());

        coberturaService.generarCoberturas(ausencia("ACEPTADA", "08:00", "15:00"));

        // 2027-01-04 es lunes: día 1
        verify(horarioService).listarPorProfesorYDia(5L, 1);
    }
}
