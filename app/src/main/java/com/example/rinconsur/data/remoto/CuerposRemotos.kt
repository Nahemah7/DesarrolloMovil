package com.example.rinconsur.data.remoto

data class RespuestaRemota(val idPregunta: Int, val respuesta: String)

data class CuerpoPreguntas(val respuestas: List<RespuestaRemota>)

data class CuerpoRecuperacion(
    val rut: String,
    val respuestas: List<RespuestaRemota>,
    val claveNueva: String
)

data class CuerpoEditarUsuario(
    val nombres: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val correo: String,
    val telefono: String,
    val genero: String,
    val rol: String,
    val activo: Boolean
)

data class CuerpoEvento(
    val fechaInicio: String,
    val fechaFin: String,
    val idTipoEvento: Int,
    val idAcceso: Int?,
    val descripcion: String
)

data class CuerpoCarga(val bloques: List<BloqueCargaRemoto>)

data class BloqueCargaRemoto(
    val idBloque: Int,
    val ingresos: Int,
    val boletas: Int,
    val detalle: Map<Int, Int>
)

data class CatalogoRemoto(
    val id: Long = 0,
    val nombre: String = ""
)

data class RolRemoto(
    val id: Long = 0,
    val codigo: String = "",
    val nombre: String = "",
    val descripcion: String = ""
)

data class PendienteRemoto(
    val idAcceso: Long = 0,
    val idBloque: Long = 0,
    val fecha: String = "",
    val diasSinMedir: Int = 0
)
