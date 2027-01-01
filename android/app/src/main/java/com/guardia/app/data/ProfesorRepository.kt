package com.guardia.app.data

import com.guardia.app.data.remote.ProfesorApi
import com.guardia.app.data.remote.dto.AusenciaDTO
import com.guardia.app.data.remote.dto.GuardiaDTO
import com.guardia.app.data.remote.dto.HorarioDTO
import com.guardia.app.data.remote.dto.NuevaAusenciaRequest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException

class ProfesorRepository(
    private val profesorApi: ProfesorApi,
    private val authorization: String,
) {
    suspend fun horario(): List<HorarioDTO> =
        solicitar { profesorApi.horario(authorization) }

    suspend fun guardias(): List<GuardiaDTO> =
        solicitar { profesorApi.guardias(authorization) }

    suspend fun ausencias(): List<AusenciaDTO> =
        solicitar { profesorApi.ausencias(authorization) }

    suspend fun registrarAusencia(
        solicitud: NuevaAusenciaRequest,
    ): AusenciaDTO = solicitar {
        profesorApi.registrarAusencia(authorization, solicitud)
    }

    private suspend fun <T : Any> solicitar(
        peticion: suspend () -> Response<T>,
    ): T {
        val respuesta = try {
            peticion()
        } catch (error: IOException) {
            throw ApiException("No se pudo conectar con el servidor.", error)
        } catch (error: SerializationException) {
            throw ApiException("El servidor devolvió una respuesta que no se pudo leer.", error)
        }

        if (respuesta.isSuccessful) {
            return respuesta.body()
                ?: throw ApiException("El servidor devolvió una respuesta vacía.")
        }

        throw ApiException(
            mensajeError(respuesta.errorBody(), respuesta.code()),
            statusCode = respuesta.code(),
        )
    }

    private fun mensajeError(cuerpo: ResponseBody?, statusCode: Int): String {
        val mensaje = try {
            cuerpo?.string()?.let { JSONObject(it).optString("mensaje") }
        } catch (_: JSONException) {
            null
        } catch (error: IOException) {
            throw ApiException("No se pudo leer el error enviado por el servidor.", error)
        }

        if (!mensaje.isNullOrBlank()) return mensaje

        return when (statusCode) {
            401 -> "La sesión ha caducado. Inicia sesión de nuevo."
            403 -> "No tienes permiso para realizar esta acción."
            else -> "El servidor respondió con un error (HTTP $statusCode)."
        }
    }
}
