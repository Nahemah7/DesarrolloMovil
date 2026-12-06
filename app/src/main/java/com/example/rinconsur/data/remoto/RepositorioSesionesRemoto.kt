package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.SesionResumen

class RepositorioSesionesRemoto(
    direccion: String,
    private val token: String
) {
    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun sesionesDeFecha(fecha: String): List<SesionResumen>? = try {
        val respuesta = cliente.medicion.sesionesDelDia(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aResumen() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun porValidar(): List<SesionResumen>? = try {
        val respuesta = cliente.medicion.porValidar(autorizacion)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aResumen() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun editar(
        idSesionRemota: Long,
        idAcceso: Long,
        horaInicio: String,
        horaFin: String,
        idObservador: Long,
        nombreObservador: String?
    ): Boolean = try {
        val respuesta = cliente.medicion.editar(
            autorizacion,
            idSesionRemota.toInt(),
            PeticionEditarSesion(
                idAcceso = idAcceso.toInt(),
                horaInicio = horaInicio,
                horaFin = horaFin,
                idObservador = idObservador.toInt(),
                observadorNombre = nombreObservador
            )
        )
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }

    suspend fun eliminar(idSesionRemota: Long): Boolean = try {
        cliente.medicion.eliminarSesion(autorizacion, idSesionRemota).isSuccessful
    } catch (e: Exception) {
        false
    }

    suspend fun porId(idSesionRemota: Long): SesionResumen? = try {
        val respuesta = cliente.medicion.porId(autorizacion, idSesionRemota.toInt())
        if (respuesta.isSuccessful) respuesta.body()?.aResumen() else null
    } catch (e: Exception) {
        null
    }

    suspend fun iniciar(idSesionRemota: Long): Boolean = try {
        val respuesta = cliente.medicion.iniciar(autorizacion, idSesionRemota.toInt())
        respuesta.isSuccessful || respuesta.code() == 409
    } catch (e: Exception) {
        false
    }

    suspend fun cerrar(idSesionRemota: Long, hora: String): Boolean = try {
        val respuesta = cliente.medicion.cerrar(autorizacion, idSesionRemota.toInt(), mapOf("hora" to hora))
        respuesta.isSuccessful || respuesta.code() == 409
    } catch (e: Exception) {
        false
    }

    suspend fun rechazar(idSesion: Long, motivo: String): Boolean = try {
        val respuesta = cliente.medicion.rechazar(autorizacion, idSesion.toInt(), mapOf("motivo" to motivo, "detalle" to ""))
        respuesta.isSuccessful || respuesta.code() == 409
    } catch (e: Exception) {
        false
    }

    suspend fun anularRegistro(idRegistro: Long, motivo: String): Boolean = try {
        val respuesta = cliente.medicion.anularRegistro(autorizacion, idRegistro.toInt(), mapOf("motivo" to motivo, "detalle" to ""))
        respuesta.isSuccessful || respuesta.code() == 409
    } catch (e: Exception) {
        false
    }

    suspend fun validar(idSesion: Long): Boolean = try {
        val respuesta = cliente.medicion.validar(autorizacion, idSesion.toInt())
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }
}
