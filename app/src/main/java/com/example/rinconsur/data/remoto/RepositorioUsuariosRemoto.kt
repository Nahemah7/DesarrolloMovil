package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.Genero
import com.example.rinconsur.model.NuevaPersona
import com.example.rinconsur.model.PerfilUsuario

class RepositorioUsuariosRemoto(direccion: String, token: String) {

    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun cuentas(): List<UsuarioRemoto>? = try {
        val respuesta = cliente.usuarios.lista(autorizacion)
        if (respuesta.isSuccessful) respuesta.body() else null
    } catch (e: Exception) {
        null
    }

    suspend fun editar(
        idUsuario: Long,
        datos: NuevaPersona,
        perfil: PerfilUsuario,
        genero: Genero,
        activo: Boolean
    ): Boolean = try {
        val cuerpo = CuerpoEditarUsuario(
            nombres = datos.nombres,
            apellidoPaterno = datos.apellidoPaterno,
            apellidoMaterno = datos.apellidoMaterno.orEmpty(),
            correo = datos.correo,
            telefono = datos.telefono.orEmpty(),
            genero = genero.codigo,
            rol = perfil.codigo,
            activo = activo
        )
        val respuesta = cliente.usuarios.editar(autorizacion, idUsuario.toInt(), cuerpo)
        respuesta.isSuccessful
    } catch (e: Exception) {
        false
    }
}
