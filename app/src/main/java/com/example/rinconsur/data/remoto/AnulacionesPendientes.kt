package com.example.rinconsur.data.remoto

import android.content.Context

class AnulacionesPendientes(contexto: Context) {

    private val prefs = contexto.getSharedPreferences("rinconsur_anulaciones", Context.MODE_PRIVATE)

    fun guardar(idRegistroRemoto: Long, motivo: String, idUsuario: Long) {
        val actuales = leer().toMutableMap()
        actuales[idRegistroRemoto] = motivo + SEPARADOR + idUsuario
        prefs.edit().putString(CLAVE, escribir(actuales)).apply()
    }

    fun olvidar(idRegistroRemoto: Long) {
        val actuales = leer().toMutableMap()
        if (actuales.remove(idRegistroRemoto) != null) {
            prefs.edit().putString(CLAVE, escribir(actuales)).apply()
        }
    }

    fun leer(): Map<Long, String> {
        val crudo = prefs.getString(CLAVE, "").orEmpty()
        if (crudo.isBlank()) return emptyMap()
        return crudo.split(FIN)
            .mapNotNull { trozo ->
                val partes = trozo.split(SEPARADOR)
                val id = partes.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                id to partes.getOrNull(1).orEmpty()
            }
            .toMap()
    }

    fun cantidad(): Int = leer().size

    private fun escribir(mapa: Map<Long, String>): String =
        mapa.entries.joinToString(FIN) { it.key.toString() + SEPARADOR + it.value }

    private companion object {
        const val CLAVE = "anulaciones"
        const val FIN = ";"
        const val SEPARADOR = "|"
    }
}
