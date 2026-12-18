package com.example.syncpass

data class UsuarioDto(
    val id: Long? = null,
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String
)

data class LoginDto(val correo: String, val clave: String)

data class EventoDto(
    val id: String,
    val nombre: String,
    val fecha: String,
    val cupos: Int,
    val lugar: String,
    val latitud: Double,
    val longitud: Double,
    val radio: Int,
    val creadoPor: String,
    val updatedAt: Long
)

data class AsignacionDto(
    val id: String,
    val eventoId: String,
    val correoVoluntario: String,
    val activa: Int,
    val updatedAt: Long
)

data class AsistenciaDto(
    val id: String,
    val eventoId: String,
    val correoAsistente: String,
    val nombreAsistente: String,
    val marcaTiempo: Long,
    val latitud: Double,
    val longitud: Double,
    val valida: Int,
    val registradoPor: String
)

data class EncuestaDto(
    val id: String,
    val eventoId: String,
    val correo: String,
    val satisfaccion: Int,
    val utilidad: Int,
    val comentario: String,
    val marcaTiempo: Long
)

data class SyncRequest(
    val usuarios: List<UsuarioDto>,
    val eventos: List<EventoDto>,
    val asignaciones: List<AsignacionDto>,
    val asistencias: List<AsistenciaDto>,
    val encuestas: List<EncuestaDto>
)

data class SyncResponse(val recibidos: Int, val serverTime: Long)

data class DescargaResponse(
    val eventos: List<EventoDto>,
    val asignaciones: List<AsignacionDto>,
    val asistencias: List<AsistenciaDto>,
    val encuestas: List<EncuestaDto>,
    val usuarios: List<UsuarioDto>,
    val serverTime: Long
)
