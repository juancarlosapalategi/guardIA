package com.guardia.backend.repository;

import com.guardia.backend.entity.Guardia;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GuardiaRepository extends JpaRepository<Guardia, Long> {

    List<Guardia> findByCoberturaId(Long coberturaId);

    List<Guardia> findByEstado(String estado);

    // Por hora y, a la misma hora, por grupo
    List<Guardia> findByCoberturaAusenciaFechaAndEstadoOrderByCoberturaHoraInicioAscCoberturaGrupoNombreAsc(
            LocalDate fecha, String estado);

    List<Guardia> findByProfesorIdAndCoberturaAusenciaFecha(
            Long profesorId, LocalDate fecha);

    List<Guardia> findByProfesorIdAndEstadoOrderByCoberturaAusenciaFechaDescCoberturaHoraInicioAsc(
            Long profesorId, String estado);

    List<Guardia> findByProfesorIdAndEstadoAndCoberturaAusenciaFechaGreaterThanEqual(
            Long profesorId, String estado, LocalDate desde);

    List<Guardia> findByCoberturaIdAndEstado(
            Long coberturaId, String estado);

    boolean existsByCoberturaIdAndEstado(
            Long coberturaId, String estado);

    // SELECT ... FOR UPDATE, como CoberturaRepository.findBloqueadaById: si llegan
    // a la vez un cambio y una cancelación de la misma guardia, van una detrás
    // de otra y la segunda la lee ya cambiada o cancelada.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Guardia> findBloqueadaById(Long id);
}