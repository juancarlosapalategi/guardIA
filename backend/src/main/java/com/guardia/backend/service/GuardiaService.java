package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Guardia;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.AusenciaRepository;
import com.guardia.backend.repository.CoberturaRepository;
import com.guardia.backend.repository.ConteoGuardias;
import com.guardia.backend.repository.GuardiaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.text.Collator;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

@Service
public class GuardiaService {

    private final GuardiaRepository guardiaRepository;
    private final CoberturaRepository coberturaRepository;
    private final AusenciaRepository ausenciaRepository;
    private final ProfesorService profesorService;
    private final HorarioService horarioService;
    private final DisponibilidadService disponibilidadService;

    // Desempata a los candidatos con las mismas guardias; los tests lo cambian
    private Random azar = new Random();

    // Fechas que abarcan todo cuando no se da `desde` o `hasta` (MariaDB
    // guarda fechas de 1000-01-01 a 9999-12-31)
    private static final LocalDate PRIMER_DIA = LocalDate.of(1000, 1, 1);
    private static final LocalDate ULTIMO_DIA = LocalDate.of(9999, 12, 31);

    public GuardiaService(
            GuardiaRepository guardiaRepository,
            CoberturaRepository coberturaRepository,
            AusenciaRepository ausenciaRepository,
            ProfesorService profesorService,
            HorarioService horarioService,
            DisponibilidadService disponibilidadService) {

        this.guardiaRepository = guardiaRepository;
        this.coberturaRepository = coberturaRepository;
        this.ausenciaRepository = ausenciaRepository;
        this.profesorService = profesorService;
        this.horarioService = horarioService;
        this.disponibilidadService = disponibilidadService;
    }

    void setAzar(Random azar) {
        this.azar = azar;
    }

    public List<Guardia> listar() {
        return guardiaRepository.findAll();
    }

    public Guardia buscarPorId(Long id) {
        return guardiaRepository.findById(id).orElse(null);
    }

    public List<Guardia> listarAsignadasPorProfesor(Long profesorId) {
        return guardiaRepository
                .findByProfesorIdAndEstadoOrderByCoberturaAusenciaFechaDescCoberturaHoraInicioAsc(
                        profesorId, "ASIGNADA");
    }

    public List<Guardia> listarAsignadasPorFecha(LocalDate fecha) {
        return guardiaRepository
                .findByCoberturaAusenciaFechaAndEstadoOrderByCoberturaHoraInicioAscCoberturaGrupoNombreAsc(
                        fecha, "ASIGNADA");
    }

    /**
     * Profesores a los que se puede asignar una cobertura pendiente.
     */
    public List<Profesor> buscarCandidatos(Long coberturaId) {

        Cobertura cobertura = coberturaRepository
                .findById(coberturaId).orElse(null);

        if (cobertura == null) {
            throw new NoEncontradoException(
                    "Cobertura no encontrada");
        }

        // Mismo mensaje que asignar: no se ofrece una lista que luego no se puede usar
        if (!cobertura.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La cobertura no está pendiente");
        }

        return candidatos(cobertura, null);
    }

    /**
     * Profesores a los que se puede pasar una guardia asignada.
     * No incluye al que ya la tiene.
     */
    public List<Profesor> buscarCandidatosParaCambiar(Long guardiaId) {

        Guardia guardia = buscarPorId(guardiaId);

        if (guardia == null) {
            throw new NoEncontradoException(
                    "Guardia no encontrada");
        }

        // Mismo mensaje que modificar
        if (!guardia.getEstado().equals("ASIGNADA")) {
            throw new IllegalArgumentException(
                    "La guardia no está asignada");
        }

        List<Profesor> candidatos =
                candidatos(guardia.getCobertura(), guardiaId);

        candidatos.removeIf(profesor ->
                profesor.getId().equals(guardia.getProfesor().getId()));

        return candidatos;
    }

    /**
     * @param guardiaActualId al cambiar el profesor de una guardia, su id:
     *                        así esa guardia no cuenta como solape. Al
     *                        asignar una guardia nueva, {@code null}.
     */
    private List<Profesor> candidatos(
            Cobertura cobertura, Long guardiaActualId) {

        List<Profesor> candidatos = new ArrayList<>();

        List<Profesor> profesores =
                profesorService.listarActivos();

        for (Profesor profesor : profesores) {

            if (puedeRealizarGuardia(
                    profesor, cobertura, guardiaActualId)) {

                candidatos.add(profesor);
            }
        }

        ordenarPorGuardias(candidatos);

        return candidatos;
    }

    /**
     * De menos a más guardias ASIGNADA. Se baraja antes de ordenar: como el
     * orden es estable, los que empatan quedan al azar.
     */
    private void ordenarPorGuardias(List<Profesor> candidatos) {

        if (candidatos.size() < 2) {
            return;
        }

        Map<Long, Long> guardias = new HashMap<>();

        for (ConteoGuardias conteo :
                guardiaRepository.contarAsignadasPorProfesor(
                        PRIMER_DIA, ULTIMO_DIA)) {

            guardias.put(conteo.profesor().getId(), conteo.guardias());
        }

        Collections.shuffle(candidatos, azar);

        candidatos.sort(Comparator.comparing(
                profesor -> guardias.getOrDefault(profesor.getId(), 0L)));
    }

    /**
     * Guardias ASIGNADA de cada profesor, también los desactivados y los que
     * tienen 0, de más a menos y a igual número por apellidos y nombre.
     *
     * @param desde primer día (incluido); null = desde siempre
     * @param hasta último día (incluido); null = sin límite
     */
    public List<ConteoGuardias> estadisticas(LocalDate desde, LocalDate hasta) {

        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException(
                    "La fecha de inicio no puede ser posterior a la de fin");
        }

        List<ConteoGuardias> conteos = new ArrayList<>(
                guardiaRepository.contarAsignadasPorProfesor(
                        desde != null ? desde : PRIMER_DIA,
                        hasta != null ? hasta : ULTIMO_DIA));

        // Alfabético en español: «Álvarez» va con la A, no detrás de la Z
        Collator alfabeto = Collator.getInstance(Locale.forLanguageTag("es"));

        conteos.sort(Comparator
                .comparingLong(ConteoGuardias::guardias).reversed()
                .thenComparing(c -> c.profesor().getUsuario().getApellidos(),
                        alfabeto)
                .thenComparing(c -> c.profesor().getUsuario().getNombre(),
                        alfabeto));

        return conteos;
    }

    public boolean puedeRealizarGuardia(
            Profesor profesor, Cobertura cobertura,
            Long guardiaActualId) {

        if (!profesor.getUsuario().isActivo()) {
            return false;
        }

        if (profesor.getId().equals(
                cobertura.getAusencia().getProfesor().getId())) {

            return false;
        }

        LocalDate fecha = cobertura.getAusencia().getFecha();

        int diaSemana = fecha.getDayOfWeek().getValue();

        LocalTime inicio = cobertura.getHoraInicio();
        LocalTime fin = cobertura.getHoraFin();

        if (!disponibilidadService.estaDisponible(
                profesor.getId(), diaSemana, inicio, fin)) {

            return false;
        }

        List<Horario> horarios =
                horarioService.listarPorProfesorYDia(
                        profesor.getId(), diaSemana);

        for (Horario horario : horarios) {

            if (horarioService.coincidenHoras(
                    inicio, fin,
                    horario.getHoraInicio(),
                    horario.getHoraFin())) {

                return false;
            }
        }

        List<Ausencia> ausencias =
                ausenciaRepository.findByProfesorIdAndFecha(
                        profesor.getId(), fecha);

        for (Ausencia ausencia : ausencias) {

            if (ausencia.getEstado().equals("RECHAZADA")) {
                continue;
            }

            if (horarioService.coincidenHoras(
                    inicio, fin,
                    ausencia.getHoraInicio(),
                    ausencia.getHoraFin())) {

                return false;
            }
        }

        List<Guardia> guardias =
                guardiaRepository
                        .findByProfesorIdAndCoberturaAusenciaFecha(
                                profesor.getId(), fecha);

        for (Guardia guardia : guardias) {

            if (!guardia.getEstado().equals("ASIGNADA")) {
                continue;
            }

            if (guardia.getId().equals(guardiaActualId)) {
                continue;
            }

            Cobertura otraCobertura = guardia.getCobertura();

            if (horarioService.coincidenHoras(
                    inicio, fin,
                    otraCobertura.getHoraInicio(),
                    otraCobertura.getHoraFin())) {

                return false;
            }
        }

        return true;
    }

    @Transactional
    public Guardia asignar(Long coberturaId, Long profesorId) {

        // Bloqueada: dos asignaciones simultáneas de la misma cobertura van
        // una detrás de otra y la segunda recibe «La cobertura no está pendiente»
        Cobertura cobertura = coberturaRepository
                .findBloqueadaById(coberturaId).orElse(null);

        if (cobertura == null) {
            throw new NoEncontradoException(
                    "Cobertura no encontrada");
        }

        Profesor profesor = buscarProfesor(profesorId);

        if (!cobertura.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La cobertura no está pendiente");
        }

        if (!cobertura.getAusencia().getEstado().equals("ACEPTADA")) {
            throw new IllegalArgumentException(
                    "La ausencia no está aceptada");
        }

        if (guardiaRepository.existsByCoberturaIdAndEstado(
                coberturaId, "ASIGNADA")) {

            throw new IllegalArgumentException(
                    "La cobertura ya tiene una guardia asignada");
        }

        if (!puedeRealizarGuardia(profesor, cobertura, null)) {
            throw new IllegalArgumentException(
                    "El profesor no está disponible");
        }

        Guardia guardia = new Guardia();

        guardia.setCobertura(cobertura);
        guardia.setProfesor(profesor);
        guardia.setEstado("ASIGNADA");

        guardiaRepository.save(guardia);

        cobertura.setEstado("CUBIERTA");

        coberturaRepository.save(cobertura);

        return guardia;
    }

    @Transactional
    public Guardia modificar(Long guardiaId, Long profesorId) {

        Guardia guardia = buscarBloqueada(guardiaId);

        Profesor profesor = buscarProfesor(profesorId);

        if (!guardia.getEstado().equals("ASIGNADA")) {
            throw new IllegalArgumentException(
                    "La guardia no está asignada");
        }

        // Los candidatos no lo ofrecen: no se acepta un cambio que no cambia nada
        if (guardia.getProfesor().getId().equals(profesor.getId())) {
            throw new IllegalArgumentException(
                    "El profesor ya tiene esta guardia");
        }

        if (!puedeRealizarGuardia(
                profesor, guardia.getCobertura(), guardiaId)) {

            throw new IllegalArgumentException(
                    "El profesor no está disponible");
        }

        guardia.setProfesor(profesor);

        return guardiaRepository.save(guardia);
    }

    @Transactional
    public void cancelar(Long guardiaId) {

        Guardia guardia = buscarBloqueada(guardiaId);

        if (!guardia.getEstado().equals("ASIGNADA")) {
            throw new IllegalArgumentException(
                    "La guardia ya está cancelada");
        }

        marcarCancelada(guardia);
    }

    /**
     * Al aceptar una ausencia: cancela las guardias ASIGNADA del profesor
     * ausente que coinciden con sus horas. Sus coberturas vuelven a
     * PENDIENTE, como al cancelar una guardia a mano.
     *
     * @return las coberturas que quedan libres (son de otras ausencias)
     */
    @Transactional
    public List<Cobertura> cancelarPorAusencia(Ausencia ausencia) {

        List<Cobertura> liberadas = new ArrayList<>();

        List<Guardia> guardias =
                guardiaRepository
                        .findByProfesorIdAndCoberturaAusenciaFecha(
                                ausencia.getProfesor().getId(),
                                ausencia.getFecha());

        for (Guardia guardia : guardias) {

            if (!guardia.getEstado().equals("ASIGNADA")) {
                continue;
            }

            Cobertura cobertura = guardia.getCobertura();

            if (horarioService.coincidenHoras(
                    ausencia.getHoraInicio(),
                    ausencia.getHoraFin(),
                    cobertura.getHoraInicio(),
                    cobertura.getHoraFin())) {

                marcarCancelada(guardia);

                liberadas.add(cobertura);
            }
        }

        return liberadas;
    }

    /**
     * B6.b: asigna cada cobertura al primer candidato (el que menos guardias
     * tiene). Se recorren por hora de inicio y los candidatos se calculan de
     * nuevo en cada una: así cuentan las guardias recién asignadas y no le
     * caen todas al mismo profesor. Una cobertura sin candidatos se queda
     * PENDIENTE, sin error: queda para jefatura.
     */
    @Transactional
    public void asignarAutomaticamente(List<Cobertura> coberturas) {

        List<Cobertura> ordenadas = new ArrayList<>(coberturas);

        ordenadas.sort(Comparator.comparing(Cobertura::getHoraInicio));

        for (Cobertura cobertura : ordenadas) {

            List<Profesor> candidatos = candidatos(cobertura, null);

            if (!candidatos.isEmpty()) {
                // Pasa por las mismas comprobaciones que una asignación a mano
                asignar(cobertura.getId(), candidatos.get(0).getId());
            }
        }
    }

    /**
     * Desactiva un profesor y cancela sus guardias ASIGNADA desde una fecha
     * (la de hoy): sus coberturas vuelven a PENDIENTE para que jefatura las
     * reasigne. Todo en la misma transacción. Vive aquí y no en
     * ProfesorService porque GuardiaService ya depende de ProfesorService.
     */
    @Transactional
    public void desactivarProfesor(Long profesorId, LocalDate desde) {

        profesorService.desactivar(profesorId);

        List<Guardia> guardias =
                guardiaRepository
                        .findByProfesorIdAndEstadoAndCoberturaAusenciaFechaGreaterThanEqual(
                                profesorId, "ASIGNADA", desde);

        for (Guardia guardia : guardias) {
            marcarCancelada(guardia);
        }
    }

    private void marcarCancelada(Guardia guardia) {

        guardia.setEstado("CANCELADA");

        guardiaRepository.save(guardia);

        Cobertura cobertura = guardia.getCobertura();

        cobertura.setEstado("PENDIENTE");

        coberturaRepository.save(cobertura);
    }

    /**
     * Para cambiar o cancelar: lee la guardia bloqueada hasta el final de la
     * transacción, como asignar hace con la cobertura. Si llegan a la vez un
     * cambio y una cancelación, la segunda espera y lee la guardia como la
     * dejó la primera. Tiene que ser la primera lectura de la guardia en la
     * transacción: si no, Hibernate devolvería la copia que ya tuviera leída.
     */
    private Guardia buscarBloqueada(Long guardiaId) {
        return guardiaRepository.findBloqueadaById(guardiaId)
                .orElseThrow(() -> new NoEncontradoException(
                        "Guardia no encontrada"));
    }

    private Profesor buscarProfesor(Long profesorId) {
        // 404 si no existe
        return profesorService.buscarPorId(profesorId);
    }
}