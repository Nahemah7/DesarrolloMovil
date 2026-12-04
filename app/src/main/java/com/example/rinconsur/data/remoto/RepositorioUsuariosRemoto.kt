package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.Genero
import com.example.rinconsur.model.NuevaPersona
import com.example.rinconsur.model.PerfilUsuario

class RepositorioUsuariosRemoto(direccion: String, token: String) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun editar(
        idUsuario: Long,
        datos: NuevaPersona,
        perfil: PerfilUsuario,
        genero: Genero,
        activo: Boolean
    ): Boolean = try {
        val cuerpo = mapOf(
            "nombres" to datos.nombres,
            "apellidoPaterno" to datos.apellidoPaterno,
            "apellidoMaterno" to datos.apellidoMaterno.orEmpty(),
            "correo" to datos.correo,
            "telefono" to datos.telefono.orEmpty(),
            "genero" to genero.codigo,
            "rol" to perfil.codigo,
            "activo" to activo
        )
        val respuesta = cliente.usuarios.editar(autorizacion, idUsuario.toInt(), cuerpo)
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }
}
