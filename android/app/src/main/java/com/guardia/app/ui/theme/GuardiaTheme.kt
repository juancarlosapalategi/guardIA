package com.guardia.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GuardiaColors {
    val Fondo = Color(0xFFF1F0F4)
    val Primario = Color(0xFF6B3F8F)
    val Superficie = Color.White
    val Texto = Color(0xFF1D1B24)
    val Secundario = Color(0xFF6B6878)
}

@Composable
fun GuardiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = GuardiaColors.Primario,
            background = GuardiaColors.Fondo,
            surface = GuardiaColors.Superficie,
        ),
        content = content,
    )
}
