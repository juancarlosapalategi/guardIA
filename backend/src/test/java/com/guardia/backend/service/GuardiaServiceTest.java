package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Guardia;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.AusenciaRepository;
import com.guardia.backend.repository.CoberturaRepository;
import com.guardia.backend.repository.ConteoGuardias;
import com.guardia.backend.repository.GuardiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GuardiaServiceTest {

    // Lunes
    private static final LocalDate LUNES = LocalDate.of(2027, 1, 4);

    @Mock
    private GuardiaRepository guardiaRepository;
    @Mock
    private CoberturaRepository coberturaRepository;
    @Mock
    private AusenciaRepository ausenciaRepository;
    @Mock
    private ProfesorService profesorService;
    @Mock
    private HorarioService horarioService;
    @Mock
    private DisponibilidadService disponibilidadService;

    @InjectMocks
    private GuardiaService guardiaService;

    private Profesor ausente;
    private Profesor candidato;
    private Cobertura cobertura;

    @BeforeEach
    void preparar() {
        ausente = profesor(1L, true);
        candidato = profesor(2L, true);

        Ausencia ausencia = new Ausencia();
        ausencia.setProfesor(ausente);
        ausencia.setFecha(LUNES);
        ausencia.setHoraInicio(LocalTime.of(9, 0));
        ausencia.setHoraFin(LocalTime.of(10, 0));
        ausencia.setEstado("ACEPTADA");

        cobertura = new Cobertura();
        cobertura.setId(7L);
        cobertura.setAusencia(ausencia);
        cobertura.setHoraInicio(LocalTime.of(9, 0));
        cobertura.setHoraFin(LocalTime.of(10, 0));

        // Caso válido por defecto: disponible y sin nada que choque
        lenient().when(disponibilidadService.estaDisponible(
                anyLong(), anyInt(), any(), any())).thenReturn(true);
        lenient().when(horarioService.listarPorProfesorYDia(anyLong(), anyInt()))
                .thenReturn(List.of());
        lenient().when(horarioService.coincidenHoras(any(), any(), any(), any()))
                .thenCallRealMethod();
        lenient().when(ausenciaRepository.findByProfesorIdAndFecha(anyLong(), any()))
                .thenReturn(List.of());
        lenient().when(guardiaRepository
                .findByProfesorIdAndCoberturaAusenciaFecha(anyLong(), any()))
                .thenReturn(List.of());
    }

    private Profesor profesor(Long id, boolean activo) {
        Usuario usuario = new Usuario();
        usuario.setActivo(activo);

        Profesor profesor = new Profesor();
        profesor.setId(id);
        profesor.setUsuario(usuario);
        return profesor;
    }

    private Horario horario(String inicio, String fin) {
        Horario horario = new Horario();
        horario.setHoraInicio(LocalTime.parse(inicio));
        horario.setHoraFin(LocalTime.parse(fin));
        return horario;
    }

    private Ausencia ausenciaDe(String estado, String inicio, String fin) {
        Ausencia ausencia = new Ausencia();
        ausencia.setEstado(estado);
        ausencia.setHoraInicio(LocalTime.parse(inicio));
        ausencia.setHoraFin(LocalTime.parse(fin));
        return ausencia;
    }

    private Guardia guardia(Long id, String estado, String inicio, String fin) {
        Cobertura otra = new Cobertura();
        otra.setHoraInicio(LocalTime.parse(inicio));
        otra.setHoraFin(LocalTime.parse(fin));

        Guardia guardia = new Guardia();
        guardia.setId(id);
        guardia.setEstado(estado);
        guardia.setCobertura(otra);
        return guardia;
    }

    @Test
    void unProfesorLibreYDisponiblePuedeHacerLaGuardia() {
        assertTrue(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void rechazaAUnProfesorDesactivado() {
        Profesor inactivo = profesor(3L, false);

        assertFalse(guardiaService.puedeRealizarGuardia(inactivo, cobertura, null));
    }

    @Test
    void rechazaAlProfesorAusente() {
        assertFalse(guardiaService.puedeRealizarGuardia(ausente, cobertura, null));
    }

    @Test
    void rechazaSiNoEstaDisponibleEnEsaFranja() {
        // Lunes = día 1
        when(disponibilidadService.estaDisponible(
                2L, 1, LocalTime.of(9, 0), LocalTime.of(10, 0))).thenReturn(false);

        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void rechazaSiTieneClaseEnEsaFranja() {
        when(horarioService.listarPorProfesorYDia(2L, 1))
                .thenReturn(List.of(horario("09:30", "10:30")));

        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void unaClaseJustoAntesNoImpide() {
        when(horarioService.listarPorProfesorYDia(2L, 1))
                .thenReturn(List.of(horario("08:00", "09:00")));

        assertTrue(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void rechazaSiTieneUnaAusenciaPendienteOAceptadaEnEsaFranja() {
        when(ausenciaRepository.findByProfesorIdAndFecha(2L, LUNES))
                .thenReturn(List.of(ausenciaDe("PENDIENTE", "09:00", "11:00")));

        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void unaAusenciaRechazadaNoImpide() {
        when(ausenciaRepository.findByProfesorIdAndFecha(2L, LUNES))
                .thenReturn(List.of(ausenciaDe("RECHAZADA", "09:00", "11:00")));

        assertTrue(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void rechazaSiYaTieneOtraGuardiaAsignadaQueSolapa() {
        when(guardiaRepository.findByProfesorIdAndCoberturaAusenciaFecha(2L, LUNES))
                .thenReturn(List.of(guardia(50L, "ASIGNADA", "09:30", "10:30")));

        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void unaGuardiaCanceladaNoImpide() {
        when(guardiaRepository.findByProfesorIdAndCoberturaAusenciaFecha(2L, LUNES))
                .thenReturn(List.of(guardia(50L, "CANCELADA", "09:00", "10:00")));

        assertTrue(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void laGuardiaQueSeEstaCambiandoNoCuentaComoSolape() {
        when(guardiaRepository.findByProfesorIdAndCoberturaAusenciaFecha(2L, LUNES))
                .thenReturn(List.of(guardia(50L, "ASIGNADA", "09:00", "10:00")));

        assertTrue(guardiaService.puedeRealizarGuardia(candidato, cobertura, 50L));
        // Con otro id (o al asignar una nueva) sí solapa
        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, 51L));
        assertFalse(guardiaService.puedeRealizarGuardia(candidato, cobertura, null));
    }

    @Test
    void elProfesorDesactivadoSeDescartaSinConsultarNada() {
        guardiaService.puedeRealizarGuardia(profesor(3L, false), cobertura, null);

        verify(disponibilidadService, never())
                .estaDisponible(anyLong(), anyInt(), any(), any());
    }

    // Cambiar y cancelar leen la guardia bloqueada (SELECT ... FOR UPDATE): si
    // otra petición la cambió o la canceló mientras esperaba, la lee así (B5.9)

    private Guardia bloqueada(String estado) {
        Guardia guardia = new Guardia();
        guardia.setId(30L);
        guardia.setEstado(estado);
        guardia.setProfesor(profesor(3L, true));
        guardia.setCobertura(cobertura);
        cobertura.setEstado(estado.equals("ASIGNADA") ? "CUBIERTA" : "PENDIENTE");
        when(guardiaRepository.findBloqueadaById(30L)).thenReturn(Optional.of(guardia));
        return guardia;
    }

    @Test
    void cambiarUnaGuardiaQueOtraPeticionYaHaCanceladoDa400() {
        bloqueada("CANCELADA");
        when(profesorService.buscarPorId(2L)).thenReturn(candidato);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> guardiaService.modificar(30L, 2L));

        assertEquals("La guardia no está asignada", e.getMessage());
        verify(guardiaRepository, never()).save(any());
    }

    @Test
    void cancelarUnaGuardiaQueOtraPeticionYaHaCanceladoDa400() {
        bloqueada("CANCELADA");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> guardiaService.cancelar(30L));

        assertEquals("La guardia ya está cancelada", e.getMessage());
        verify(guardiaRepository, never()).save(any());
    }

    @Test
    void cancelarDespuesDeUnCambioSigueSiendoValido() {
        // La otra petición le puso otro profesor: sigue ASIGNADA
        Guardia guardia = bloqueada("ASIGNADA");
        guardia.setProfesor(candidato);

        guardiaService.cancelar(30L);

        assertEquals("CANCELADA", guardia.getEstado());
        assertEquals("PENDIENTE", cobertura.getEstado());
        verify(guardiaRepository, never()).findById(any());
    }

    @Test
    void cambiarOCancelarUnaGuardiaInexistenteEsNoEncontrada() {
        when(guardiaRepository.findBloqueadaById(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> guardiaService.modificar(99L, 2L));
        assertThrows(NoEncontradoException.class, () -> guardiaService.cancelar(99L));
    }

    // B6.a: los candidatos salen de menos a más guardias, con los empates al azar

    private Profesor profesorConNombre(Long id, String apellidos, String nombre) {
        Profesor profesor = profesor(id, true);
        profesor.getUsuario().setApellidos(apellidos);
        profesor.getUsuario().setNombre(nombre);
        return profesor;
    }

    private List<Long> idsDeCandidatos() {
        cobertura.setEstado("PENDIENTE");
        when(coberturaRepository.findById(7L)).thenReturn(Optional.of(cobertura));

        return guardiaService.buscarCandidatos(7L).stream()
                .map(Profesor::getId).toList();
    }

    @Test
    void losCandidatosSalenDeMenosAMasGuardias() {
        Profesor tres = profesor(2L, true);
        Profesor cero = profesor(3L, true);
        Profesor una = profesor(4L, true);

        when(profesorService.listarActivos()).thenReturn(List.of(tres, cero, una));
        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(
                        new ConteoGuardias(tres, 3),
                        new ConteoGuardias(cero, 0),
                        new ConteoGuardias(una, 1)));

        assertEquals(List.of(3L, 4L, 2L), idsDeCandidatos());
    }

    @Test
    void losEmpatesSalenAlAzarPeroSiempreDetrasDelQueTieneMenos() {
        Profesor a = profesor(2L, true);
        Profesor b = profesor(3L, true);
        Profesor c = profesor(4L, true);

        when(profesorService.listarActivos()).thenReturn(List.of(a, b, c));
        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(
                        new ConteoGuardias(a, 1),
                        new ConteoGuardias(b, 1),
                        new ConteoGuardias(c, 0)));

        Set<List<Long>> ordenes = new HashSet<>();

        for (long semilla = 0; semilla < 50; semilla++) {
            guardiaService.setAzar(new Random(semilla));
            ordenes.add(idsDeCandidatos());
        }

        // El de 0 guardias siempre el primero; los dos empatados, en los dos órdenes
        assertEquals(Set.of(List.of(4L, 2L, 3L), List.of(4L, 3L, 2L)), ordenes);
    }

    @Test
    void unProfesorSinGuardiasCuentaComoCero() {
        Profesor sin = profesor(2L, true);
        Profesor con = profesor(3L, true);

        when(profesorService.listarActivos()).thenReturn(List.of(con, sin));
        // El sin guardias ni aparece en la consulta
        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(new ConteoGuardias(con, 2)));

        assertEquals(List.of(2L, 3L), idsDeCandidatos());
    }

    // B6.c: estadísticas

    @Test
    void lasEstadisticasSalenDeMasAMenosYALaParPorApellidosYNombre() {
        Profesor ruiz = profesorConNombre(2L, "Ruiz", "Ana");
        Profesor perez = profesorConNombre(3L, "Pérez", "Luis");
        Profesor perezB = profesorConNombre(4L, "pérez", "Ana");
        Profesor cero = profesorConNombre(5L, "Abad", "Eva");
        Profesor top = profesorConNombre(6L, "Zamora", "Iker");

        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(
                        new ConteoGuardias(ruiz, 2),
                        new ConteoGuardias(perez, 2),
                        new ConteoGuardias(perezB, 2),
                        new ConteoGuardias(cero, 0),
                        new ConteoGuardias(top, 5)));

        List<Long> ids = guardiaService.estadisticas(null, null).stream()
                .map(c -> c.profesor().getId()).toList();

        assertEquals(List.of(6L, 4L, 3L, 2L, 5L), ids);
    }

    @Test
    void sinFechasLasEstadisticasCuentanTodoYConFechasSoloElRango() {
        LocalDate desde = LocalDate.of(2027, 1, 1);
        LocalDate hasta = LocalDate.of(2027, 1, 31);

        guardiaService.estadisticas(desde, hasta);

        verify(guardiaRepository).contarAsignadasPorProfesor(desde, hasta);
    }

    @Test
    void conSoloUnExtremoElOtroQuedaAbierto() {
        LocalDate desde = LocalDate.of(2027, 1, 1);

        guardiaService.estadisticas(desde, null);
        guardiaService.estadisticas(null, desde);

        verify(guardiaRepository).contarAsignadasPorProfesor(eq(desde),
                eq(LocalDate.of(9999, 12, 31)));
        verify(guardiaRepository).contarAsignadasPorProfesor(
                eq(LocalDate.of(1000, 1, 1)), eq(desde));
    }

    @Test
    void desdePosteriorAHastaDa400() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> guardiaService.estadisticas(
                        LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1)));

        assertEquals("La fecha de inicio no puede ser posterior a la de fin",
                e.getMessage());
        verify(guardiaRepository, never()).contarAsignadasPorProfesor(any(), any());
    }

    @Test
    void desdeIgualAHastaEsUnSoloDia() {
        LocalDate dia = LocalDate.of(2027, 1, 4);

        guardiaService.estadisticas(dia, dia);

        verify(guardiaRepository).contarAsignadasPorProfesor(dia, dia);
    }

    // B6.b: asignación automática al aceptar con ?asignar=true

    @Test
    void cancelarPorAusenciaDevuelveLasCoberturasQueQuedanLibres() {
        Guardia coincide = guardia(50L, "ASIGNADA", "09:30", "10:30");
        Guardia despues = guardia(51L, "ASIGNADA", "12:00", "13:00");
        Guardia yaCancelada = guardia(52L, "CANCELADA", "09:00", "10:00");
        when(guardiaRepository.findByProfesorIdAndCoberturaAusenciaFecha(1L, LUNES))
                .thenReturn(List.of(coincide, despues, yaCancelada));

        List<Cobertura> liberadas =
                guardiaService.cancelarPorAusencia(cobertura.getAusencia());

        assertEquals(List.of(coincide.getCobertura()), liberadas);
        assertEquals("PENDIENTE", coincide.getCobertura().getEstado());
        assertEquals("ASIGNADA", despues.getEstado());
    }

    // Cobertura PENDIENTE de la misma ausencia aceptada, que asignar puede leer
    private Cobertura pendiente(Long id, String inicio, String fin) {
        Cobertura pendiente = new Cobertura();
        pendiente.setId(id);
        pendiente.setAusencia(cobertura.getAusencia());
        pendiente.setHoraInicio(LocalTime.parse(inicio));
        pendiente.setHoraFin(LocalTime.parse(fin));
        pendiente.setEstado("PENDIENTE");
        lenient().when(coberturaRepository.findBloqueadaById(id))
                .thenReturn(Optional.of(pendiente));
        return pendiente;
    }

    private void activos(Profesor... profesores) {
        when(profesorService.listarActivos()).thenReturn(List.of(profesores));
        for (Profesor profesor : profesores) {
            lenient().when(profesorService.buscarPorId(profesor.getId()))
                    .thenReturn(profesor);
        }
    }

    private List<Guardia> guardiasGuardadas(int veces) {
        ArgumentCaptor<Guardia> captor = ArgumentCaptor.forClass(Guardia.class);
        verify(guardiaRepository, times(veces)).save(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void asignaLaCoberturaAlCandidatoConMenosGuardias() {
        Cobertura nueva = pendiente(8L, "09:00", "10:00");
        Profesor tres = profesor(2L, true);
        Profesor cero = profesor(3L, true);
        // El ausente también está activo: no sale de candidato
        activos(ausente, tres, cero);
        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(new ConteoGuardias(tres, 3)));

        guardiaService.asignarAutomaticamente(List.of(nueva));

        Guardia guardia = guardiasGuardadas(1).get(0);
        assertEquals(cero, guardia.getProfesor());
        assertEquals(nueva, guardia.getCobertura());
        assertEquals("ASIGNADA", guardia.getEstado());
        assertEquals("CUBIERTA", nueva.getEstado());
    }

    @Test
    void laCuentaDeGuardiasSeRehaceEnCadaCobertura() {
        Cobertura primera = pendiente(8L, "09:00", "10:00");
        Cobertura segunda = pendiente(9L, "11:00", "12:00");
        Profesor a = profesor(2L, true);
        Profesor b = profesor(3L, true);
        activos(a, b);
        // Tras la primera asignación, A ya tiene más que B
        when(guardiaRepository.contarAsignadasPorProfesor(any(), any()))
                .thenReturn(List.of(new ConteoGuardias(a, 0), new ConteoGuardias(b, 1)))
                .thenReturn(List.of(new ConteoGuardias(a, 2), new ConteoGuardias(b, 1)));

        guardiaService.asignarAutomaticamente(List.of(primera, segunda));

        List<Guardia> guardias = guardiasGuardadas(2);
        assertEquals(a, guardias.get(0).getProfesor());
        assertEquals(b, guardias.get(1).getProfesor());
        verify(guardiaRepository, times(2)).contarAsignadasPorProfesor(any(), any());
    }

    @Test
    void recorreLasCoberturasPorHoraDeInicio() {
        Cobertura tarde = pendiente(8L, "11:00", "12:00");
        Cobertura temprano = pendiente(9L, "09:00", "10:00");
        activos(candidato);

        guardiaService.asignarAutomaticamente(List.of(tarde, temprano));

        InOrder orden = inOrder(coberturaRepository);
        orden.verify(coberturaRepository).findBloqueadaById(9L);
        orden.verify(coberturaRepository).findBloqueadaById(8L);
    }

    @Test
    void unaCoberturaSinCandidatosSeQuedaPendienteYSigueConLasDemas() {
        Cobertura sinNadie = pendiente(8L, "09:00", "10:00");
        Cobertura conCandidato = pendiente(9L, "11:00", "12:00");
        activos(ausente, candidato);
        // De 9 a 10 el candidato no está disponible (lunes = día 1)
        when(disponibilidadService.estaDisponible(
                2L, 1, LocalTime.of(9, 0), LocalTime.of(10, 0))).thenReturn(false);

        guardiaService.asignarAutomaticamente(List.of(sinNadie, conCandidato));

        assertEquals("PENDIENTE", sinNadie.getEstado());
        assertEquals("CUBIERTA", conCandidato.getEstado());
        assertEquals(conCandidato, guardiasGuardadas(1).get(0).getCobertura());
        verify(coberturaRepository, never()).findBloqueadaById(8L);
    }
}
