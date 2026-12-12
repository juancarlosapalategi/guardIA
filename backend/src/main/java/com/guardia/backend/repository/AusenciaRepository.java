package com.guardia.backend.repository;

import com.guardia.backend.entity.Ausencia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AusenciaRepository extends JpaRepository<Ausencia, Long> {

    List<Ausencia> findByProfesorId(Long profesorId);

    List<Ausencia> findByFecha(LocalDate fecha);

    List<Ausencia> findByEstado(String estado);

    List<Ausencia> findByProfesorIdAndFecha(
            Long profesorId, LocalDate fecha);

    List<Ausencia> findByFechaAndEstado(
            LocalDate fecha, String estado);

    List<Ausencia> findByProfesorIdOrderByFechaDesc(
            Long profesorId);

    List<Ausencia> findAllByOrderByFechaDesc();
}