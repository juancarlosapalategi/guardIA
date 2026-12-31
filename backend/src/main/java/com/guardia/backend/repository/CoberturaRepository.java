package com.guardia.backend.repository;

import com.guardia.backend.entity.Cobertura;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface CoberturaRepository
        extends JpaRepository<Cobertura, Long> {

    List<Cobertura> findByAusenciaId(Long ausenciaId);

    List<Cobertura> findByEstado(String estado);

    List<Cobertura> findByAusenciaFecha(LocalDate fecha);

    // Por hora y, a la misma hora, por grupo
    List<Cobertura> findByAusenciaFechaAndEstadoOrderByHoraInicioAscGrupoNombreAsc(
            LocalDate fecha, String estado);

    boolean existsByAusenciaId(Long ausenciaId);
}