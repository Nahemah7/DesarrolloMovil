package com.example.rinconsur.data

import android.content.Context

object CatalogoDelServidor {

    private const val PREFS = "rinconsur_catalogos"
    private const val CLAVE_RANGOS = "rangos"
    private const val CLAVE_COMPANIAS = "companias"
    private const val CLAVE_CLASIFICACIONES = "clasificaciones"

    private var rangos: Map<Long, String> = emptyMap()
    private var companias: Map<Long, String> = emptyMap()
    private var clasificaciones: Map<Long, String> = emptyMap()
    private var cargado = false

    fun cargar(context: Context) {
        if (cargado) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        rangos = leer(prefs.getString(CLAVE_RANGOS, null))
        companias = leer(prefs.getString(CLAVE_COMPANIAS, null))
        clasificaciones = leer(prefs.getString(CLAVE_CLASIFICACIONES, null))
        cargado = true
    }

    fun rango(id: Long): String? = rangos[id]

    fun compania(id: Long): String? = companias[id]

    fun clasificacion(id: Long): String? = clasificaciones[id]

    fun guardar(
        context: Context,
        nuevosRangos: Map<Long, String>,
        nuevasCompanias: Map<Long, String>,
        nuevasClasificaciones: Map<Long, String>
    ) {
        if (nuevosRangos.isEmpty() && nuevasCompanias.isEmpty() && nuevasClasificaciones.isEmpty()) return
        if (nuevosRangos.isNotEmpty()) rangos = nuevosRangos
        if (nuevasCompanias.isNotEmpty()) companias = nuevasCompanias
        if (nuevasClasificaciones.isNotEmpty()) clasificaciones = nuevasClasificaciones
        cargado = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(CLAVE_RANGOS, escribir(rangos))
            .putString(CLAVE_COMPANIAS, escribir(companias))
            .putString(CLAVE_CLASIFICACIONES, escribir(clasificaciones))
            .apply()
    }

    private fun escribir(mapa: Map<Long, String>): String =
        mapa.entries.joinToString("\n") { it.key.toString() + "|" + it.value }

    private fun leer(texto: String?): Map<Long, String> {
        if (texto.isNullOrBlank()) return emptyMap()
        val mapa = mutableMapOf<Long, String>()
        texto.lineSequence().forEach { linea ->
            val partes = linea.split("|", limit = 2)
            val id = partes.getOrNull(0)?.toLongOrNull()
            val nombre = partes.getOrNull(1)
            if (id != null && !nombre.isNullOrBlank()) mapa[id] = nombre
        }
        return mapa
    }
}
