package com.guardia.backend.repository;

import com.guardia.backend.entity.Guardia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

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
}