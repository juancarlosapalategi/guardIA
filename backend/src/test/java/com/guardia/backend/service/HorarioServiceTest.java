package com.guardia.backend.service;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.repository.HorarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test unitario: no arranca Spring ni necesita base de datos.
// El repositorio es un mock que devuelve lo que se le indica en cada caso.
@ExtendWith(MockitoExtension.class)
class HorarioServiceTest {

    private static final int LUNES = 1;

    @Mock
    private HorarioRepository horarioRepository;

    @InjectMocks
    private HorarioService horarioService;

    @Test
    void guardarRechazaUnaClaseQueSolapaConOtraDelProfesor() {
        when(horarioRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(clase(10L, "09:00", "10:00")));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> horarioService.guardar(clase(null, "09:30", "10:30")));

        assertEquals("El profesor ya tiene una clase en ese horario", error.getMessage());
        verify(horarioRepository, never()).save(any());
    }

    @Test
    void guardarAdmiteUnaClaseQueEmpiezaCuandoTerminaLaAnterior() {
        when(horarioRepository.findByProfesorIdAndDiaSemana(1L, LUNES))
                .thenReturn(List.of(clase(10L, "09:00", "10:00")));
        Horario nueva = clase(null, "10:00", "11:00");

        horarioService.guardar(nueva);

        verify(horarioRepository).save(nueva);
    }

    // Clase del lunes del profesor 1 con el grupo 1
    private static Horario clase(Long id, String inicio, String fin) {
        Profesor profesor = new Profesor();
        profesor.setId(1L);

        Grupo grupo = new Grupo();
        grupo.setId(1L);

        Horario horario = new Horario();
        horario.setId(id);
        horario.setProfesor(profesor);
        horario.setGrupo(grupo);
        horario.setDiaSemana(LUNES);
        horario.setHoraInicio(LocalTime.parse(inicio));
        horario.setHoraFin(LocalTime.parse(fin));
        return horario;
    }
}
