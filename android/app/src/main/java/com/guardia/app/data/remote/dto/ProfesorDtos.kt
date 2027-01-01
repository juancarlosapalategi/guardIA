package com.guardia.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProfesorDTO(
    val id: Long,
    val nombre: String,
    val apellidos: String,
    val email: String,
    val activo: Boolean,
)

@Serializable
data class GrupoDTO(
    val id: Long,
    val nombre: String,
    val etapa: String,
    val activo: Boolean,
)

@Serializable
data class HorarioDTO(
    val id: Long,
    val profesor: ProfesorDTO,
    val grupo: GrupoDTO,
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val materia: String,
)

@Serializable
data class AusenciaDTO(
    val id: Long,
    val profesor: ProfesorDTO,
    val fecha: String,
    val horaInicio: String,
    val horaFin: String,
    val observaciones: String?,
    val estado: String,
)

@Serializable
data class CoberturaDTO(
    val id: Long,
    val ausenciaId: Long,
    val fecha: String,
    val grupo: GrupoDTO,
    val materia: String,
    val horaInicio: String,
    val horaFin: String,
    val estado: String,
    val profesorAusente: ProfesorDTO,
)

@Serializable
data class GuardiaDTO(
    val id: Long,
    val estado: String,
    val profesor: ProfesorDTO,
    val cobertura: CoberturaDTO,
)

@Serializable
data class NuevaAusenciaRequest(
    val fecha: String,
    val horaInicio: String,
    val horaFin: String,
    val observaciones: String?,
)
