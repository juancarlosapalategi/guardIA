package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.AusenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AusenciaService {

    private static final List<String> ESTADOS =
            List.of("PENDIENTE", "ACEPTADA", "RECHAZADA");

    // Hasta cuántos días atrás se puede registrar una ausencia
    private static final int DIAS_ATRAS = 30;

    private final AusenciaRepository ausenciaRepository;
    private final CoberturaService coberturaService;
    private final GuardiaService guardiaService;
    private final HorarioService horarioService;
    private final ProfesorService profesorService;

    public AusenciaService(AusenciaRepository ausenciaRepository,
                           CoberturaService coberturaService,
                           GuardiaService guardiaService,
                           HorarioService horarioService,
                           ProfesorService profesorService) {

        this.ausenciaRepository = ausenciaRepository;
        this.coberturaService = coberturaService;
        this.guardiaService = guardiaService;
        this.horarioService = horarioService;
        this.profesorService = profesorService;
    }

    /**
     * Todas las ausencias, o solo las de un estado.
     *
     * @param estado PENDIENTE, ACEPTADA o RECHAZADA; null o vacío = todas
     */
    public List<Ausencia> listar(String estado) {

        if (estado == null || estado.isBlank()) {
            return ausenciaRepository.findAllByOrderByFechaDescHoraInicioAsc();
        }

        if (!ESTADOS.contains(estado)) {
            throw new IllegalArgumentException("Estado no válido");
        }

        return ausenciaRepository
                .findByEstadoOrderByFechaDescHoraInicioAsc(estado);
    }

    public Ausencia buscarPorId(Long id) {
        return ausenciaRepository.findById(id).orElse(null);
    }

    public List<Ausencia> listarPorProfesor(Long profesorId) {
        return ausenciaRepository
                .findByProfesorIdOrderByFechaDescHoraInicioAsc(profesorId);
    }

    public List<Ausencia> listarPorFecha(LocalDate fecha) {
        return ausenciaRepository.findByFecha(fecha);
    }

    /**
     * Registra una ausencia PENDIENTE. La usan el profesor (para sí mismo)
     * y jefatura (para cualquier profesor).
     *
     * @param hoy fecha de hoy en Madrid (la pasa el controlador): la ausencia
     *            puede ser de hasta 30 días atrás (una baja que se registra
     *            después) y de hasta un año en adelante
     */
    @Transactional
    public Ausencia registrar(Long profesorId, LocalDate fecha,
                              LocalTime horaInicio, LocalTime horaFin,
                              String observaciones, LocalDate hoy) {

        if (profesorId == null) {
            throw new IllegalArgumentException(
                    "Selecciona un profesor");
        }

        // 404 si no existe
        Profesor profesor = profesorService.buscarPorId(profesorId);

        if (!profesor.getUsuario().isActivo()) {
            throw new IllegalArgumentException(
                    "El profesor no está activo");
        }

        Ausencia ausencia = new Ausencia();

        ausencia.setProfesor(profesor);
        ausencia.setFecha(fecha);
        ausencia.setHoraInicio(HorarioService.sinSegundos(horaInicio));
        ausencia.setHoraFin(HorarioService.sinSegundos(horaFin));
        ausencia.setObservaciones(observaciones);

        if (ausencia.getFecha() == null) {
            throw new IllegalArgumentException(
                    "Selecciona una fecha");
        }

        if (ausencia.getFecha().isBefore(hoy.minusDays(DIAS_ATRAS))
                || ausencia.getFecha().isAfter(hoy.plusYears(1))) {

            throw new IllegalArgumentException(
                    "La fecha debe estar entre hace 30 días y dentro de un año");
        }

        if (ausencia.getFecha().getDayOfWeek().getValue() > 5) {
            throw new IllegalArgumentException(
                    "La ausencia debe corresponder a un día lectivo");
        }

        if (ausencia.getHoraInicio() == null
                || ausencia.getHoraFin() == null
                || !ausencia.getHoraInicio()
                .isBefore(ausencia.getHoraFin())) {

            throw new IllegalArgumentException(
                    "Las horas no son válidas");
        }

        List<Ausencia> ausencias =
                ausenciaRepository.findByProfesorIdAndFecha(
                        ausencia.getProfesor().getId(),
                        ausencia.getFecha());

        for (Ausencia existente : ausencias) {

            if (existente.getEstado().equals("RECHAZADA")) {
                continue;
            }

            if (horarioService.coincidenHoras(
                    ausencia.getHoraInicio(),
                    ausencia.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                throw new IllegalArgumentException(
                        "Ya existe una ausencia en ese horario");
            }
        }

        ausencia.setEstado("PENDIENTE");

        return ausenciaRepository.save(ausencia);
    }

    /**
     * @param asignar true = asignar cada cobertura que queda sin cubrir (las
     *                nuevas y las que tenía el ausente como guardia) a su
     *                primer candidato, en la misma transacción (B6.b)
     */
    @Transactional
    public void aceptar(Long id, boolean asignar) {

        Ausencia ausencia = buscarBloqueada(id);

        if (!ausencia.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La ausencia ya ha sido revisada");
        }

        ausencia.setEstado("ACEPTADA");

        ausenciaRepository.save(ausencia);

        List<Cobertura> sinCubrir = new ArrayList<>(
                coberturaService.generarCoberturas(ausencia));

        // Un profesor ausente no puede hacer las guardias que tenía a esas horas
        sinCubrir.addAll(guardiaService.cancelarPorAusencia(ausencia));

        if (asignar) {
            guardiaService.asignarAutomaticamente(sinCubrir);
        }
    }

    @Transactional
    public void rechazar(Long id) {

        Ausencia ausencia = buscarBloqueada(id);

        if (!ausencia.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La ausencia ya ha sido revisada");
        }

        ausencia.setEstado("RECHAZADA");

        ausenciaRepository.save(ausencia);
    }

    /**
     * Para aceptar o rechazar: lee la ausencia bloqueada hasta el final de la
     * transacción. Si llegan dos revisiones a la vez, la segunda espera y la
     * lee ya revisada («La ausencia ya ha sido revisada»). Tiene que ser la
     * primera lectura de la ausencia en la transacción: si no, Hibernate
     * devolvería la copia que ya tuviera leída.
     */
    private Ausencia buscarBloqueada(Long id) {
        return ausenciaRepository.findBloqueadaById(id)
                .orElseThrow(() -> new NoEncontradoException(
                        "Ausencia no encontrada"));
    }
}