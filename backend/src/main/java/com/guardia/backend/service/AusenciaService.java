package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.repository.AusenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AusenciaService {

    private final AusenciaRepository ausenciaRepository;
    private final CoberturaService coberturaService;
    private final HorarioService horarioService;

    public AusenciaService(AusenciaRepository ausenciaRepository,
                           CoberturaService coberturaService,
                           HorarioService horarioService) {

        this.ausenciaRepository = ausenciaRepository;
        this.coberturaService = coberturaService;
        this.horarioService = horarioService;
    }

    public List<Ausencia> listar() {
        return ausenciaRepository.findAllByOrderByFechaDesc();
    }

    public Ausencia buscarPorId(Long id) {
        return ausenciaRepository.findById(id).orElse(null);
    }

    public List<Ausencia> listarPorProfesor(Long profesorId) {
        return ausenciaRepository
                .findByProfesorIdOrderByFechaDesc(profesorId);
    }

    public List<Ausencia> listarPorFecha(LocalDate fecha) {
        return ausenciaRepository.findByFecha(fecha);
    }

    public List<Ausencia> listarPendientes() {
        return ausenciaRepository.findByEstado("PENDIENTE");
    }

    @Transactional
    public Ausencia registrar(Ausencia ausencia) {

        if (ausencia.getId() != null) {
            throw new IllegalArgumentException(
                    "La ausencia debe ser nueva");
        }

        if (ausencia.getProfesor() == null
                || ausencia.getProfesor().getId() == null) {

            throw new IllegalArgumentException(
                    "Selecciona un profesor");
        }

        if (!ausencia.getProfesor().getUsuario().isActivo()) {
            throw new IllegalArgumentException(
                    "El profesor no está activo");
        }

        if (ausencia.getFecha() == null) {
            throw new IllegalArgumentException(
                    "Selecciona una fecha");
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

    @Transactional
    public void aceptar(Long id) {

        Ausencia ausencia = buscarPorId(id);

        if (ausencia == null) {
            throw new IllegalArgumentException(
                    "Ausencia no encontrada");
        }

        if (!ausencia.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La ausencia ya ha sido revisada");
        }

        ausencia.setEstado("ACEPTADA");

        ausenciaRepository.save(ausencia);

        coberturaService.generarCoberturas(ausencia);
    }

    @Transactional
    public void rechazar(Long id) {

        Ausencia ausencia = buscarPorId(id);

        if (ausencia == null) {
            throw new IllegalArgumentException(
                    "Ausencia no encontrada");
        }

        if (!ausencia.getEstado().equals("PENDIENTE")) {
            throw new IllegalArgumentException(
                    "La ausencia ya ha sido revisada");
        }

        ausencia.setEstado("RECHAZADA");

        ausenciaRepository.save(ausencia);
    }
}