package com.guardia.backend.service;

import com.guardia.backend.entity.Horario;
import com.guardia.backend.repository.HorarioRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
public class HorarioService {

    private final HorarioRepository horarioRepository;

    public HorarioService(HorarioRepository horarioRepository) {
        this.horarioRepository = horarioRepository;
    }

    public List<Horario> listar() {
        return horarioRepository
                .findAllByOrderByDiaSemanaAscHoraInicioAsc();
    }

    public Horario buscarPorId(Long id) {
        return horarioRepository.findById(id).orElse(null);
    }

    public List<Horario> listarPorProfesor(Long profesorId) {

        return horarioRepository
                .findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(profesorId);
    }

    public List<Horario> listarPorGrupo(Long grupoId) {
        return horarioRepository.findByGrupoId(grupoId);
    }

    public List<Horario> listarPorProfesorYDia(Long profesorId,
                                               int diaSemana) {

        return horarioRepository
                .findByProfesorIdAndDiaSemana(profesorId, diaSemana);
    }

    public Horario guardar(Horario horario) {

        if (horario.getProfesor() == null || horario.getGrupo() == null) {
            throw new IllegalArgumentException("Selecciona un profesor y un grupo");
        }

        if (horario.getDiaSemana() < 1 || horario.getDiaSemana() > 5) {
            throw new IllegalArgumentException("El día no es válido");
        }

        if (horario.getHoraInicio() == null
                || horario.getHoraFin() == null
                || !horario.getHoraInicio().isBefore(horario.getHoraFin())) {

            throw new IllegalArgumentException("Las horas no son válidas");
        }

        if (profesorOcupado(horario)) {
            throw new IllegalArgumentException(
                    "El profesor ya tiene una clase en ese horario");
        }

        if (grupoOcupado(horario)) {
            throw new IllegalArgumentException(
                    "El grupo ya tiene una clase en ese horario");
        }

        return horarioRepository.save(horario);
    }

    public void eliminar(Long id) {
        horarioRepository.deleteById(id);
    }

    private boolean profesorOcupado(Horario horario) {

        List<Horario> horarios = horarioRepository
                .findByProfesorIdAndDiaSemana(
                        horario.getProfesor().getId(),
                        horario.getDiaSemana());

        for (Horario existente : horarios) {

            if (existente.getId().equals(horario.getId())) {
                continue;
            }

            if (coincidenHoras(
                    horario.getHoraInicio(),
                    horario.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                return true;
            }
        }

        return false;
    }

    private boolean grupoOcupado(Horario horario) {

        List<Horario> horarios = horarioRepository
                .findByGrupoIdAndDiaSemana(
                        horario.getGrupo().getId(),
                        horario.getDiaSemana());

        for (Horario existente : horarios) {

            if (existente.getId().equals(horario.getId())) {
                continue;
            }

            if (coincidenHoras(
                    horario.getHoraInicio(),
                    horario.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                return true;
            }
        }

        return false;
    }

    public boolean coincidenHoras(LocalTime inicio1, LocalTime fin1,
                                  LocalTime inicio2, LocalTime fin2) {

        return inicio1.isBefore(fin2) && fin1.isAfter(inicio2);
    }
}