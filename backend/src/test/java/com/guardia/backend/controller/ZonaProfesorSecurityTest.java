package com.guardia.backend.controller;

import com.guardia.backend.config.SecurityConfig;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.service.AusenciaService;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.HorarioService;
import com.guardia.backend.service.ProfesorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ZonaProfesorController.class)
@Import({SecurityConfig.class, ApiErrores.class})
class ZonaProfesorSecurityTest {

    private static final String ADMIN_EMAIL = "admin@guardia.local";
    private static final String PROFESOR_EMAIL = "ana.garcia@guardia.local";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfesorService profesorService;

    @MockitoBean
    private HorarioService horarioService;

    @MockitoBean
    private GuardiaService guardiaService;

    @MockitoBean
    private AusenciaService ausenciaService;

    @BeforeEach
    void setUp() {
        Profesor profesor = new Profesor();
        profesor.setId(7L);
        Usuario usuario = new Usuario();
        usuario.setEmail(PROFESOR_EMAIL);
        usuario.setNombre("Ana");
        usuario.setApellidos("García");
        usuario.setRol("PROFESOR");
        usuario.setActivo(true);
        profesor.setUsuario(usuario);
        when(profesorService.buscarPorEmail(PROFESOR_EMAIL)).thenReturn(profesor);
        when(horarioService.listarPorProfesor(7L)).thenReturn(List.of());
    }

    @Test
    void administradorNoPuedeAccederALaZonaProfesor() throws Exception {
        mockMvc.perform(get("/api/profesor/horario")
                        .with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isForbidden());

        verify(profesorService, never()).buscarPorEmail(ADMIN_EMAIL);
    }

    @Test
    void profesorAutenticadoPuedeAccederALaZonaProfesor() throws Exception {
        mockMvc.perform(get("/api/profesor/horario")
                        .with(user(PROFESOR_EMAIL).roles("PROFESOR")))
                .andExpect(status().isOk());

        verify(horarioService).listarPorProfesor(7L);
    }

    @Test
    void zonaProfesorRequiereAutenticacion() throws Exception {
        mockMvc.perform(get("/api/profesor/horario"))
                .andExpect(status().isUnauthorized());
    }
}
