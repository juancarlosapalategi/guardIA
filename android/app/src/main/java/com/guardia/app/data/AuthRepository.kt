package com.guardia.app.data

import android.util.Base64
import com.guardia.app.data.remote.AuthApi
import com.guardia.app.data.remote.dto.UsuarioDTO
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.charset.StandardCharsets

class AuthRepository(
    private val authApi: AuthApi,
) {
    suspend fun iniciarSesion(email: String, password: String): UsuarioDTO {
        val credentials = "$email:$password"
        val encodedCredentials = Base64.encodeToString(
            credentials.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP,
        )

        val response = try {
            authApi.usuarioActual("Basic $encodedCredentials")
        } catch (error: IOException) {
            throw AuthException(
                "No se pudo conectar con el servidor",
                error,
            )
        } catch (error: SerializationException) {
            throw AuthException("El servidor devolvió una respuesta que no se pudo leer.", error)
        }

        if (response.isSuccessful) {
            return response.body()
                ?: throw AuthException("El servidor devolvió una respuesta vacía.")
        }

        val message = when (response.code()) {
            401 -> "Correo o contraseña incorrectos."
            403 -> "La cuenta no tiene acceso a esta aplicación."
            else -> "El servidor respondió con un error (HTTP ${response.code()})."
        }
        throw AuthException(message)
    }
}

class AuthException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
