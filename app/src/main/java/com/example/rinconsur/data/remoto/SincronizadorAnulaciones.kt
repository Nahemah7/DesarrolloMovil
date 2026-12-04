package com.example.rinconsur.data.remoto

class SincronizadorAnulaciones(
    private val pendientes: AnulacionesPendientes,
    private val tokens: TokenPreferencias,
    private val direccion: DireccionServidor
) {

    suspend fun enviarPendientes(): Int {
        val token = tokens.leer() ?: return 0
        val cola = pendientes.leer()
        if (cola.isEmpty()) return 0
        val remoto = RepositorioSesionesRemoto(direccion.leer(), token)
        val usuario = tokens.idUsuario()
        var enviados = 0
        for ((idRegistro, guardado) in cola) {
            val partes = guardado.split("|")
            val motivo = partes.getOrNull(0).orEmpty()
            val quien = partes.getOrNull(1)?.toLongOrNull()
            if (quien != null && usuario > 0 && quien != usuario) continue
            val anulada = remoto.anularRegistro(idRegistro, motivo)
            if (anulada) {
                pendientes.olvidar(idRegistro)
                enviados++
            }
        }
        return enviados
    }
}
