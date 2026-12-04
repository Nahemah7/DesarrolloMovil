package com.example.rinconsur.data.remoto

class RepositorioMetaRemoto(direccion: String, token: String) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun deMes(anio: Int, mes: Int): Double? = try {
        val respuesta = cliente.medicion.meta(autorizacion, anio, mes)
        if (respuesta.isSuccessful) respuesta.body()?.objetivo else null
    } catch (e: Exception) {
        null
    }

    suspend fun guardar(anio: Int, mes: Int, porcentaje: Double): Boolean = try {
        val respuesta = cliente.medicion.guardarMeta(autorizacion, anio, mes, mapOf("porcentaje" to porcentaje))
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }
}
