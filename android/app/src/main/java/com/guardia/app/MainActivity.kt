package com.guardia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.guardia.app.data.AuthRepository
import com.guardia.app.data.remote.AuthApi
import com.guardia.app.ui.login.LoginScreen
import com.guardia.app.ui.login.LoginViewModel
import com.guardia.app.ui.login.LoginViewModelFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory

private val apiJson = Json { ignoreUnknownKeys = true }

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
    val viewModelFactory = remember {
        val contentType = "application/json".toMediaType()
        val api = Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .addConverterFactory(
                apiJson.asConverterFactory(contentType)
            )
            .build()
            .create(AuthApi::class.java)

        LoginViewModelFactory(AuthRepository(api))
    }
    val loginViewModel: LoginViewModel = viewModel(factory = viewModelFactory)
    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()

    LoginScreen(
        state = uiState,
        onLogin = loginViewModel::iniciarSesion,
        onLogout = loginViewModel::cerrarSesion,
        onErrorDismissed = loginViewModel::limpiarError,
    )
}
