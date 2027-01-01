package com.guardia.backend.controller;

import com.guardia.backend.config.SecurityConfig;
import com.guardia.backend.entity.Grupo;
import com.guardia.backend.service.GrupoService;
import com.guardia.backend.service.HorarioService;
import org.hibernate.exception.SnapshotIsolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.SQLException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Comprueba que todos los errores llegan como {"mensaje": "..."} y con el código
// correcto, sin BD: solo la capa web, con los servicios simulados
@WebMvcTest({GrupoController.class, HorarioController.class})
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ApiErroresTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GrupoService grupoService;
    @MockitoBean
    private HorarioService horarioService;

    private ResultActions enviar(String ruta, String json) throws Exception {
        return mockMvc.perform(post(ruta)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static final String HORARIO_VALIDO_SALVO = """
            {"profesorId": %s, "grupoId": 1, "diaSemana": %s,
             "horaInicio": "09:00", "horaFin": "10:00", "materia": "Lengua"}""";

    @Test
    void conVariosErroresDevuelveElDelPrimerCampoDelFormulario() throws Exception {
        enviar("/api/admin/horarios", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Selecciona un profesor"));

        enviar("/api/admin/horarios", """
                {"profesorId": 1, "grupoId": 1, "diaSemana": 1}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Selecciona la hora de inicio"));
    }

    @Test
    void losNumerosDelCuerpoTienenQueSerEnteros() throws Exception {
        for (String profesorId : new String[]{"1.5", "1e2", "1.0", "\"1\""}) {
            enviar("/api/admin/horarios", HORARIO_VALIDO_SALVO.formatted(profesorId, "1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").value("Datos con formato incorrecto"));
        }

        enviar("/api/admin/horarios", HORARIO_VALIDO_SALVO.formatted("1", "\"1\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos con formato incorrecto"));
    }

    @Test
    void losEspaciosDeLosExtremosNoCuentanParaElLimite() throws Exception {
        String cincuenta = "a".repeat(50);
        when(grupoService.crear(any(), any())).thenReturn(new Grupo());

        enviar("/api/admin/grupos", """
                {"nombre": "  %s  ", "etapa": " ESO "}""".formatted(cincuenta))
                .andExpect(status().isCreated());

        verify(grupoService).crear(cincuenta, "ESO");
    }

    @Test
    void unNombreHechoSoloDeEspaciosDurosEstaVacio() throws Exception {
        enviar("/api/admin/grupos", """
                {"nombre": "\\u00A0\\u00A0", "etapa": "ESO"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Escribe el nombre del grupo"));
    }

    @Test
    void unaRutaQueNoExisteDa404ConMensaje() throws Exception {
        mockMvc.perform(get("/api/admin/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Ruta no encontrada"));
    }

    @Test
    void unMetodoNoPermitidoDa405ConMensajeYCabeceraAllow() throws Exception {
        mockMvc.perform(delete("/api/admin/grupos"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.mensaje").value("Método no permitido"));
    }

    @Test
    void unCuerpoQueNoEsJsonDa415ConMensaje() throws Exception {
        mockMvc.perform(post("/api/admin/grupos")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("nombre=1A"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.mensaje").value("Los datos deben enviarse en JSON"));
    }

    @Test
    void unChoqueConOtraPeticionSimultaneaDa409() throws Exception {
        when(grupoService.crear(any(), any()))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry '1A'"));

        enviar("/api/admin/grupos", """
                {"nombre": "1A", "etapa": "ESO"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "Otra persona ha cambiado estos datos a la vez. Vuelve a intentarlo"));
    }

    @Test
    void dosEdicionesALaVezDeLoMismoDan409() throws Exception {
        // Lo que llega cuando MariaDB responde con el error 1020
        when(grupoService.modificar(any(), any(), any()))
                .thenThrow(new JpaSystemException(new SnapshotIsolationException(
                        "Record has changed since last read", new SQLException(), "update grupos")));

        mockMvc.perform(put("/api/admin/grupos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"1A\", \"etapa\": \"ESO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "Otra persona ha cambiado estos datos a la vez. Vuelve a intentarlo"));
    }

    @Test
    void otroErrorDeJpaSigueSiendo500() throws Exception {
        when(grupoService.listar())
                .thenThrow(new JpaSystemException(new IllegalStateException("detalle interno")));

        mockMvc.perform(get("/api/admin/grupos"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"));
    }

    @Test
    void unFalloInesperadoDa500SinDetallesInternos() throws Exception {
        when(grupoService.listar()).thenThrow(new IllegalStateException("detalle interno"));

        mockMvc.perform(get("/api/admin/grupos"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("detalle"))));
    }
}
