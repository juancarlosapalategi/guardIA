package com.guardia.backend.service;

import com.guardia.backend.entity.Disponibilidad;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.DisponibilidadRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
public class DisponibilidadService {

    private final DisponibilidadRepository disponibilidadRepository;
    private final HorarioService horarioService;
    private final ProfesorService profesorService;

    public DisponibilidadService(
            DisponibilidadRepository disponibilidadRepository,
            HorarioService horarioService,
            ProfesorService profesorService) {

        this.disponibilidadRepository = disponibilidadRepository;
        this.horarioService = horarioService;
        this.profesorService = profesorService;
    }

    public List<Disponibilidad> listar() {

        return disponibilidadRepository
                .findAllByOrderByDiaSemanaAscHoraInicioAsc();
    }

    // Si no existe, NoEncontradoException (404)
    public Disponibilidad buscarPorId(Long id) {
        return disponibilidadRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Disponibilidad no encontrada"));
    }

    public List<Disponibilidad> listarPorProfesor(Long profesorId) {

        return disponibilidadRepository
                .findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(profesorId);
    }

    public List<Disponibilidad> listarPorDia(int diaSemana) {
        return disponibilidadRepository.findByDiaSemana(diaSemana);
    }

    // Profesor inexistente → NoEncontradoException (404)
    public Disponibilidad crear(Long profesorId, int diaSemana,
                                LocalTime horaInicio, LocalTime horaFin,
                                String tipo) {

        return guardar(rellenar(new Disponibilidad(), profesorId, diaSemana,
                horaInicio, horaFin, tipo));
    }

    // Disponibilidad o profesor inexistentes → NoEncontradoException (404)
    public Disponibilidad modificar(Long id, Long profesorId, int diaSemana,
                                    LocalTime horaInicio, LocalTime horaFin,
                                    String tipo) {

        Disponibilidad disponibilidad = buscarPorId(id);

        return guardar(rellenar(disponibilidad, profesorId, diaSemana,
                horaInicio, horaFin, tipo));
    }

    // Busca el profesor y monta la entidad; aún no la valida ni la guarda
    private Disponibilidad rellenar(Disponibilidad disponibilidad,
                                    Long profesorId, int diaSemana,
                                    LocalTime horaInicio, LocalTime horaFin,
                                    String tipo) {

        disponibilidad.setProfesor(profesorService.buscarPorId(profesorId));
        disponibilidad.setDiaSemana(diaSemana);
        disponibilidad.setHoraInicio(HorarioService.sinSegundos(horaInicio));
        disponibilidad.setHoraFin(HorarioService.sinSegundos(horaFin));
        disponibilidad.setTipo(tipo.strip());

        return disponibilidad;
    }

    private Disponibilidad guardar(Disponibilidad disponibilidad) {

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

    // Si no existe, NoEncontradoException (404)
    public void eliminar(Long id) {
        disponibilidadRepository.delete(buscarPorId(id));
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