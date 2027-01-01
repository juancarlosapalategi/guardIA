package com.guardia.app.data.remote

import com.guardia.app.data.remote.dto.AusenciaDTO
import com.guardia.app.data.remote.dto.GuardiaDTO
import com.guardia.app.data.remote.dto.HorarioDTO
import com.guardia.app.data.remote.dto.NuevaAusenciaRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface ProfesorApi {
    @GET("profesor/horario")
    suspend fun horario(
        @Header("Authorization") authorization: String,
    ): Response<List<HorarioDTO>>

    @GET("profesor/guardias")
    suspend fun guardias(
        @Header("Authorization") authorization: String,
    ): Response<List<GuardiaDTO>>

    @GET("profesor/ausencias")
    suspend fun ausencias(
        @Header("Authorization") authorization: String,
    ): Response<List<AusenciaDTO>>

    @POST("profesor/ausencias")
    suspend fun registrarAusencia(
        @Header("Authorization") authorization: String,
        @Body solicitud: NuevaAusenciaRequest,
    ): Response<AusenciaDTO>
}
