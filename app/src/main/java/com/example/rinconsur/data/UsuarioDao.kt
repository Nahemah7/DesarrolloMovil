package com.example.rinconsur.data

import android.content.ContentValues
import com.example.rinconsur.model.Colaborador
import com.example.rinconsur.model.PreguntaSeguridad
import com.example.rinconsur.model.Genero
import com.example.rinconsur.model.NuevaPersona
import com.example.rinconsur.model.PerfilUsuario

internal class UsuarioDao(private val helper: FlujoDbHelper) {

    fun buscarColaboradorPorRut(rut: String): Colaborador? =
        consultarColaboradores(FlujoDbHelper.SQL_USUARIO + "WHERE u.rut = ?", arrayOf(rut)).firstOrNull()

    fun buscarColaboradorPorId(id: Long): Colaborador? =
        consultarColaboradores(FlujoDbHelper.SQL_USUARIO + "WHERE u.id_usuario = ?", arrayOf(id.toString())).firstOrNull()

    fun cambiarNombre(idUsuario: Long, nombres: String, apellidoPaterno: String): Int {
        val valores = ContentValues().apply {
            put("nombres", nombres)
            put("apellido_paterno", apellidoPaterno)
        }
        return helper.writableDatabase.update("usuario", valores, "id_usuario = ?", arrayOf(idUsuario.toString()))
    }

    fun listarPreguntas(): List<PreguntaSeguridad> {
        val lista = mutableListOf<PreguntaSeguridad>()
        helper.readableDatabase.rawQuery(
            "SELECT id_pregunta, texto FROM pregunta_seguridad WHERE activa = 1 ORDER BY id_pregunta", null
        ).use { c -> while (c.moveToNext()) lista.add(PreguntaSeguridad(id = c.getLong(0), texto = c.getString(1))) }
        return lista
    }

    fun listarPreguntasDe(idUsuario: Long): List<PreguntaSeguridad> {
        val lista = mutableListOf<PreguntaSeguridad>()
        helper.readableDatabase.rawQuery(
            """SELECT p.id_pregunta, p.texto FROM respuesta_seguridad r
               JOIN pregunta_seguridad p ON p.id_pregunta = r.id_pregunta
               WHERE r.id_usuario = ? ORDER BY p.id_pregunta""",
            arrayOf(idUsuario.toString())
        ).use { c -> while (c.moveToNext()) lista.add(PreguntaSeguridad(id = c.getLong(0), texto = c.getString(1))) }
        return lista
    }

    fun tienePreguntas(idUsuario: Long): Boolean =
        helper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM respuesta_seguridad WHERE id_usuario = ?", arrayOf(idUsuario.toString())
        ).use { c -> c.moveToFirst() && c.getInt(0) >= 1 }

    fun guardarRespuestas(idUsuario: Long, rut: String, respuestas: List<Pair<Long, String>>) {
        helper.writableDatabase.beginTransaction()
        try {
            helper.writableDatabase.delete("respuesta_seguridad", "id_usuario = ?", arrayOf(idUsuario.toString()))
            respuestas.forEach { (idPregunta, respuesta) ->
                val valores = ContentValues().apply {
                    put("id_usuario", idUsuario)
                    put("id_pregunta", idPregunta)
                    put("respuesta_hash", Clave.hash(rut, normalizarRespuesta(respuesta)))
                }
                helper.writableDatabase.insert("respuesta_seguridad", null, valores)
            }
            helper.writableDatabase.setTransactionSuccessful()
        } finally {
            helper.writableDatabase.endTransaction()
        }
    }

    fun verificarRespuestas(idUsuario: Long, rut: String, respuestas: List<Pair<Long, String>>): Boolean {
        if (respuestas.isEmpty()) return false
        var correctas = 0
        respuestas.forEach { (idPregunta, respuesta) ->
            helper.readableDatabase.rawQuery(
                "SELECT respuesta_hash FROM respuesta_seguridad WHERE id_usuario = ? AND id_pregunta = ?",
                arrayOf(idUsuario.toString(), idPregunta.toString())
            ).use { c ->
                if (c.moveToFirst() && c.getString(0) == Clave.hash(rut, normalizarRespuesta(respuesta))) correctas++
            }
        }
        return correctas == respuestas.size
    }

    fun guardarFoto(idUsuario: Long, foto: ByteArray?): Boolean {
        val valores = ContentValues().apply {
            if (foto == null || foto.isEmpty()) putNull("foto") else put("foto", foto)
        }
        return helper.writableDatabase.update(
            "usuario", valores, "id_usuario = ?", arrayOf(idUsuario.toString())
        ) == 1
    }

    fun fotoDe(idUsuario: Long): ByteArray? {
        helper.readableDatabase.query(
            "usuario", arrayOf("foto"), "id_usuario = ?", arrayOf(idUsuario.toString()),
            null, null, null
        ).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) return c.getBlob(0)
        }
        return null
    }

    fun cambiarClave(idUsuario: Long, nuevoHash: String): Boolean =
        helper.writableDatabase.update(
            "usuario", ContentValues().apply { put("password_hash", nuevoHash) },
            "id_usuario = ?", arrayOf(idUsuario.toString())
        ) == 1

    private fun normalizarRespuesta(respuesta: String): String = respuesta.trim().lowercase()

    fun listarObservadores(): List<Colaborador> =
        consultarColaboradores(
            FlujoDbHelper.SQL_USUARIO + "WHERE u.id_rol = (SELECT id_rol FROM rol WHERE nombre LIKE '%observador%')",
            arrayOf()
        )

    fun listarColaboradores(): List<Colaborador> =
        consultarColaboradores(FlujoDbHelper.SQL_USUARIO + "ORDER BY u.id_rol, u.nombres", arrayOf())

    private fun consultarColaboradores(sql: String, args: Array<String>?): List<Colaborador> {
        val lista = mutableListOf<Colaborador>()
        helper.readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    Colaborador(
                        id = c.long("id_usuario"),
                        rut = c.texto("rut"),
                        nombre = c.texto("nombres"),
                        apellido = c.texto("apellido_paterno"),
                        cargo = c.texto("cargo"),
                        perfil = PerfilUsuario.porCodigo(c.texto("rol_codigo")) ?: PerfilUsuario.OBSERVADOR,
                        activo = c.entero("activo") == 1,
                        genero = Genero.porCodigo(c.textoOpcional("genero")),
                        correo = c.texto("correo"),
                        telefono = c.textoOpcional("telefono"),
                        passwordHash = c.texto("password_hash"),
                        debeCambiarClave = c.entero("debe_cambiar_clave") == 1,
                        codigoVence = c.textoOpcional("codigo_vence")
                    )
                )
            }
        }
        return lista
    }

    fun crearColaborador(datos: NuevaPersona, codigoHash: String, vence: String): Long? {
        val perfil = datos.rol ?: return null
        val idRol = idRolDe(perfil) ?: return null
        val valores = ContentValues().apply {
            put("id_rol", idRol)
            put("rut", Rut.formatear(datos.rut))
            put("nombres", datos.nombres.trim())
            put("apellido_paterno", datos.apellidoPaterno.trim())
            put("apellido_materno", datos.apellidoMaterno.trim().ifBlank { null })
            put("genero", datos.genero.codigo)
            put("cargo", perfil.etiqueta(datos.genero))
            put("correo", datos.correo.trim().lowercase())
            put("telefono", datos.telefono.trim().ifBlank { null })
            put("password_hash", codigoHash)
            put("debe_cambiar_clave", 1)
            put("codigo_vence", vence)
            put("activo", 1)
        }
        val id = helper.writableDatabase.insert("usuario", null, valores)
        return if (id > 0) id else null
    }

    fun guardarDesdeServidor(
        rut: String,
        nombres: String,
        apellidoPaterno: String,
        apellidoMaterno: String?,
        genero: Genero,
        cargo: String,
        correo: String,
        telefono: String?,
        perfil: PerfilUsuario,
        claveHash: String,
        debeCambiarClave: Boolean,
        codigoVence: String?,
        idServidor: Int? = null
    ): Long? {
        val idRol = idRolDe(perfil) ?: return null
        val formateado = Rut.formatear(rut)
        val valores = ContentValues().apply {
            put("id_rol", idRol)
            put("rut", formateado)
            put("nombres", nombres.trim())
            put("apellido_paterno", apellidoPaterno.trim())
            put("apellido_materno", apellidoMaterno?.trim()?.ifBlank { null })
            put("genero", genero.codigo)
            put("cargo", cargo.trim().ifBlank { perfil.etiqueta(genero) })
            put("correo", correo.trim().lowercase())
            put("telefono", telefono?.trim()?.ifBlank { null })
            put("password_hash", claveHash)
            put("debe_cambiar_clave", if (debeCambiarClave) 1 else 0)
            put("codigo_vence", codigoVence)
            put("activo", 1)
        }
        val existente = buscarColaboradorPorRut(formateado)
        if (existente != null) {
            helper.writableDatabase.update("usuario", valores, "id_usuario = ?", arrayOf(existente.id.toString()))
            return existente.id
        }
        idServidor?.let { if (idLibre(it.toLong())) valores.put("id_usuario", it) }
        val id = helper.writableDatabase.insert("usuario", null, valores)
        return if (id > 0) id else null
    }

    private fun idLibre(id: Long): Boolean =
        helper.readableDatabase.rawQuery(
            "SELECT 1 FROM usuario WHERE id_usuario = ?",
            arrayOf(id.toString())
        ).use { !it.moveToFirst() }

    fun espejarPadron(cuentas: List<com.example.rinconsur.data.remoto.UsuarioRemoto>): Int {
        val db = helper.writableDatabase
        var cambios = 0
        db.beginTransaction()
        try {
            for (c in cuentas) {
                val rol = c.rol ?: continue
                val perfil = PerfilUsuario.porCodigo(rol) ?: continue
                val idRol = idRolDe(perfil) ?: continue
                val rutCrudo = c.rut ?: continue
                val rut = Rut.formatear(rutCrudo)
                if (rut.isBlank()) continue
                val genero = if ((c.genero ?: "F").equals("M", true)) Genero.MASCULINO else Genero.FEMENINO
                val nombres = (c.nombres ?: "").trim().ifBlank { (c.nombre ?: "").trim() }
                val apellido = (c.apellidoPaterno ?: "").trim().ifBlank { "-" }
                val valores = ContentValues().apply {
                    put("id_rol", idRol)
                    put("nombres", nombres)
                    put("apellido_paterno", apellido)
                    put("cargo", (c.cargo ?: "").trim().ifBlank { perfil.etiqueta(genero) })
                    put("correo", (c.correo ?: "").trim().lowercase())
                    put("telefono", c.telefono?.trim()?.ifBlank { null })
                    put("genero", genero.codigo)
                    put("activo", if (c.activo != false) 1 else 0)
                }
                val existente = buscarColaboradorPorRut(rut)
                if (existente != null) {
                    db.update("usuario", valores, "id_usuario = ?", arrayOf(existente.id.toString()))
                } else {
                    valores.put("rut", rut)
                    valores.put("password_hash", "!")
                    valores.put("debe_cambiar_clave", 1)
                    c.id?.let { if (idLibre(it.toLong())) valores.put("id_usuario", it) }
                    db.insert("usuario", null, valores)
                }
                cambios++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return cambios
    }

    fun regenerarCodigo(idUsuario: Long, codigoHash: String, vence: String): Boolean {
        val valores = ContentValues().apply {
            put("password_hash", codigoHash)
            put("debe_cambiar_clave", 1)
            put("codigo_vence", vence)
        }
        return helper.writableDatabase.update("usuario", valores, "id_usuario = ?", arrayOf(idUsuario.toString())) > 0
    }

    fun definirClaveDefinitiva(idUsuario: Long, claveHash: String): Boolean {
        val valores = ContentValues().apply {
            put("password_hash", claveHash)
            put("debe_cambiar_clave", 0)
            put("codigo_vence", null as String?)
        }
        return helper.writableDatabase.update("usuario", valores, "id_usuario = ?", arrayOf(idUsuario.toString())) > 0
    }

    private fun idRolDe(perfil: PerfilUsuario): Long? =
        helper.readableDatabase.rawQuery(
            "SELECT id_rol FROM rol WHERE codigo = ?", arrayOf(perfil.codigo)
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else null }

    fun actualizarColaborador(
        idUsuario: Long,
        datos: NuevaPersona,
        perfil: PerfilUsuario,
        genero: Genero,
        activo: Boolean
    ): Boolean {
        val idRol = idRolDe(perfil) ?: return false
        val valores = ContentValues().apply {
            put("id_rol", idRol)
            put("nombres", datos.nombres.trim())
            put("apellido_paterno", datos.apellidoPaterno.trim())
            put("apellido_materno", datos.apellidoMaterno.trim().ifBlank { null })
            put("genero", genero.codigo)
            put("cargo", perfil.etiqueta(genero))
            put("correo", datos.correo.trim().lowercase())
            put("telefono", datos.telefono.trim().ifBlank { null })
            put("activo", if (activo) 1 else 0)
        }
        return helper.writableDatabase.update("usuario", valores, "id_usuario = ?", arrayOf(idUsuario.toString())) > 0
    }
}
