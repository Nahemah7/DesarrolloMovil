package com.example.rinconsur.data.remoto

import com.example.rinconsur.data.FlujoRepository

class SincronizadorPadron(
    private val repositorio: FlujoRepository,
    private val tokens: TokenPreferencias,
    private val direccion: DireccionServidor
) {

    suspend fun traer(): Int {
        val guardado = tokens.leer() ?: return 0
        val cuentas = try {
            val respuesta = ClienteRemoto(direccion.leer()).usuarios.observadores("Bearer " + guardado)
            if (!respuesta.isSuccessful) return 0
            respuesta.body() ?: return 0
        } catch (e: Exception) {
            return 0
        }
        return repositorio.espejarPadron(cuentas)
    }
}
