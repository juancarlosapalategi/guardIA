package com.guardia.backend.repository;

import com.guardia.backend.entity.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProfesorRepository extends JpaRepository<Profesor, Long> {

    Optional<Profesor> findByUsuarioId(Long usuarioId);

    Optional<Profesor> findByUsuarioEmail(String email);

    List<Profesor> findByUsuarioActivoTrue();

    List<Profesor> findAllByOrderByUsuarioApellidosAsc();
}