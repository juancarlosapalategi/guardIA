package com.guardia.backend.repository;

import com.guardia.backend.entity.Guardia;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    // Guardias ASIGNADA de cada profesor (activo o no) entre dos fechas, ambas
    // incluidas, según la fecha de la ausencia. Salen también los que tienen 0:
    // el filtro va dentro de la subconsulta, no en un WHERE sobre un JOIN, que
    // los haría desaparecer.
    @Query("""
            select new com.guardia.backend.repository.ConteoGuardias(p,
                (select count(g) from Guardia g
                  where g.profesor = p
                    and g.estado = 'ASIGNADA'
                    and g.cobertura.ausencia.fecha >= :desde
                    and g.cobertura.ausencia.fecha <= :hasta))
            from Profesor p
            """)
    List<ConteoGuardias> contarAsignadasPorProfesor(
            @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    // SELECT ... FOR UPDATE, como CoberturaRepository.findBloqueadaById: si llegan
    // a la vez un cambio y una cancelación de la misma guardia, van una detrás
    // de otra y la segunda la lee ya cambiada o cancelada.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Guardia> findBloqueadaById(Long id);
}