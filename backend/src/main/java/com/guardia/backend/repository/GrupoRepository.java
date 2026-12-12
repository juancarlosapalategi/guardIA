package com.guardia.backend.repository;

import com.guardia.backend.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GrupoRepository extends JpaRepository<Grupo, Long> {

    List<Grupo> findByActivoTrue();

    List<Grupo> findAllByOrderByNombreAsc();

    boolean existsByNombre(String nombre);
}