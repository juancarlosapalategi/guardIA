package com.guardia.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardia.app.data.AuthException
import com.guardia.app.data.AuthRepository
import com.guardia.app.data.remote.dto.UsuarioDTO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val usuario: UsuarioDTO? = null,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun iniciarSesion(email: String, password: String) {
        if (_uiState.value.cargando) return

        if (email.isBlank() || password.isEmpty()) {
            _uiState.value = LoginUiState(error = "Introduce tu correo y contraseña.")
            return
        }

        _uiState.value = LoginUiState(cargando = true)
        viewModelScope.launch {
            try {
                val usuario = authRepository.iniciarSesion(email.trim(), password)
                _uiState.value = LoginUiState(usuario = usuario)
            } catch (error: AuthException) {
                _uiState.value = LoginUiState(error = error.message)
            }
        }
    }

    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun cerrarSesion() {
        _uiState.value = LoginUiState()
    }
}

class LoginViewModelFactory(
    private val authRepository: AuthRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel no soportado: ${modelClass.name}")
        }

        @Suppress("UNCHECKED_CAST")
        return LoginViewModel(authRepository) as T
    }
}
