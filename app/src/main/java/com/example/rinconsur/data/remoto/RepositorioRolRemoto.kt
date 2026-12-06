package com.example.rinconsur.data.remoto

import android.content.Context
import com.example.rinconsur.data.RolesDelServidor

class RepositorioRolRemoto(
    private val contexto: Context,
    private val direccion: String,
    private val token: String
) {

    suspend fun traer(): Boolean = try {
        val respuesta = ClienteRemoto(direccion).usuarios.roles("Bearer " + token)
        if (!respuesta.isSuccessful) {
            false
        } else {
            val codigos = respuesta.body().orEmpty().map { it.codigo }.filter { it.isNotBlank() }.toSet()
            RolesDelServidor.guardar(contexto, codigos)
            codigos.isNotEmpty()
        }
    } catch (e: Exception) {
        false
    }
}
