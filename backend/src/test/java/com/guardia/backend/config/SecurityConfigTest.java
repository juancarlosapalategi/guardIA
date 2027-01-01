package com.guardia.backend.config;

import com.guardia.backend.controller.AuthController;
import com.guardia.backend.controller.GrupoController;
import com.guardia.backend.controller.ZonaProfesorController;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.entity.Usuario;
import com.guardia.backend.service.AusenciaService;
import com.guardia.backend.service.GrupoService;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.HorarioService;
import com.guardia.backend.service.ProfesorService;
import com.guardia.backend.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Comprueba las reglas por rol de SecurityConfig sin BD: solo la capa web,
// con los servicios simulados
@WebMvcTest({AuthController.class, GrupoController.class, ZonaProfesorController.class})
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private ProfesorService profesorService;
    @MockitoBean
    private GrupoService grupoService;
    @MockitoBean
    private HorarioService horarioService;
    @MockitoBean
    private GuardiaService guardiaService;
    @MockitoBean
    private AusenciaService ausenciaService;

    @Test
    void sinCredencialesDa401EnCualquierZona() throws Exception {
        mockMvc.perform(get("/api/auth/yo")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/grupos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/profesor/horario")).andExpect(status().isUnauthorized());
    }

    @Test
    void el401LlevaMensajeYLaCabeceraDeHttpBasic() throws Exception {
        mockMvc.perform(get("/api/admin/grupos"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"guardIA\""))
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void conContrasenaMalaDa401() throws Exception {
        // No hay usuarios reales en esta prueba: cualquier credencial es mala
        mockMvc.perform(get("/api/admin/grupos").with(httpBasic("admin@guardia.local", "mala")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    @WithMockUser(roles = "PROFESOR")
    void unProfesorNoEntraEnLaZonaDeJefatura() throws Exception {
        mockMvc.perform(get("/api/admin/grupos"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permiso para hacer esto"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void jefaturaNoEntraEnLaZonaDelProfesor() throws Exception {
        mockMvc.perform(get("/api/profesor/horario")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void jefaturaEntraEnSuZona() throws Exception {
        when(grupoService.listar()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/grupos")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "ana@guardia.local", roles = "PROFESOR")
    void unProfesorEntraEnSuZona() throws Exception {
        Profesor profesor = new Profesor();
        profesor.setId(5L);
        when(profesorService.buscarPorEmail("ana@guardia.local")).thenReturn(profesor);
        when(horarioService.listarPorProfesor(5L)).thenReturn(List.of());

        mockMvc.perform(get("/api/profesor/horario")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "ana@guardia.local", roles = "PROFESOR")
    void cualquierUsuarioAutenticadoPuedeLlamarAAuthYo() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setEmail("ana@guardia.local");
        usuario.setRol("PROFESOR");
        when(usuarioService.buscarPorEmail("ana@guardia.local")).thenReturn(usuario);

        mockMvc.perform(get("/api/auth/yo")).andExpect(status().isOk());
    }
}
