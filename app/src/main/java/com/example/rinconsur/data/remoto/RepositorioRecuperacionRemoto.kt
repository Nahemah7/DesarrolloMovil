package com.example.rinconsur.data.remoto

class RepositorioRecuperacionRemoto(direccion: String, token: String?) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + (token ?: "")

    suspend fun preguntas(rut: String): List<Long>? = try {
        val respuesta = cliente.autenticacion.preguntasDe(autorizacion, rut)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.toLong() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun recuperar(rut: String, respuestas: List<Pair<Long, String>>, clave: String): Int = try {
        val cuerpo = mapOf(
            "rut" to rut,
            "respuestas" to respuestas.map { mapOf("idPregunta" to it.first.toInt(), "respuesta" to it.second) },
            "claveNueva" to clave
        )
        cliente.autenticacion.recuperar(cuerpo).code()
    } catch (e: Exception) {
        0
    }

    suspend fun guardarPreguntas(respuestas: List<Pair<Long, String>>): Boolean = try {
        val cuerpo = mapOf(
            "respuestas" to respuestas.map { mapOf("idPregunta" to it.first.toInt(), "respuesta" to it.second) }
        )
        cliente.autenticacion.guardarPreguntas(autorizacion, cuerpo).isSuccessful
    } catch (e: Exception) {
        android.util.Log.e("PUBLICAR", "fallo al publicar: " + e.javaClass.simpleName + " / " + e.message)
        false
    }
}
