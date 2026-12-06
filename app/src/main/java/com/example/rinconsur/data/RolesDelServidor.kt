package com.example.rinconsur.data

import android.content.Context

object RolesDelServidor {

    private const val PREFS = "rinconsur_roles"
    private const val CLAVE = "codigos"

    private var codigos: Set<String> = emptySet()
    private var cargado = false

    fun cargar(context: Context) {
        if (cargado) return
        val texto = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CLAVE, null)
        codigos = texto?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet().orEmpty()
        cargado = true
    }

    fun existe(codigo: String): Boolean = codigos.isEmpty() || codigos.contains(codigo)

    fun vigilados(): Set<String> = codigos

    fun guardar(context: Context, nuevos: Set<String>) {
        if (nuevos.isEmpty()) return
        codigos = nuevos
        cargado = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(CLAVE, nuevos.joinToString(","))
            .apply()
    }
}
