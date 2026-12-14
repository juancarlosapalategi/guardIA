package com.guardia.app.data.remote

import com.guardia.app.data.remote.dto.UsuarioDTO
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

interface AuthApi {
    @GET("auth/yo")
    suspend fun usuarioActual(
        @Header("Authorization") authorization: String,
    ): Response<UsuarioDTO>
}
