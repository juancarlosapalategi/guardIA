package com.guardia.app

import com.guardia.app.data.AuthRepository
import com.guardia.app.data.ProfesorRepository
import com.guardia.app.data.Sesion
import com.guardia.app.data.remote.AuthApi
import com.guardia.app.data.remote.ProfesorApi
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit

private val apiJson = Json { ignoreUnknownKeys = true }

class AppContainer {
    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .addConverterFactory(
            apiJson.asConverterFactory("application/json".toMediaType()),
        )
        .build()

    val authRepository = AuthRepository(retrofit.create(AuthApi::class.java))

    fun profesorRepository(sesion: Sesion) = ProfesorRepository(
        retrofit.create(ProfesorApi::class.java),
        sesion.authorization,
    )
}
