package com.guardia.app.ui.login

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guardia.app.data.remote.dto.UsuarioDTO

private val Fondo = Color(0xFFF1F0F4)
private val Morado = Color(0xFF6B3F8F)
private val Superficie = Color.White

@Composable
fun LoginScreen(
    state: LoginUiState,
    onLogin: (String, String) -> Unit,
    onLogout: () -> Unit,
    onErrorDismissed: () -> Unit,
) {
    GuardiaTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Fondo,
        ) {
            val usuario = state.usuario
            if (usuario == null) {
                LoginForm(
                    state = state,
                    onLogin = onLogin,
                    onErrorDismissed = onErrorDismissed,
                )
            } else {
                SesionIniciada(usuario = usuario, onLogout = onLogout)
            }
        }
    }
}

@Composable
private fun LoginForm(
    state: LoginUiState,
    onLogin: (String, String) -> Unit,
    onErrorDismissed: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ShieldLogo()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "guardIA",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1D1B24),
            )
            Text(
                text = "Guardias del profesorado",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF6B6878),
            )

            Spacer(modifier = Modifier.height(38.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onErrorDismissed()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Usuario") },
                placeholder = { Text("nombre@centro.eus") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                enabled = !state.cargando,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
                colors = coloresCampo(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    onErrorDismissed()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Contraseña") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                enabled = !state.cargando,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onLogin(email, password)
                    },
                ),
                colors = coloresCampo(),
            )

            if (state.error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.error,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onLogin(email, password)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !state.cargando,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Morado),
            ) {
                if (state.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Entrar", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "¿Has olvidado la contraseña? Contacta con jefatura.",
                color = Color(0xFF6B6878),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SesionIniciada(
    usuario: UsuarioDTO,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ShieldLogo()
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "¡Hola, ${usuario.nombre}!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1D1B24),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Sesión iniciada como ${
                if (usuario.rol == "ADMIN") "jefatura" else "profesor"
            }.",
            color = Color(0xFF6B6878),
        )
        Spacer(modifier = Modifier.height(24.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Superficie),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "${usuario.nombre} ${usuario.apellidos}",
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = usuario.email, color = Color(0xFF6B6878))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Morado),
        ) {
            Text("Cerrar sesión")
        }
    }
}

@Composable
private fun ShieldLogo() {
    Canvas(modifier = Modifier.size(84.dp)) {
        val shield = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.04f)
            lineTo(size.width * 0.91f, size.height * 0.2f)
            lineTo(size.width * 0.91f, size.height * 0.52f)
            cubicTo(
                size.width * 0.91f,
                size.height * 0.72f,
                size.width * 0.7f,
                size.height * 0.9f,
                size.width * 0.5f,
                size.height * 0.98f,
            )
            cubicTo(
                size.width * 0.3f,
                size.height * 0.9f,
                size.width * 0.09f,
                size.height * 0.72f,
                size.width * 0.09f,
                size.height * 0.52f,
            )
            lineTo(size.width * 0.09f, size.height * 0.2f)
            close()
        }
        drawPath(shield, Color(0xFFE0DEE5))
        drawLine(
            color = Color(0xFFB7B4BF),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.06f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.96f),
            strokeWidth = 2.dp.toPx(),
        )
        drawPath(shield, Color(0xFFB7B4BF), style = Stroke(width = 1.dp.toPx()))
    }
}

@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Morado,
    focusedLabelColor = Morado,
    cursorColor = Morado,
)

@Composable
private fun GuardiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Morado,
            background = Fondo,
            surface = Superficie,
        ),
        content = content,
    )
}
