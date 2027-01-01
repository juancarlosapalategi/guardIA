package com.guardia.backend.repository;

import com.guardia.backend.entity.Ausencia;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AusenciaRepository extends JpaRepository<Ausencia, Long> {

    List<Ausencia> findByProfesorId(Long profesorId);

    List<Ausencia> findByFecha(LocalDate fecha);

    List<Ausencia> findByProfesorIdAndFecha(
            Long profesorId, LocalDate fecha);

    List<Ausencia> findByFechaAndEstado(
            LocalDate fecha, String estado);

    // Las listas salen con la más reciente primero y, en el mismo día, por hora
    List<Ausencia> findByProfesorIdOrderByFechaDescHoraInicioAsc(
            Long profesorId);

    List<Ausencia> findByEstadoOrderByFechaDescHoraInicioAsc(
            String estado);

    List<Ausencia> findAllByOrderByFechaDescHoraInicioAsc();

    // SELECT ... FOR UPDATE, como CoberturaRepository.findBloqueadaById: si llegan
    // dos revisiones de la misma ausencia a la vez, la segunda espera a que
    // termine la primera y ya la lee revisada.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Ausencia> findBloqueadaById(Long id);
}