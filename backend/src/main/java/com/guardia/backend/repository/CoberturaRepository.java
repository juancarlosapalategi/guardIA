package com.guardia.backend.repository;

import com.guardia.backend.entity.Cobertura;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CoberturaRepository
        extends JpaRepository<Cobertura, Long> {

    List<Cobertura> findByAusenciaId(Long ausenciaId);

    List<Cobertura> findByEstado(String estado);

    List<Cobertura> findByAusenciaFecha(LocalDate fecha);

    // Por hora y, a la misma hora, por grupo
    List<Cobertura> findByAusenciaFechaAndEstadoOrderByHoraInicioAscGrupoNombreAsc(
            LocalDate fecha, String estado);

    boolean existsByAusenciaId(Long ausenciaId);

    // SELECT ... FOR UPDATE: bloquea la fila hasta el final de la transacción.
    // Si llegan dos asignaciones de la misma cobertura a la vez, la segunda espera
    // a que termine la primera y ya la lee cubierta.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cobertura> findBloqueadaById(Long id);
}