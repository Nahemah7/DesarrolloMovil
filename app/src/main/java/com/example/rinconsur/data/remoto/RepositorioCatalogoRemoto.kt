package com.example.rinconsur.data.remoto

import android.content.Context
import com.example.rinconsur.data.CatalogoDelServidor

class RepositorioCatalogoRemoto(
    private val contexto: Context,
    private val direccion: String,
    private val token: String
) {

    suspend fun traer(): Boolean = try {
        val api = ClienteRemoto(direccion).catalogos
        val autorizacion = "Bearer " + token
        val rangos = api.rangos(autorizacion)
        val companias = api.companias(autorizacion)
        val clasificaciones = api.clasificaciones(autorizacion)
        if (!rangos.isSuccessful || !companias.isSuccessful || !clasificaciones.isSuccessful) {
            false
        } else {
            val porRango = aMapa(rangos.body())
            val porCompania = aMapa(companias.body())
            val porClasificacion = aMapa(clasificaciones.body())
            CatalogoDelServidor.guardar(contexto, porRango, porCompania, porClasificacion)
            com.example.rinconsur.data.FlujoRepository(contexto)
                .actualizarNombresDeCatalogo(porRango, porCompania, porClasificacion)
            porRango.isNotEmpty() || porCompania.isNotEmpty() || porClasificacion.isNotEmpty()
        }
    } catch (e: Exception) {
        false
    }

    private fun aMapa(lista: List<CatalogoRemoto>?): Map<Long, String> =
        lista.orEmpty()
            .filter { it.nombre.isNotBlank() }
            .associate { it.id to it.nombre }
}
