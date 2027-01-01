package com.guardia.backend.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Las observaciones se limpian en el constructor, antes de validarlas (B5.8)
class NuevaAusenciaDTOTest {

    private static final LocalDate FECHA = LocalDate.of(2027, 1, 4);
    private static final LocalTime INICIO = LocalTime.of(9, 0);
    private static final LocalTime FIN = LocalTime.of(10, 0);

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void crearValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidator() {
        factory.close();
    }

    @Test
    void unaObservacionSoloDeEspaciosSeGuardaComoNull() {
        assertNull(new NuevaAusenciaDTO(FECHA, INICIO, FIN, "   ").observaciones());
        assertNull(new NuevaAusenciaDTO(FECHA, INICIO, FIN, "\u00A0 \u202F").observaciones());
        assertNull(new NuevaAusenciaDTO(FECHA, INICIO, FIN, "").observaciones());
        assertNull(new NuevaAusenciaDTO(FECHA, INICIO, FIN, null).observaciones());

        assertNull(new NuevaAusenciaAdminDTO(1L, FECHA, INICIO, FIN, "   ").observaciones());
    }

    @Test
    void losEspaciosDeLosExtremosNoCuentanParaElLimite() {
        String letras = "a".repeat(498);
        String conEspacios = "    " + letras + "    ";

        NuevaAusenciaDTO profesor = new NuevaAusenciaDTO(FECHA, INICIO, FIN, conEspacios);
        NuevaAusenciaAdminDTO admin = new NuevaAusenciaAdminDTO(1L, FECHA, INICIO, FIN, conEspacios);

        assertEquals(letras, profesor.observaciones());
        assertEquals(letras, admin.observaciones());
        assertTrue(validator.validate(profesor).isEmpty());
        assertTrue(validator.validate(admin).isEmpty());
    }

    @Test
    void unaObservacionDeMasDe500SigueSiendoError() {
        NuevaAusenciaDTO dto = new NuevaAusenciaDTO(FECHA, INICIO, FIN, "a".repeat(501));

        assertEquals("Las observaciones no pueden superar los 500 caracteres",
                validator.validate(dto).iterator().next().getMessage());
    }
}
