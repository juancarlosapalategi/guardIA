package com.guardia.backend.repository;

import com.guardia.backend.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GrupoRepository extends JpaRepository<Grupo, Long> {

    List<Grupo> findByActivoTrue();

    List<Grupo> findAllByOrderByNombreAsc();

    boolean existsByNombre(String nombre);

    Optional<Grupo> findByNombre(String nombre);
}