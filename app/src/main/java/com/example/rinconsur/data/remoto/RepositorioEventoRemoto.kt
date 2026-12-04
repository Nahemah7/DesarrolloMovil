package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.EventoDia
import com.example.rinconsur.model.TipoEvento

class RepositorioEventoRemoto(direccion: String, token: String) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun registrar(evento: EventoDia): String? = try {
        val cuerpo = mapOf(
            "fechaInicio" to evento.fechaInicio,
            "fechaFin" to evento.fechaFin,
            "idTipoEvento" to evento.tipo.idTipo,
            "idAcceso" to (evento.idAcceso?.toInt() ?: 0),
            "descripcion" to evento.descripcion
        )
        val respuesta = cliente.medicion.registrarEvento(autorizacion, cuerpo)
        if (respuesta.isSuccessful) respuesta.body()?.codigo else null
    } catch (e: Exception) {
        null
    }

    suspend fun anular(codigo: String, motivo: String): Boolean = try {
        val respuesta = cliente.medicion.anularEvento(autorizacion, codigo, mapOf("motivo" to motivo))
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }

    suspend fun deFecha(fecha: String): List<EventoDia>? = try {
        val respuesta = cliente.medicion.eventos(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body()?.map { aModelo(it) } else null
    } catch (e: Exception) {
        null
    }

    private fun aModelo(r: EventoRemoto): EventoDia = EventoDia(
        id = r.id.toLong(),
        codigo = r.codigo,
        fechaInicio = r.fechaInicio,
        fechaFin = r.fechaFin,
        tipo = TipoEvento.entries.firstOrNull { it.idTipo.toInt() == r.idTipoEvento } ?: TipoEvento.entries.first(),
        idAcceso = r.idAcceso?.toLong(),
        descripcion = r.descripcion,
        idUsuarioRegistra = r.idUsuarioRegistra.toLong(),
        anulado = r.anulado,
        motivoAnulacion = r.motivoAnulacion
    )
}
