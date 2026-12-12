package com.guardia.backend.repository;

import com.guardia.backend.entity.Disponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisponibilidadRepository
        extends JpaRepository<Disponibilidad, Long> {

    List<Disponibilidad> findByProfesorId(Long profesorId);

    List<Disponibilidad> findByDiaSemana(int diaSemana);

    List<Disponibilidad> findByProfesorIdAndDiaSemana(
            Long profesorId, int diaSemana);

    List<Disponibilidad> findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(
            Long profesorId);

    List<Disponibilidad> findAllByOrderByDiaSemanaAscHoraInicioAsc();
}