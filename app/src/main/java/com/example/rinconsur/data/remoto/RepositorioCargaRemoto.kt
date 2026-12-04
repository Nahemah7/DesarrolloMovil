package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.BloqueCarga
import com.example.rinconsur.model.CargaDia

class RepositorioCargaRemoto(direccion: String, token: String) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun deFecha(fecha: String): CargaDia? = try {
        val respuesta = cliente.medicion.carga(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body()?.let { aModelo(it) } else null
    } catch (e: Exception) {
        null
    }

    suspend fun guardar(carga: CargaDia): Boolean = try {
        val cuerpo = mapOf(
            "bloques" to carga.bloques.map { b ->
                mapOf(
                    "idBloque" to b.idBloque.toInt(),
                    "ingresos" to (b.ingresosNumero ?: 0),
                    "boletas" to (b.boletasNumero ?: 0),
                    "detalle" to if (b.detallado) {
                        b.detalle.mapKeys { it.key.toInt() }.mapValues { (it.value.trim().toIntOrNull() ?: 0) }
                    } else {
                        emptyMap<Int, Int>()
                    }
                )
            }
        )
        val respuesta = cliente.medicion.guardarCarga(autorizacion, carga.fecha, cuerpo)
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }

    private fun aModelo(remota: CargaRemota): CargaDia {
        val bloques = remota.bloques
            .filter { it.ingresos > 0 || it.boletas > 0 || !it.detalle.isNullOrEmpty() }
            .map { b ->
                BloqueCarga(
                    idBloque = b.idBloque.toLong(),
                    hora = "",
                    ingresos = b.ingresos.toString(),
                    boletas = if (b.boletas > 0) b.boletas.toString() else "",
                    detalle = (b.detalle ?: emptyMap()).mapKeys { it.key.toLong() }
                        .mapValues { (it.value).toString() },
                    detallado = !b.detalle.isNullOrEmpty()
                )
            }
        return CargaDia(fecha = remota.fecha, bloques = bloques)
    }
}
