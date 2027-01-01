package com.guardia.backend.service;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.repository.CoberturaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CoberturaService {

    private final CoberturaRepository coberturaRepository;
    private final HorarioService horarioService;

    public CoberturaService(
            CoberturaRepository coberturaRepository,
            HorarioService horarioService) {

        this.coberturaRepository = coberturaRepository;
        this.horarioService = horarioService;
    }

    public List<Cobertura> listar() {
        return coberturaRepository.findAll();
    }

    public Cobertura buscarPorId(Long id) {
        return coberturaRepository.findById(id).orElse(null);
    }

    public List<Cobertura> listarPorAusencia(Long ausenciaId) {
        return coberturaRepository.findByAusenciaId(ausenciaId);
    }

    public List<Cobertura> listarPorFecha(LocalDate fecha) {
        return coberturaRepository.findByAusenciaFecha(fecha);
    }

    public List<Cobertura> listarPendientes() {
        return coberturaRepository.findByEstado("PENDIENTE");
    }

    public List<Cobertura> listarPendientesPorFecha(LocalDate fecha) {

        return coberturaRepository
                .findByAusenciaFechaAndEstadoOrderByHoraInicioAscGrupoNombreAsc(
                        fecha, "PENDIENTE");
    }

    /**
     * @return las coberturas creadas (vacía si la ausencia ya las tenía)
     */
    @Transactional
    public List<Cobertura> generarCoberturas(Ausencia ausencia) {

        if (!ausencia.getEstado().equals("ACEPTADA")) {
            throw new IllegalArgumentException(
                    "La ausencia debe estar aceptada");
        }

        List<Cobertura> creadas = new ArrayList<>();

        if (coberturaRepository.existsByAusenciaId(ausencia.getId())) {
            return creadas;
        }

        int diaSemana = ausencia.getFecha()
                .getDayOfWeek().getValue();

        List<Horario> horarios =
                horarioService.listarPorProfesorYDia(
                        ausencia.getProfesor().getId(),
                        diaSemana);

        for (Horario horario : horarios) {

            if (horarioService.coincidenHoras(
                    ausencia.getHoraInicio(),
                    ausencia.getHoraFin(),
                    horario.getHoraInicio(),
                    horario.getHoraFin())) {

                LocalTime inicio = horario.getHoraInicio();
                LocalTime fin = horario.getHoraFin();

                if (ausencia.getHoraInicio().isAfter(inicio)) {
                    inicio = ausencia.getHoraInicio();
                }

                if (ausencia.getHoraFin().isBefore(fin)) {
                    fin = ausencia.getHoraFin();
                }

                Cobertura cobertura = new Cobertura();

                cobertura.setAusencia(ausencia);
                cobertura.setGrupo(horario.getGrupo());
                cobertura.setMateria(horario.getMateria());
                cobertura.setHoraInicio(inicio);
                cobertura.setHoraFin(fin);
                cobertura.setEstado("PENDIENTE");

                coberturaRepository.save(cobertura);

                creadas.add(cobertura);
            }
        }

        return creadas;
    }
}