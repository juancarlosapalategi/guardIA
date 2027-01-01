package com.guardia.app.ui.profesor

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.guardia.app.data.remote.dto.AusenciaDTO
import com.guardia.app.data.remote.dto.GuardiaDTO
import com.guardia.app.data.remote.dto.HorarioDTO
import com.guardia.app.data.remote.dto.NuevaAusenciaRequest
import com.guardia.app.data.remote.dto.UsuarioDTO
import com.guardia.app.ui.theme.GuardiaColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private enum class PestañaProfesor(val titulo: String, val icono: String) {
    INICIO("Inicio", "⌂"),
    GUARDIAS("Guardias", "✓"),
    HORARIO("Horario", "◷"),
    AUSENCIAS("Ausencias", "✦"),
}

@Composable
fun ProfesorApp(
    usuario: UsuarioDTO,
    viewModel: ProfesorViewModel,
    onLogout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pestaña by rememberSaveable { mutableStateOf(PestañaProfesor.INICIO) }
    val snackbarHostState = remember { SnackbarHostState() }
    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.cargarTodo()
    }
    LaunchedEffect(state.mensajeAccion) {
        val mensaje = state.mensajeAccion ?: return@LaunchedEffect
        mostrarFormulario = false
        snackbarHostState.showSnackbar(mensaje)
        viewModel.limpiarMensajeAccion()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                PestañaProfesor.entries.forEach { destino ->
                    NavigationBarItem(
                        selected = pestaña == destino,
                        onClick = {
                            pestaña = destino
                            if (destino == PestañaProfesor.HORARIO) viewModel.cargarHorario()
                            if (destino == PestañaProfesor.GUARDIAS) viewModel.cargarGuardias()
                            if (destino == PestañaProfesor.AUSENCIAS) viewModel.cargarAusencias()
                        },
                        icon = { Text(destino.icono, fontSize = 18.sp) },
                        label = { Text(destino.titulo) },
                    )
                }
            }
        },
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "guardIA",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = GuardiaColors.Primario,
                    )
                    Text(
                        text = "${usuario.nombre} ${usuario.apellidos}",
                        color = GuardiaColors.Secundario,
                        fontSize = 13.sp,
                    )
                }
                TextButton(onClick = onLogout) {
                    Text("Salir")
                }
            }
            HorizontalDivider(color = Color(0xFFE4E1EA))

            when (pestaña) {
                PestañaProfesor.INICIO -> InicioProfesor(
                    usuario = usuario,
                    state = state,
                    onRetry = viewModel::cargarTodo,
                    onOpenGuardias = { pestaña = PestañaProfesor.GUARDIAS },
                    onOpenAusencias = { pestaña = PestañaProfesor.AUSENCIAS },
                )
                PestañaProfesor.GUARDIAS -> GuardiasProfesor(
                    state = state.guardias,
                    onRetry = viewModel::cargarGuardias,
                )
                PestañaProfesor.HORARIO -> HorarioProfesor(
                    state = state.horario,
                    onRetry = viewModel::cargarHorario,
                )
                PestañaProfesor.AUSENCIAS -> AusenciasProfesor(
                    state = state.ausencias,
                    mostrandoFormulario = mostrarFormulario,
                    guardando = state.guardandoAusencia,
                    errorAccion = state.errorAccion,
                    onAbrirFormulario = {
                        mostrarFormulario = true
                        viewModel.limpiarErrorAccion()
                    },
                    onCancelarFormulario = {
                        mostrarFormulario = false
                        viewModel.limpiarErrorAccion()
                    },
                    onRegistrar = viewModel::registrarAusencia,
                    onRetry = viewModel::cargarAusencias,
                    onErrorDismissed = viewModel::limpiarErrorAccion,
                )
            }
        }
    }
}

@Composable
private fun InicioProfesor(
    usuario: UsuarioDTO,
    state: ProfesorUiState,
    onRetry: () -> Unit,
    onOpenGuardias: () -> Unit,
    onOpenAusencias: () -> Unit,
) {
    val guardias = state.guardias.lista()
    val horario = state.horario.lista()
    val ausencias = state.ausencias.lista()
    val hoy = LocalDate.now()
    val guardiasProximas = guardias
        .filter { it.cobertura.fecha.aFecha()?.let { fecha -> !fecha.isBefore(hoy) } == true }
        .sortedBy { it.cobertura.fecha }

    ContenidoDesplazable {
        Text(
            text = "Hola, ${usuario.nombre}",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = GuardiaColors.Texto,
        )
        Text(
            text = hoy.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.forLanguageTag("es-ES"))),
            color = GuardiaColors.Secundario,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaResumen(
                modifier = Modifier.weight(1f),
                titulo = "Próximas guardias",
                valor = guardiasProximas.size.toString(),
                onClick = onOpenGuardias,
            )
            TarjetaResumen(
                modifier = Modifier.weight(1f),
                titulo = "Ausencias",
                valor = ausencias.size.toString(),
                onClick = onOpenAusencias,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        TituloSeccion("Guardias próximas", onAction = "Ver todas", onClick = onOpenGuardias)
        when (val guardiaState = state.guardias) {
            DatosState.Cargando -> Cargando()
            is DatosState.Error -> MensajeError(guardiaState.mensaje, onRetry)
            is DatosState.Cargados -> {
                if (guardiasProximas.isEmpty()) {
                    TextoVacio("No tienes guardias próximas asignadas.")
                } else {
                    guardiasProximas.take(2).forEach { GuardiaCard(it) }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        TituloSeccion("Hoy en tu horario")
        when (val horarioState = state.horario) {
            DatosState.Cargando -> Cargando()
            is DatosState.Error -> MensajeError(horarioState.mensaje, onRetry)
            is DatosState.Cargados -> {
                val clasesHoy = horario.filter { it.diaSemana == hoy.dayOfWeek.value }
                    .sortedBy { it.horaInicio }
                if (clasesHoy.isEmpty()) {
                    TextoVacio("No hay clases registradas para hoy.")
                } else {
                    clasesHoy.forEach { HorarioCard(it) }
                }
            }
        }
    }
}

@Composable
private fun GuardiasProfesor(
    state: DatosState<List<GuardiaDTO>>,
    onRetry: () -> Unit,
) {
    var mostrarHistorial by rememberSaveable { mutableStateOf(false) }
    ContenidoDesplazable {
        Text("Mis guardias", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !mostrarHistorial,
                onClick = { mostrarHistorial = false },
                label = { Text("Próximas") },
            )
            FilterChip(
                selected = mostrarHistorial,
                onClick = { mostrarHistorial = true },
                label = { Text("Historial") },
            )
        }
        EstadoLista(
            state = state,
            textoVacio = if (mostrarHistorial) {
                "Todavía no tienes guardias anteriores."
            } else {
                "No tienes guardias próximas asignadas."
            },
            onRetry = onRetry,
        ) { guardias ->
            val hoy = LocalDate.now()
            val filtradas = guardias.filter { guardia ->
                val fecha = guardia.cobertura.fecha.aFecha() ?: return@filter false
                if (mostrarHistorial) fecha.isBefore(hoy) else !fecha.isBefore(hoy)
            }.sortedWith(
                compareBy<GuardiaDTO> { it.cobertura.fecha }
                    .thenBy { it.cobertura.horaInicio },
            )
            if (filtradas.isEmpty()) {
                TextoVacio(if (mostrarHistorial) {
                    "Todavía no tienes guardias anteriores."
                } else {
                    "No tienes guardias próximas asignadas."
                })
            } else {
                filtradas.forEach { GuardiaCard(it) }
            }
        }
    }
}

@Composable
private fun HorarioProfesor(
    state: DatosState<List<HorarioDTO>>,
    onRetry: () -> Unit,
) {
    var diaSeleccionado by rememberSaveable {
        mutableIntStateOf(LocalDate.now().dayOfWeek.value.coerceIn(1, 5))
    }
    val dias = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")
    ContenidoDesplazable {
        Text("Mi horario", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Horario semanal", color = GuardiaColors.Secundario)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dias.forEachIndexed { index, dia ->
                FilterChip(
                    selected = diaSeleccionado == index + 1,
                    onClick = { diaSeleccionado = index + 1 },
                    label = { Text(dia.take(1)) },
                )
            }
        }
        EstadoLista(
            state = state,
            textoVacio = "No hay clases en tu horario.",
            onRetry = onRetry,
        ) { horarios ->
            val delDia = horarios
                .filter { it.diaSemana == diaSeleccionado }
                .sortedBy { it.horaInicio }
            if (delDia.isEmpty()) {
                TextoVacio("No hay clases para ${dias[diaSeleccionado - 1].lowercase()}.")
            } else {
                delDia.forEach { HorarioCard(it) }
            }
        }
    }
}

@Composable
private fun AusenciasProfesor(
    state: DatosState<List<AusenciaDTO>>,
    mostrandoFormulario: Boolean,
    guardando: Boolean,
    errorAccion: String?,
    onAbrirFormulario: () -> Unit,
    onCancelarFormulario: () -> Unit,
    onRegistrar: (NuevaAusenciaRequest) -> Unit,
    onRetry: () -> Unit,
    onErrorDismissed: () -> Unit,
) {
    if (mostrandoFormulario) {
        NuevaAusenciaForm(
            guardando = guardando,
            error = errorAccion,
            onCancelar = onCancelarFormulario,
            onRegistrar = onRegistrar,
            onErrorDismissed = onErrorDismissed,
        )
    } else {
        ContenidoDesplazable {
            Text("Mis ausencias", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = onAbrirFormulario,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GuardiaColors.Primario,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Comunicar ausencia")
            }
            EstadoLista(
                state = state,
                textoVacio = "Aún no has comunicado ninguna ausencia.",
                onRetry = onRetry,
            ) { ausencias ->
                ausencias.sortedByDescending { it.fecha }.forEach { AusenciaCard(it) }
            }
        }
    }
}

@Composable
private fun NuevaAusenciaForm(
    guardando: Boolean,
    error: String?,
    onCancelar: () -> Unit,
    onRegistrar: (NuevaAusenciaRequest) -> Unit,
    onErrorDismissed: () -> Unit,
) {
    val context = LocalContext.current
    val hoy = LocalDate.now()
    var fecha by rememberSaveable { mutableStateOf(hoy.toString()) }
    var horaInicio by rememberSaveable { mutableStateOf("09:00") }
    var horaFin by rememberSaveable { mutableStateOf("10:00") }
    var observaciones by rememberSaveable { mutableStateOf("") }
    var errorLocal by rememberSaveable { mutableStateOf<String?>(null) }

    ContenidoDesplazable {
        Text("Comunicar ausencia", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Jefatura revisará la solicitud.", color = GuardiaColors.Secundario)

        OutlinedButton(
            onClick = {
                val inicial = fecha.aFecha() ?: hoy
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        fecha = LocalDate.of(year, month + 1, day).toString()
                        errorLocal = null
                        onErrorDismissed()
                    },
                    inicial.year,
                    inicial.monthValue - 1,
                    inicial.dayOfMonth,
                ).show()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Día: ${fecha.aFechaTexto()}")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectorHora(
                modifier = Modifier.weight(1f),
                etiqueta = "Desde",
                hora = horaInicio,
                onSeleccionada = {
                    horaInicio = it
                    errorLocal = null
                    onErrorDismissed()
                },
            )
            SelectorHora(
                modifier = Modifier.weight(1f),
                etiqueta = "Hasta",
                hora = horaFin,
                onSeleccionada = {
                    horaFin = it
                    errorLocal = null
                    onErrorDismissed()
                },
            )
        }

        OutlinedTextField(
            value = observaciones,
            onValueChange = {
                if (it.length <= 500) observaciones = it
                errorLocal = null
                onErrorDismissed()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Motivo o nota (opcional)") },
            supportingText = { Text("${observaciones.length}/500") },
            minLines = 3,
            maxLines = 5,
            enabled = !guardando,
        )

        val errorVisible = errorLocal ?: error
        if (errorVisible != null) {
            Text(errorVisible, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                val inicio = horaInicio.aHora()
                val fin = horaFin.aHora()
                if (fecha.aFecha() == null) {
                    errorLocal = "Selecciona un día válido."
                } else if (inicio == null || fin == null || !inicio.isBefore(fin)) {
                    errorLocal = "La hora de fin debe ser posterior a la de inicio."
                } else {
                    errorLocal = null
                    onRegistrar(
                        NuevaAusenciaRequest(
                            fecha = fecha,
                            horaInicio = inicio.toStringConSegundos(),
                            horaFin = fin.toStringConSegundos(),
                            observaciones = observaciones.trim().ifBlank { null },
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardando,
            colors = ButtonDefaults.buttonColors(
                containerColor = GuardiaColors.Primario,
            ),
            shape = RoundedCornerShape(12.dp),
        ) {
            if (guardando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text("Enviar a jefatura")
            }
        }
        TextButton(
            onClick = onCancelar,
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardando,
        ) {
            Text("Cancelar")
        }
    }
}

@Composable
private fun SelectorHora(
    modifier: Modifier,
    etiqueta: String,
    hora: String,
    onSeleccionada: (String) -> Unit,
) {
    val context = LocalContext.current
    val valor = hora.aHora() ?: LocalTime.of(9, 0)
    OutlinedButton(
        onClick = {
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    onSeleccionada(String.format(Locale.ROOT, "%02d:%02d", hour, minute))
                },
                valor.hour,
                valor.minute,
                true,
            ).show()
        },
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(etiqueta, fontSize = 12.sp)
            Text(hora, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GuardiaCard(guardia: GuardiaDTO) {
    val cobertura = guardia.cobertura
    TarjetaDatos {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CajaIcono(texto = cobertura.horaInicio.take(5), color = GuardiaColors.Primario)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${cobertura.grupo.nombre} · ${cobertura.materia}",
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${cobertura.fecha.aFechaTexto()} · ${cobertura.horaInicio.take(5)}–${cobertura.horaFin.take(5)}",
                    color = GuardiaColors.Secundario,
                )
                Text(
                    text = "Cubre a ${cobertura.profesorAusente.nombre} ${cobertura.profesorAusente.apellidos}",
                    color = GuardiaColors.Secundario,
                    fontSize = 12.sp,
                )
            }
            Insignia(texto = guardia.estado)
        }
    }
}

@Composable
private fun HorarioCard(horario: HorarioDTO) {
    TarjetaDatos {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CajaIcono(
                texto = horario.horaInicio.take(5),
                color = GuardiaColors.Primario,
            )
            Column {
                Text(horario.materia, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${horario.grupo.nombre} · ${horario.horaInicio.take(5)}–${horario.horaFin.take(5)}",
                    color = GuardiaColors.Secundario,
                )
            }
        }
    }
}

@Composable
private fun AusenciaCard(ausencia: AusenciaDTO) {
    TarjetaDatos {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CajaIcono(texto = "A", color = GuardiaColors.Primario)
            Column(modifier = Modifier.weight(1f)) {
                Text(ausencia.fecha.aFechaTexto(), fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${ausencia.horaInicio.take(5)}–${ausencia.horaFin.take(5)}",
                    color = GuardiaColors.Secundario,
                )
                if (!ausencia.observaciones.isNullOrBlank()) {
                    Text(ausencia.observaciones, color = GuardiaColors.Secundario)
                }
            }
            Insignia(texto = ausencia.estado)
        }
    }
}

@Composable
private fun TarjetaResumen(
    modifier: Modifier,
    titulo: String,
    valor: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GuardiaColors.Superficie),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = GuardiaColors.Primario)
            Text(titulo, color = GuardiaColors.Secundario, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TituloSeccion(
    titulo: String,
    onAction: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = titulo,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
        )
        if (onAction != null && onClick != null) {
            TextButton(onClick = onClick) {
                Text(onAction)
            }
        }
    }
}

@Composable
private fun TarjetaDatos(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = GuardiaColors.Superficie),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            content()
        }
    }
}

@Composable
private fun CajaIcono(texto: String, color: Color) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .padding(end = 10.dp)
            .size(38.dp)
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun Insignia(texto: String) {
    val color = when (texto.uppercase()) {
        "ACEPTADA", "ASIGNADA" -> Color(0xFF17703A)
        "RECHAZADA", "CANCELADA" -> Color(0xFFA02121)
        else -> Color(0xFF8A5A00)
    }
    Text(
        text = texto.lowercase().replaceFirstChar { it.titlecase(Locale.forLanguageTag("es-ES")) },
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun ContenidoDesplazable(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

@Composable
private fun Cargando() {
    CircularProgressIndicator(
        modifier = Modifier
            .padding(vertical = 18.dp)
            .size(28.dp),
        color = GuardiaColors.Primario,
        strokeWidth = 2.dp,
    )
}

@Composable
private fun TextoVacio(texto: String) {
    Text(
        text = texto,
        modifier = Modifier
            .fillMaxWidth()
            .background(GuardiaColors.Superficie, RoundedCornerShape(12.dp))
            .padding(16.dp),
        color = GuardiaColors.Secundario,
    )
}

@Composable
private fun MensajeError(mensaje: String, onRetry: () -> Unit) {
    TarjetaDatos {
        Text(mensaje, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onRetry) {
            Text("Reintentar")
        }
    }
}

@Composable
private fun <T> EstadoLista(
    state: DatosState<List<T>>,
    textoVacio: String,
    onRetry: () -> Unit,
    contenido: @Composable (List<T>) -> Unit,
) {
    when (state) {
        DatosState.Cargando -> Cargando()
        is DatosState.Error -> MensajeError(state.mensaje, onRetry)
        is DatosState.Cargados -> {
            if (state.datos.isEmpty()) TextoVacio(textoVacio) else contenido(state.datos)
        }
    }
}

private fun <T> DatosState<List<T>>.lista(): List<T> =
    (this as? DatosState.Cargados)?.datos.orEmpty()

private fun String.aFecha(): LocalDate? = try {
    LocalDate.parse(this)
} catch (_: DateTimeParseException) {
    null
}

private fun String.aFechaTexto(): String {
    val fecha = aFecha() ?: return this
    return fecha.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es-ES")))
}

private fun String.aHora(): LocalTime? = try {
    LocalTime.parse(this)
} catch (_: DateTimeParseException) {
    null
}

private fun LocalTime.toStringConSegundos(): String =
    String.format(Locale.ROOT, "%02d:%02d:%02d", hour, minute, second)
