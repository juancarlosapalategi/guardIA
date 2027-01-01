package com.guardia.backend.repository;

import com.guardia.backend.entity.Profesor;

// Resultado de GuardiaRepository.contarAsignadasPorProfesor
public record ConteoGuardias(Profesor profesor, long guardias) {
}
