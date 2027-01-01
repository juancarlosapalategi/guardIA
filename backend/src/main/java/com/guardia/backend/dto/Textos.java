package com.guardia.backend.dto;

// Limpia los textos de los formularios en el constructor de cada DTO, antes de
// que se validen: así @NotBlank y @Size ven el texto tal como se guardará.
final class Textos {

    private Textos() {
    }

    // Cambia los espacios duros (que strip() y @NotBlank no ven como espacios)
    // por espacios normales y quita los de los extremos.
    static String limpiar(String texto) {

        if (texto == null) {
            return null;
        }

        return texto
                .replace('\u00A0', ' ')   // espacio duro
                .replace('\u2007', ' ')   // espacio de cifra
                .replace('\u202F', ' ')   // espacio duro estrecho
                .strip();
    }

    // Igual que limpiar, para campos que se pueden dejar en blanco: si no
    // queda nada, null (no se guarda un texto vacío).
    static String limpiarOpcional(String texto) {

        String limpio = limpiar(texto);

        return limpio == null || limpio.isEmpty() ? null : limpio;
    }
}
