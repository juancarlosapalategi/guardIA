package com.guardia.backend.repository;

import com.guardia.backend.entity.Horario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HorarioRepository extends JpaRepository<Horario, Long> {

    List<Horario> findByProfesorId(Long profesorId);

    List<Horario> findByGrupoId(Long grupoId);

    List<Horario> findByProfesorIdAndDiaSemana(
            Long profesorId, int diaSemana);

    List<Horario> findByGrupoIdAndDiaSemana(
            Long grupoId, int diaSemana);

    List<Horario> findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(
            Long profesorId);

    List<Horario> findAllByOrderByDiaSemanaAscHoraInicioAsc();
}