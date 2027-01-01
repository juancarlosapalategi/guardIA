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
    suspend fun iniciarSesion(email: String, password: String): Sesion {
        val credentials = "$email:$password"
        val encodedCredentials = Base64.encodeToString(
            credentials.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP,
        )
        val authorization = "Basic $encodedCredentials"

        val response = try {
            authApi.usuarioActual(authorization)
        } catch (error: IOException) {
            throw ApiException(
                "No se pudo conectar con el servidor",
                error,
            )
        } catch (error: SerializationException) {
            throw ApiException("El servidor devolvió una respuesta que no se pudo leer.", error)
        }

        if (response.isSuccessful) {
            val usuario = response.body()
                ?: throw ApiException("El servidor devolvió una respuesta vacía.")
            return Sesion(usuario, authorization)
        }

        val message = when (response.code()) {
            401 -> "Correo o contraseña incorrectos."
            403 -> "La cuenta no tiene acceso a esta aplicación."
            else -> "El servidor respondió con un error (HTTP ${response.code()})."
        }
        throw ApiException(message, statusCode = response.code())
    }
}

data class Sesion(
    val usuario: UsuarioDTO,
    internal val authorization: String,
)

class ApiException(
    message: String,
    cause: Throwable? = null,
    val statusCode: Int? = null,
) : Exception(message, cause)
