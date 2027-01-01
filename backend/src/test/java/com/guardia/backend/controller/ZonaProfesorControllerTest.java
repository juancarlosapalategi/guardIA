package com.guardia.backend.controller;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Grupo;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.service.AusenciaService;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.HorarioService;
import com.guardia.backend.service.ProfesorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ZonaProfesorControllerTest {

    private static final String EMAIL = "ana.garcia@guardia.local";

    private final ProfesorService profesorService = mock(ProfesorService.class);
    private final HorarioService horarioService = mock(HorarioService.class);
    private final GuardiaService guardiaService = mock(GuardiaService.class);
    private final AusenciaService ausenciaService = mock(AusenciaService.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ZonaProfesorController(
                        profesorService, horarioService,
                        guardiaService, ausenciaService))
                .setControllerAdvice(new ApiErrores())
                .setValidator(validator)
                .build();
    }

    @Test
    void horarioDevuelveLosDatosDelProfesorAutenticado() throws Exception {
        Profesor profesor = profesor();
        when(profesorService.buscarPorEmail(EMAIL)).thenReturn(profesor);
        when(horarioService.listarPorProfesor(7L))
                .thenReturn(List.of(horario(profesor)));

        mockMvc.perform(get("/api/profesor/horario")
                        .principal(principal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].diaSemana").value(1))
                .andExpect(jsonPath("$[0].materia").value("Matemáticas"))
                .andExpect(jsonPath("$[0].grupo.nombre").value("2º ESO A"))
                .andExpect(jsonPath("$[0].profesor.email").value(EMAIL))
                .andExpect(jsonPath("$[0].profesor.password").doesNotExist());
    }

    @Test
    void registrarAusenciaUsaElProfesorAutenticadoYDevuelve201()
            throws Exception {
        Profesor profesor = profesor();
        when(profesorService.buscarPorEmail(EMAIL)).thenReturn(profesor);
        when(ausenciaService.registrar(any(Ausencia.class)))
                .thenAnswer(invocacion -> {
                    Ausencia ausencia = invocacion.getArgument(0);
                    ausencia.setId(42L);
                    ausencia.setEstado("PENDIENTE");
                    return ausencia;
                });

        mockMvc.perform(post("/api/profesor/ausencias")
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fecha": "2026-12-15",
                                  "horaInicio": "09:00:00",
                                  "horaFin": "10:00:00",
                                  "observaciones": "Cita médica"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.profesor.email").value(EMAIL))
                .andExpect(jsonPath("$.observaciones").value("Cita médica"));

        ArgumentCaptor<Ausencia> captor =
                ArgumentCaptor.forClass(Ausencia.class);
        verify(ausenciaService).registrar(captor.capture());
        Ausencia ausencia = captor.getValue();
        assertSame(profesor, ausencia.getProfesor());
        assertEquals(LocalDate.parse("2026-12-15"), ausencia.getFecha());
        assertEquals(LocalTime.parse("09:00"), ausencia.getHoraInicio());
        assertEquals(LocalTime.parse("10:00"), ausencia.getHoraFin());
    }

    @Test
    void registrarAusenciaRechazaCamposObligatoriosAusentes()
            throws Exception {
        mockMvc.perform(post("/api/profesor/ausencias")
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fecha": "2026-12-15",
                                  "horaInicio": null,
                                  "horaFin": "10:00:00",
                                  "observaciones": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(ausenciaService, never()).registrar(any(Ausencia.class));
    }

    @Test
    void profesorNoEncontradoResponde404() throws Exception {
        when(profesorService.buscarPorEmail(EMAIL)).thenReturn(null);

        mockMvc.perform(get("/api/profesor/ausencias")
                        .principal(principal()))
                .andExpect(status().isNotFound());
    }

    private static Principal principal() {
        return () -> EMAIL;
    }

    private static Profesor profesor() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setNombre("Ana");
        usuario.setApellidos("García");
        usuario.setEmail(EMAIL);
        usuario.setRol("PROFESOR");
        usuario.setActivo(true);

        Profesor profesor = new Profesor();
        profesor.setId(7L);
        profesor.setUsuario(usuario);
        return profesor;
    }

    private static Horario horario(Profesor profesor) {
        Grupo grupo = new Grupo();
        grupo.setId(2L);
        grupo.setNombre("2º ESO A");
        grupo.setEtapa("ESO");
        grupo.setActivo(true);

        Horario horario = new Horario();
        horario.setId(11L);
        horario.setProfesor(profesor);
        horario.setGrupo(grupo);
        horario.setDiaSemana(1);
        horario.setHoraInicio(LocalTime.parse("09:00"));
        horario.setHoraFin(LocalTime.parse("10:00"));
        horario.setMateria("Matemáticas");
        return horario;
    }
}
