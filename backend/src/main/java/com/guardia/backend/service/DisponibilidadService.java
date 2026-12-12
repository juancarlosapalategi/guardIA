package com.guardia.backend.service;

import com.guardia.backend.entity.Disponibilidad;
import com.guardia.backend.repository.DisponibilidadRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
public class DisponibilidadService {

    private final DisponibilidadRepository disponibilidadRepository;
    private final HorarioService horarioService;

    public DisponibilidadService(
            DisponibilidadRepository disponibilidadRepository,
            HorarioService horarioService) {

        this.disponibilidadRepository = disponibilidadRepository;
        this.horarioService = horarioService;
    }

    public List<Disponibilidad> listar() {

        return disponibilidadRepository
                .findAllByOrderByDiaSemanaAscHoraInicioAsc();
    }

    public Disponibilidad buscarPorId(Long id) {
        return disponibilidadRepository.findById(id).orElse(null);
    }

    public List<Disponibilidad> listarPorProfesor(Long profesorId) {

        return disponibilidadRepository
                .findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(profesorId);
    }

    public List<Disponibilidad> listarPorDia(int diaSemana) {
        return disponibilidadRepository.findByDiaSemana(diaSemana);
    }

    public Disponibilidad guardar(Disponibilidad disponibilidad) {

        if (disponibilidad.getProfesor() == null) {
            throw new IllegalArgumentException("Selecciona un profesor");
        }

        if (disponibilidad.getDiaSemana() < 1
                || disponibilidad.getDiaSemana() > 5) {

            throw new IllegalArgumentException("El día no es válido");
        }

        if (disponibilidad.getHoraInicio() == null
                || disponibilidad.getHoraFin() == null
                || !disponibilidad.getHoraInicio()
                .isBefore(disponibilidad.getHoraFin())) {

            throw new IllegalArgumentException("Las horas no son válidas");
        }

        List<Disponibilidad> disponibilidades =
                disponibilidadRepository.findByProfesorIdAndDiaSemana(
                        disponibilidad.getProfesor().getId(),
                        disponibilidad.getDiaSemana());

        for (Disponibilidad existente : disponibilidades) {

            if (existente.getId().equals(disponibilidad.getId())) {
                continue;
            }

            if (horarioService.coincidenHoras(
                    disponibilidad.getHoraInicio(),
                    disponibilidad.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                throw new IllegalArgumentException(
                        "Ya existe una disponibilidad en ese horario");
            }
        }

        return disponibilidadRepository.save(disponibilidad);
    }

    public void eliminar(Long id) {
        disponibilidadRepository.deleteById(id);
    }

    public boolean estaDisponible(Long profesorId, int diaSemana,
                                  LocalTime horaInicio, LocalTime horaFin) {

        List<Disponibilidad> disponibilidades =
                disponibilidadRepository.findByProfesorIdAndDiaSemana(
                        profesorId, diaSemana);

        for (Disponibilidad disponibilidad : disponibilidades) {

            if (!horaInicio.isBefore(disponibilidad.getHoraInicio())
                    && !horaFin.isAfter(disponibilidad.getHoraFin())) {

                return true;
            }
        }

        return false;
    }
}