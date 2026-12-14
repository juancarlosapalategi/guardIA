package com.guardia.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class UsuarioDTO(
    val id: Long,
    val nombre: String,
    val apellidos: String,
    val email: String,
    val rol: String,
    val profesorId: Long? = null,
)
