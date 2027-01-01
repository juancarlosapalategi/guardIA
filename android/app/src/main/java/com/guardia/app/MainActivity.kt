package com.guardia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.guardia.app.data.Sesion
import com.guardia.app.ui.login.LoginScreen
import com.guardia.app.ui.login.LoginViewModel
import com.guardia.app.ui.login.LoginViewModelFactory
import com.guardia.app.ui.profesor.ProfesorApp
import com.guardia.app.ui.profesor.ProfesorViewModel
import com.guardia.app.ui.profesor.ProfesorViewModelFactory
import com.guardia.app.ui.theme.GuardiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GuardiaApp()
        }
    }
}

@Composable
private fun GuardiaApp() {
    val appContainer = remember { AppContainer() }
    val loginViewModel: LoginViewModel = viewModel(
        factory = remember(appContainer) {
            LoginViewModelFactory(appContainer.authRepository)
        },
    )
    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()
    val sesion = uiState.sesion

    if (sesion?.usuario?.rol == "PROFESOR") {
        ProfesorArea(
            sesion = sesion,
            appContainer = appContainer,
            onLogout = loginViewModel::cerrarSesion,
        )
    } else {
        LoginScreen(
            state = uiState,
            onLogin = loginViewModel::iniciarSesion,
            onLogout = loginViewModel::cerrarSesion,
            onErrorDismissed = loginViewModel::limpiarError,
        )
    }
}

@Composable
private fun ProfesorArea(
    sesion: Sesion,
    appContainer: AppContainer,
    onLogout: () -> Unit,
) {
    val repository = remember(sesion.authorization) {
        appContainer.profesorRepository(sesion)
    }
    val profesorViewModel: ProfesorViewModel = viewModel(
        key = "profesor-${sesion.usuario.id}",
        factory = remember(repository) {
            ProfesorViewModelFactory(repository)
        },
    )

    GuardiaTheme {
        ProfesorApp(
            usuario = sesion.usuario,
            viewModel = profesorViewModel,
            onLogout = onLogout,
        )
    }
}
