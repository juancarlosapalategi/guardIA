package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.AusenciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AusenciaServiceTest {

    // Lunes y sábado
    private static final LocalDate LUNES = LocalDate.of(2027, 1, 4);
    private static final LocalDate SABADO = LocalDate.of(2027, 1, 9);
    // "Hoy" fijo (miércoles): hace 30 días es lunes y dentro de un año, jueves
    private static final LocalDate HOY = LocalDate.of(2027, 1, 6);

    @Mock
    private AusenciaRepository ausenciaRepository;
    @Mock
    private CoberturaService coberturaService;
    @Mock
    private GuardiaService guardiaService;
    @Mock
    private HorarioService horarioService;
    @Mock
    private ProfesorService profesorService;

    @InjectMocks
    private AusenciaService ausenciaService;

    private Profesor profesor;

    @BeforeEach
    void preparar() {
        Usuario usuario = new Usuario();
        usuario.setActivo(true);

        profesor = new Profesor();
        profesor.setId(5L);
        profesor.setUsuario(usuario);

        lenient().when(profesorService.buscarPorId(5L)).thenReturn(profesor);
        lenient().when(ausenciaRepository.save(any(Ausencia.class)))
                .thenAnswer(i -> i.getArgument(0));
        lenient().when(horarioService.coincidenHoras(any(), any(), any(), any()))
                .thenCallRealMethod();
    }

    private Ausencia existente(String estado, String inicio, String fin) {
        Ausencia ausencia = new Ausencia();
        ausencia.setEstado(estado);
        ausencia.setHoraInicio(LocalTime.parse(inicio));
        ausencia.setHoraFin(LocalTime.parse(fin));
        return ausencia;
    }

    private IllegalArgumentException rechaza(LocalDate fecha, String inicio, String fin) {
        return assertThrows(IllegalArgumentException.class,
                () -> ausenciaService.registrar(5L, fecha,
                        inicio == null ? null : LocalTime.parse(inicio),
                        fin == null ? null : LocalTime.parse(fin), null, HOY));
    }

    @Test
    void registraUnaAusenciaPendiente() {
        Ausencia ausencia = ausenciaService.registrar(5L, LUNES,
                LocalTime.of(9, 0), LocalTime.of(11, 0), "Médico", HOY);

        assertEquals("PENDIENTE", ausencia.getEstado());
        assertEquals(profesor, ausencia.getProfesor());
        assertEquals(LUNES, ausencia.getFecha());
        assertEquals(LocalTime.of(9, 0), ausencia.getHoraInicio());
        assertEquals(LocalTime.of(11, 0), ausencia.getHoraFin());
        assertEquals("Médico", ausencia.getObservaciones());
    }

    @Test
    void sinProfesorPideSeleccionarUno() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ausenciaService.registrar(null, LUNES,
                        LocalTime.of(9, 0), LocalTime.of(11, 0), null, HOY));

        assertEquals("Selecciona un profesor", e.getMessage());
    }

    @Test
    void unProfesorInexistenteEsNoEncontrado() {
        when(profesorService.buscarPorId(99L))
                .thenThrow(new NoEncontradoException("Profesor no encontrado"));

        assertThrows(NoEncontradoException.class,
                () -> ausenciaService.registrar(99L, LUNES,
                        LocalTime.of(9, 0), LocalTime.of(11, 0), null, HOY));
    }

    @Test
    void rechazaUnProfesorDesactivado() {
        profesor.getUsuario().setActivo(false);

        IllegalArgumentException e = rechaza(LUNES, "09:00", "11:00");

        assertEquals("El profesor no está activo", e.getMessage());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void sinFechaPideSeleccionarla() {
        assertEquals("Selecciona una fecha", rechaza(null, "09:00", "11:00").getMessage());
    }

    @Test
    void rechazaUnFinDeSemana() {
        IllegalArgumentException e = rechaza(SABADO, "09:00", "11:00");

        assertEquals("La ausencia debe corresponder a un día lectivo", e.getMessage());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void rechazaLasHorasAlReves() {
        assertEquals("Las horas no son válidas", rechaza(LUNES, "11:00", "09:00").getMessage());
    }

    @Test
    void rechazaLasHorasIguales() {
        assertEquals("Las horas no son válidas", rechaza(LUNES, "09:00", "09:00").getMessage());
    }

    @Test
    void rechazaLasHorasQueFaltan() {
        assertEquals("Las horas no son válidas", rechaza(LUNES, null, "09:00").getMessage());
        assertEquals("Las horas no son válidas", rechaza(LUNES, "09:00", null).getMessage());
    }

    @Test
    void rechazaUnSolapeConUnaAusenciaPendienteOAceptada() {
        when(ausenciaRepository.findByProfesorIdAndFecha(5L, LUNES))
                .thenReturn(List.of(existente("ACEPTADA", "10:00", "12:00")));

        IllegalArgumentException e = rechaza(LUNES, "09:00", "11:00");

        assertEquals("Ya existe una ausencia en ese horario", e.getMessage());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void unaAusenciaRechazadaNoCuentaParaElSolape() {
        when(ausenciaRepository.findByProfesorIdAndFecha(5L, LUNES))
                .thenReturn(List.of(existente("RECHAZADA", "09:00", "11:00")));

        Ausencia ausencia = ausenciaService.registrar(5L, LUNES,
                LocalTime.of(9, 0), LocalTime.of(11, 0), null, HOY);

        assertEquals("PENDIENTE", ausencia.getEstado());
    }

    @Test
    void unaAusenciaJustoDespuesNoSolapa() {
        when(ausenciaRepository.findByProfesorIdAndFecha(5L, LUNES))
                .thenReturn(List.of(existente("PENDIENTE", "09:00", "10:00")));

        Ausencia ausencia = ausenciaService.registrar(5L, LUNES,
                LocalTime.of(10, 0), LocalTime.of(11, 0), null, HOY);

        assertEquals("PENDIENTE", ausencia.getEstado());
    }

    @Test
    void admiteFechasDesdeHace30DiasHastaDentroDeUnAno() {
        LocalDate hace30 = HOY.minusDays(30);
        LocalDate dentroDeUnAno = HOY.plusYears(1);

        assertEquals(hace30, ausenciaService.registrar(5L, hace30,
                LocalTime.of(9, 0), LocalTime.of(11, 0), null, HOY).getFecha());
        assertEquals(dentroDeUnAno, ausenciaService.registrar(5L, dentroDeUnAno,
                LocalTime.of(9, 0), LocalTime.of(11, 0), null, HOY).getFecha());
    }

    @Test
    void rechazaFechasFueraDelMargen() {
        String mensaje = "La fecha debe estar entre hace 30 días y dentro de un año";

        assertEquals(mensaje, rechaza(HOY.minusDays(31), "09:00", "11:00").getMessage());
        assertEquals(mensaje, rechaza(HOY.plusYears(1).plusDays(1), "09:00", "11:00").getMessage());
        assertEquals(mensaje, rechaza(LocalDate.of(1, 1, 1), "09:00", "11:00").getMessage());
        assertEquals(mensaje, rechaza(LocalDate.of(10000, 1, 3), "09:00", "11:00").getMessage());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void quitaLosSegundosDeLasHoras() {
        Ausencia ausencia = ausenciaService.registrar(5L, LUNES,
                LocalTime.parse("09:00:00.999999999"), LocalTime.parse("11:00:59"),
                null, HOY);

        assertEquals(LocalTime.of(9, 0), ausencia.getHoraInicio());
        assertEquals(LocalTime.of(11, 0), ausencia.getHoraFin());
    }

    @Test
    void horasQueSinSegundosSonIgualesNoSonValidas() {
        assertEquals("Las horas no son válidas",
                rechaza(LUNES, "09:00:10", "09:00:50").getMessage());
    }

    // Aceptar y rechazar leen la ausencia bloqueada (SELECT ... FOR UPDATE):
    // si otra petición la revisó mientras esperaba, la lee ya revisada (B5.9)

    private Ausencia bloqueada(String estado) {
        Ausencia ausencia = existente(estado, "09:00", "11:00");
        ausencia.setId(20L);
        ausencia.setProfesor(profesor);
        ausencia.setFecha(LUNES);
        when(ausenciaRepository.findBloqueadaById(20L)).thenReturn(Optional.of(ausencia));
        return ausencia;
    }

    @Test
    void aceptarUnaPendienteGeneraLasCoberturasYCancelaSusGuardias() {
        Ausencia ausencia = bloqueada("PENDIENTE");

        ausenciaService.aceptar(20L, false);

        assertEquals("ACEPTADA", ausencia.getEstado());
        verify(coberturaService).generarCoberturas(ausencia);
        verify(guardiaService).cancelarPorAusencia(ausencia);
        verify(ausenciaRepository, never()).findById(any());
        // Sin ?asignar=true las coberturas se quedan pendientes, como antes de B6.b
        verify(guardiaService, never()).asignarAutomaticamente(any());
    }

    @Test
    void aceptarConAsignarReparteLasNuevasYLasQueDejaLibresElAusente() {
        Ausencia ausencia = bloqueada("PENDIENTE");
        Cobertura nueva = new Cobertura();
        Cobertura liberada = new Cobertura();
        when(coberturaService.generarCoberturas(ausencia)).thenReturn(List.of(nueva));
        when(guardiaService.cancelarPorAusencia(ausencia)).thenReturn(List.of(liberada));

        ausenciaService.aceptar(20L, true);

        assertEquals("ACEPTADA", ausencia.getEstado());
        verify(guardiaService).asignarAutomaticamente(List.of(nueva, liberada));
    }

    @Test
    void aceptarUnaQueOtraPeticionYaHaRevisadoDa400SinGenerarCoberturas() {
        for (String estado : new String[]{"ACEPTADA", "RECHAZADA"}) {
            for (boolean asignar : new boolean[]{false, true}) {
                bloqueada(estado);

                IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                        () -> ausenciaService.aceptar(20L, asignar));

                assertEquals("La ausencia ya ha sido revisada", e.getMessage());
            }
        }
        verify(coberturaService, never()).generarCoberturas(any());
        verify(guardiaService, never()).asignarAutomaticamente(any());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void rechazarUnaQueOtraPeticionYaHaRevisadoDa400() {
        bloqueada("ACEPTADA");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ausenciaService.rechazar(20L));

        assertEquals("La ausencia ya ha sido revisada", e.getMessage());
        verify(ausenciaRepository, never()).save(any());
    }

    @Test
    void aceptarORechazarUnaInexistenteEsNoEncontrada() {
        when(ausenciaRepository.findBloqueadaById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> ausenciaService.aceptar(99L, false));
        assertThrows(NoEncontradoException.class, () -> ausenciaService.rechazar(99L));
    }
}
