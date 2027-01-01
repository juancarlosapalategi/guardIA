package com.guardia.app.ui.profesor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardia.app.data.ApiException
import com.guardia.app.data.ProfesorRepository
import com.guardia.app.data.remote.dto.AusenciaDTO
import com.guardia.app.data.remote.dto.GuardiaDTO
import com.guardia.app.data.remote.dto.HorarioDTO
import com.guardia.app.data.remote.dto.NuevaAusenciaRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DatosState<out T> {
    data object Cargando : DatosState<Nothing>
    data class Cargados<T>(val datos: T) : DatosState<T>
    data class Error(val mensaje: String) : DatosState<Nothing>
}

data class ProfesorUiState(
    val horario: DatosState<List<HorarioDTO>> = DatosState.Cargando,
    val guardias: DatosState<List<GuardiaDTO>> = DatosState.Cargando,
    val ausencias: DatosState<List<AusenciaDTO>> = DatosState.Cargando,
    val guardandoAusencia: Boolean = false,
    val mensajeAccion: String? = null,
    val errorAccion: String? = null,
)

class ProfesorViewModel(
    private val repository: ProfesorRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfesorUiState())
    val uiState = _uiState.asStateFlow()

    fun cargarTodo() {
        cargarHorario()
        cargarGuardias()
        cargarAusencias()
    }

    fun cargarHorario() {
        viewModelScope.launch {
            _uiState.update { it.copy(horario = DatosState.Cargando) }
            val resultado = cargarDatos(repository::horario)
            _uiState.update { it.copy(horario = resultado) }
        }
    }

    fun cargarGuardias() {
        viewModelScope.launch {
            _uiState.update { it.copy(guardias = DatosState.Cargando) }
            val resultado = cargarDatos(repository::guardias)
            _uiState.update { it.copy(guardias = resultado) }
        }
    }

    fun cargarAusencias() {
        viewModelScope.launch {
            _uiState.update { it.copy(ausencias = DatosState.Cargando) }
            val resultado = cargarDatos(repository::ausencias)
            _uiState.update { it.copy(ausencias = resultado) }
        }
    }

    fun registrarAusencia(solicitud: NuevaAusenciaRequest) {
        if (_uiState.value.guardandoAusencia) return

        _uiState.update {
            it.copy(guardandoAusencia = true, errorAccion = null)
        }
        viewModelScope.launch {
            try {
                repository.registrarAusencia(solicitud)
                _uiState.update {
                    it.copy(
                        guardandoAusencia = false,
                        mensajeAccion = "Ausencia enviada para revisión.",
                    )
                }
                cargarAusencias()
            } catch (error: ApiException) {
                _uiState.update {
                    it.copy(
                        guardandoAusencia = false,
                        errorAccion = error.message ?: "No se pudo registrar la ausencia.",
                    )
                }
            }
        }
    }

    fun limpiarMensajeAccion() {
        _uiState.update { it.copy(mensajeAccion = null) }
    }

    fun limpiarErrorAccion() {
        _uiState.update { it.copy(errorAccion = null) }
    }

    private suspend fun <T> cargarDatos(
        solicitud: suspend () -> T,
    ): DatosState<T> = try {
        DatosState.Cargados(solicitud())
    } catch (error: ApiException) {
        DatosState.Error(error.message ?: "No se pudieron cargar los datos.")
    }
}

class ProfesorViewModelFactory(
    private val repository: ProfesorRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(ProfesorViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel no soportado: ${modelClass.name}")
        }

        @Suppress("UNCHECKED_CAST")
        return ProfesorViewModel(repository) as T
    }
}
