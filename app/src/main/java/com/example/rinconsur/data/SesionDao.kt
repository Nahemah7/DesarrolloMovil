package com.example.rinconsur.data

import android.content.ContentValues
import android.database.Cursor
import com.example.rinconsur.model.Compania
import com.example.rinconsur.model.DetalleSesion
import com.example.rinconsur.model.EstadoSesion
import com.example.rinconsur.model.GrupoConteo
import com.example.rinconsur.model.RangoEtario
import com.example.rinconsur.model.Registro
import com.example.rinconsur.model.ResumenSesion
import com.example.rinconsur.model.SesionResumen
import com.example.rinconsur.model.Clasificacion

internal class SesionDao(private val helper: FlujoDbHelper) {

    fun sesionEnCursoDe(idObservador: Long): SesionResumen? =
        consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.id_observador = ? AND s.id_estado = ?", arrayOf(idObservador.toString(), FlujoDbHelper.ESTADO_EN_CURSO.toString())).firstOrNull()

    fun sesionesDeFecha(fecha: String): List<SesionResumen> =
        consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.fecha = ? ORDER BY s.hora_inicio_prog", arrayOf(fecha))

    fun buscarSesion(idSesion: Long): SesionResumen? =
        consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.id_sesion = ?", arrayOf(idSesion.toString())).firstOrNull()

    fun programarSesion(
        idAcceso: Long,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        idObservador: Long,
        idProgramador: Long
    ): String {
        val siguiente = helper.readableDatabase
            .rawQuery("SELECT COALESCE(MAX(id_sesion), 0) + 1 AS siguiente FROM sesion_observacion", null)
            .use { c -> if (c.moveToNext()) c.long("siguiente") else 1L }
        val codigo = "S-" + siguiente.toString().padStart(4, '0')
        val valores = ContentValues().apply {
            put("id_sesion", siguiente)
            put("codigo", codigo)
            put("id_acceso", idAcceso)
            put("fecha", fecha)
            put("hora_inicio_prog", horaInicio)
            put("hora_fin_prog", horaFin)
            put("id_estado", FlujoDbHelper.ESTADO_PROGRAMADA)
            put("id_observador", idObservador)
            put("id_programador", idProgramador)
        }
        helper.writableDatabase.insert("sesion_observacion", null, valores)
        return codigo
    }

    fun sesionesPorValidarTodas(): List<SesionResumen> =
        consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.id_estado = ? ORDER BY s.fecha DESC, s.hora_inicio_prog",
            arrayOf(FlujoDbHelper.ESTADO_FINALIZADA.toString()))

    fun sesionesDeLosUltimosDias(desde: String, dias: Int): List<SesionResumen> =
        consultarSesiones(
            FlujoDbHelper.SQL_SESIONES + "WHERE s.fecha <= ? AND s.fecha >= date(?, ?) ORDER BY s.fecha DESC, s.hora_inicio_prog",
            arrayOf(desde, desde, "-" + dias + " day")
        )

    fun abiertasAntesDe(fechaHoy: String, horaMarca: String): List<SesionResumen> =
        consultarSesiones(
            FlujoDbHelper.SQL_SESIONES +
                "WHERE s.id_estado = 2 AND s.inicio_real IS NOT NULL AND s.inicio_real <> '' " +
                "AND (s.fecha < ? OR (s.fecha = ? AND s.inicio_real <= ?)) ORDER BY s.inicio_real",
            arrayOf(fechaHoy, fechaHoy, horaMarca)
        )

    fun sesionesPorValidar(fecha: String): List<SesionResumen> =
        consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.fecha = ? AND s.id_estado = ?", arrayOf(fecha, FlujoDbHelper.ESTADO_FINALIZADA.toString()))

    fun resumenDeSesion(idSesion: Long): ResumenSesion {
        val sesion = consultarSesiones(FlujoDbHelper.SQL_SESIONES + "WHERE s.id_sesion = ?", arrayOf(idSesion.toString())).firstOrNull()
            ?: return ResumenSesion(codigo = "")
        return ResumenSesion(
            codigo = sesion.codigo,
            transito = sesion.transito,
            visita = sesion.visita,
            noDeterminado = sesion.noDeterminado
        )
    }

    fun iniciarSesion(idSesion: Long, hora: String): Int =
        helper.writableDatabase.update(
            "sesion_observacion",
            ContentValues().apply {
                put("inicio_real", hora)
                put("id_estado", FlujoDbHelper.ESTADO_EN_CURSO)
            },
            "id_sesion = ?", arrayOf(idSesion.toString())
        )

    fun cerrarSesionReal(idSesion: Long, hora: String): Int =
        helper.writableDatabase.update(
            "sesion_observacion",
            ContentValues().apply {
                put("fin_real", hora)
                put("id_estado", FlujoDbHelper.ESTADO_FINALIZADA)
            },
            "id_sesion = ? AND id_estado = ?",
            arrayOf(idSesion.toString(), FlujoDbHelper.ESTADO_EN_CURSO.toString())
        )

    fun borrarSesion(idSesion: Long): Int =
        helper.writableDatabase.delete(
            "sesion_observacion", "id_sesion = ?", arrayOf(idSesion.toString())
        )

    fun revisarSesion(idSesion: Long, estado: EstadoSesion, idRevisor: Long, motivo: String? = null): Int =
        helper.writableDatabase.update(
            "sesion_observacion",
            ContentValues().apply {
                put("id_estado", estado.idEstado)
                put("id_revisor", idRevisor)
                put("fecha_revision", ahora())
                put("motivo_rechazo", motivo)
            },
            "id_sesion = ?", arrayOf(idSesion.toString())
        )

    fun insertarRegistro(
        idSesion: Long,
        clasificacion: Clasificacion,
        rangoEtario: RangoEtario,
        compania: Compania,
        comprasOtraTienda: Boolean,
        seDirige: Long? = null
    ): Long {

        val estadoActual = helper.writableDatabase.rawQuery(
            "SELECT id_estado FROM sesion_observacion WHERE id_sesion = ?",
            arrayOf(idSesion.toString())
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else -1L }
        if (estadoActual != FlujoDbHelper.ESTADO_EN_CURSO) return -1L
        val valores = ContentValues().apply {
            put("id_sesion", idSesion)
            put("fecha_hora", ahora())
            put("id_clasificacion", clasificacion.idClasificacion)
            put("id_rango", rangoEtario.idRango)
            put("id_tipo_compania", compania.idTipo)
            put("compras_otra_tienda", if (comprasOtraTienda) 1 else 0)
            put("id_acceso_destino", seDirige)
            put("anulado", 0)
            put("uuid_cliente", java.util.UUID.randomUUID().toString())
        }
        return helper.writableDatabase.insert("registro_observacion", null, valores)
    }

    fun marcarRemota(idLocal: Long, idRemoto: Long) {
        helper.writableDatabase.execSQL(
            "UPDATE sesion_observacion SET id_remoto = ? WHERE id_sesion = ?",
            arrayOf(idRemoto, idLocal)
        )
    }

    fun adoptarDelServicio(idLocal: Long, idRemoto: Long, codigoServicio: String) {
        helper.writableDatabase.execSQL(
            "UPDATE sesion_observacion SET id_remoto = ?, codigo = ? WHERE id_sesion = ?",
            arrayOf(idRemoto, codigoServicio, idLocal)
        )
    }

    fun espejarDelServicio(sesiones: List<SesionResumen>) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            for (s in sesiones) {
                val idRemoto = s.idRemoto ?: continue
                if (s.codigo.isEmpty() || s.fecha.isEmpty()) continue
                val existente = db.rawQuery(
                    "SELECT id_sesion FROM sesion_observacion WHERE id_remoto = ? OR codigo = ? LIMIT 1",
                    arrayOf(idRemoto.toString(), s.codigo)
                ).use { if (it.moveToFirst()) it.getLong(0) else null }
                val fila = arrayOf<Any>(
                    s.codigo, s.idAcceso, s.fecha, s.horaInicioProg, s.horaFinProg,
                    s.estado.idEstado, s.idObservador, idRemoto
                )
                runCatching {
                    if (existente == null) {
                        db.execSQL(
                            "INSERT INTO sesion_observacion (codigo, id_acceso, fecha, hora_inicio_prog, " +
                                "hora_fin_prog, id_estado, id_observador, id_programador, id_remoto) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                            arrayOf<Any>(
                                s.codigo, s.idAcceso, s.fecha, s.horaInicioProg, s.horaFinProg,
                                s.estado.idEstado, s.idObservador, s.idObservador, idRemoto
                            )
                        )
                    } else {
                        db.execSQL(
                            "UPDATE sesion_observacion SET codigo = ?, id_acceso = ?, fecha = ?, " +
                                "hora_inicio_prog = ?, hora_fin_prog = ?, id_estado = ?, id_observador = ?, " +
                                "id_remoto = ? WHERE id_sesion = ?",
                            arrayOf<Any>(*fila, existente)
                        )
                    }
                }
            }
            val fechas = sesiones.map { it.fecha }.filter { it.isNotEmpty() }.distinct()
            val ids = sesiones.mapNotNull { it.idRemoto }
            if (fechas.isNotEmpty() && ids.isNotEmpty()) {
                val marcas = fechas.joinToString(",") { "?" }
                val lista = ids.joinToString(",")
                val filtro = "id_remoto IS NOT NULL AND id_remoto NOT IN (" + lista + ") " +
                    "AND fecha IN (" + marcas + ") AND id_sesion NOT IN (" +
                    "SELECT r.id_sesion FROM registro_observacion r " +
                    "WHERE r.enviado = 0 AND r.id_sesion IS NOT NULL)"
                runCatching {
                    db.execSQL("DELETE FROM registro_observacion WHERE id_sesion IN " +
                        "(SELECT id_sesion FROM sesion_observacion WHERE " + filtro + ")", fechas.toTypedArray<Any>())
                    db.execSQL("DELETE FROM sesion_observacion WHERE " + filtro, fechas.toTypedArray<Any>())
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun sinPublicar(desde: String): List<Pair<Long, SesionResumen>> =
        consultarSesiones(
            FlujoDbHelper.SQL_SESIONES + "WHERE s.id_remoto IS NULL AND s.fecha >= ? ORDER BY s.fecha, s.hora_inicio_prog",
            arrayOf(desde)
        ).map { it.id to it }

    fun actualizarProgramada(
        idLocal: Long,
        idAcceso: Long,
        horaInicio: String,
        horaFin: String,
        idObservador: Long
    ): Int {
        val valores = arrayOf<Any>(idAcceso, horaInicio, horaFin, idObservador, idLocal)
        return helper.writableDatabase.compileStatement(
            "UPDATE sesion_observacion SET id_acceso = ?, hora_inicio_prog = ?, hora_fin_prog = ?, " +
                "id_observador = ? WHERE id_sesion = ? AND id_estado = 1"
        ).use { st ->
            st.bindLong(1, idAcceso)
            st.bindString(2, horaInicio)
            st.bindString(3, horaFin)
            st.bindLong(4, idObservador)
            st.bindLong(5, idLocal)
            st.executeUpdateDelete()
        }
    }

    fun idLocalDeRemota(idRemoto: Long): Long? =
        helper.readableDatabase.rawQuery(
            "SELECT id_sesion FROM sesion_observacion WHERE id_remoto = ? LIMIT 1",
            arrayOf(idRemoto.toString())
        ).use { if (it.moveToFirst()) it.getLong(0) else null }

    fun idRemotoDe(idLocal: Long): Long? =
        helper.readableDatabase.rawQuery(
            "SELECT id_remoto FROM sesion_observacion WHERE id_sesion = ?", arrayOf(idLocal.toString())
        ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }

    fun idPorCodigo(codigo: String): Long =
        helper.readableDatabase.rawQuery(
            "SELECT id_sesion FROM sesion_observacion WHERE codigo = ?", arrayOf(codigo)
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    fun idRemotoPorCodigo(codigo: String): Long? =
        helper.readableDatabase.rawQuery(
            "SELECT id_remoto FROM sesion_observacion WHERE codigo = ?", arrayOf(codigo)
        ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }

    fun anularRegistro(idRegistro: Long, motivo: String, idColaborador: Long): Int =
        helper.writableDatabase.update(
            "registro_observacion",
            ContentValues().apply {
                put("anulado", 1)
                put("motivo_anulacion", motivo)
                put("id_usuario_anula", idColaborador)
                put("fecha_anulacion", ahora())
            },
            "id_registro = ?", arrayOf(idRegistro.toString())
        )

    fun idRemotoDeRegistro(idRegistro: Long): Long? =
        helper.readableDatabase.rawQuery(
            "SELECT id_remoto FROM registro_observacion WHERE id_registro = ? AND id_remoto IS NOT NULL",
            arrayOf(idRegistro.toString())
        ).use { if (it.moveToFirst()) it.getLong(0) else null }

    fun ultimosRegistros(idSesion: Long, limite: Int = 8): List<Registro> {
        val lista = mutableListOf<Registro>()
        helper.readableDatabase.rawQuery(
            "SELECT r.*, c.nombre AS clasificacion_nombre, s.codigo AS codigo_sesion FROM registro_observacion r " +
                "JOIN clasificacion c ON c.id_clasificacion = r.id_clasificacion " +
                "JOIN sesion_observacion s ON s.id_sesion = r.id_sesion " +
                "WHERE r.id_sesion = ? ORDER BY r.id_registro DESC LIMIT ?",
            arrayOf(idSesion.toString(), limite.toString())
        ).use { c ->
            while (c.moveToNext()) lista.add(leerRegistro(c))
        }
        return lista
    }

    fun detalleDeSesion(idSesion: Long): DetalleSesion? {
        val resumen = buscarSesion(idSesion) ?: return null
        val db = helper.readableDatabase
        val args = arrayOf(idSesion.toString())

        var validos = 0
        var anulados = 0
        var primera: String? = null
        var ultima: String? = null
        db.rawQuery(
            "SELECT SUM(CASE WHEN anulado = 0 THEN 1 ELSE 0 END) AS validos, " +
                "SUM(CASE WHEN anulado = 1 THEN 1 ELSE 0 END) AS anulados, " +
                "MIN(CASE WHEN anulado = 0 THEN fecha_hora END) AS primera, " +
                "MAX(CASE WHEN anulado = 0 THEN fecha_hora END) AS ultima " +
                "FROM registro_observacion WHERE id_sesion = ?",
            args
        ).use { c ->
            if (c.moveToNext()) {
                validos = c.entero("validos")
                anulados = c.entero("anulados")
                primera = c.textoOpcional("primera")
                ultima = c.textoOpcional("ultima")
            }
        }
        if (validos == 0) {
            return DetalleSesion(resumen, validos, anulados, primera, ultima)
        }

        fun grupos(select: String, join: String, extra: String, grupo: String, orden: String): List<GrupoConteo> {
            val sql = "SELECT " + select + ", COUNT(*) AS cantidad, " +
                "ROUND(100.0 * COUNT(*) / NULLIF(?, 0), 1) AS porcentaje " +
                "FROM registro_observacion r " + join +
                " WHERE r.id_sesion = ? AND r.anulado = 0 " + extra +
                " GROUP BY " + grupo + " ORDER BY " + orden
            val lista = mutableListOf<GrupoConteo>()
            db.rawQuery(sql, arrayOf(validos.toString(), idSesion.toString())).use { c ->
                while (c.moveToNext()) {
                    lista.add(GrupoConteo(c.texto("etiqueta"), c.entero("cantidad"), c.decimalOpcional("porcentaje")))
                }
            }
            return lista
        }

        return DetalleSesion(
            sesion = resumen,
            registrosValidos = validos,
            anulados = anulados,
            primeraMarca = primera,
            ultimaMarca = ultima,
            porClasificacion = grupos(
                "c.nombre AS etiqueta",
                "JOIN clasificacion c ON c.id_clasificacion = r.id_clasificacion",
                "", "c.nombre", "COUNT(*) DESC"
            ),
            porRango = grupos(
                "rg.nombre AS etiqueta",
                "JOIN rango_etario rg ON rg.id_rango = r.id_rango",
                "", "rg.nombre, rg.orden", "rg.orden"
            ),
            porCompania = grupos(
                "tc.nombre AS etiqueta",
                "JOIN tipo_compania tc ON tc.id_tipo_compania = r.id_tipo_compania",
                "", "tc.nombre", "COUNT(*) DESC"
            ),
            comprasOtraTienda = grupos(
                "CASE WHEN r.compras_otra_tienda = 1 THEN 'Compró en otra tienda' " +
                    "ELSE 'No compró en otra tienda' END AS etiqueta",
                "", "", "r.compras_otra_tienda", "r.compras_otra_tienda DESC"
            ),
            destinosTransito = grupos(
                "a.codigo AS etiqueta",
                "JOIN acceso a ON a.id_acceso = r.id_acceso_destino",
                "AND r.id_clasificacion = 1", "a.codigo", "COUNT(*) DESC"
            )
        )
    }

    private fun consultarSesiones(sql: String, args: Array<String>?): List<SesionResumen> {
        val lista = mutableListOf<SesionResumen>()
        helper.readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    SesionResumen(
                        id = c.long("id_sesion"),
                        codigo = c.texto("codigo"),
                        idAcceso = c.long("id_acceso"),
                        fecha = c.texto("fecha"),
                        horaInicioProg = c.texto("hora_inicio_prog"),
                        horaFinProg = c.texto("hora_fin_prog"),
                        inicioReal = c.textoOpcional("inicio_real"),
                        finReal = c.textoOpcional("fin_real"),
                        estado = EstadoSesion.porNombre(c.texto("estado_nombre")),
                        idObservador = c.long("id_observador"),
                        idProgramador = c.long("id_programador"),
                        idRevisor = c.longOpcional("id_revisor"),
                        fechaRevision = c.textoOpcional("fecha_revision"),
                        motivoRechazo = c.textoOpcional("motivo_rechazo"),
                        nombreObservador = c.texto("nombre_observador"),
                        idRemoto = c.longOpcional("id_remoto"),
                        registrosValidos = c.entero("registros_validos"),
                        transito = c.entero("transito"),
                        visita = c.entero("visita"),
                        noDeterminado = c.entero("no_determinado"),
                        pctTransito = c.decimalOpcional("pct_transito")
                    )
                )
            }
        }
        return lista
    }

    private fun leerRegistro(c: Cursor) = Registro(
        id = c.long("id_registro"),
        idSesion = c.long("id_sesion"),
        codigoSesion = c.texto("codigo_sesion"),
        fechaHora = c.texto("fecha_hora"),
        hora = c.texto("fecha_hora").takeLast(8).take(5),
        clasificacion = Clasificacion.porNombre(c.texto("clasificacion_nombre")),
        rangoEtario = RangoEtario.porId(c.long("id_rango")),
        compania = Compania.porId(c.long("id_tipo_compania")),
        comprasOtraTienda = c.entero("compras_otra_tienda") == 1,
        seDirige = c.longOpcional("id_acceso_destino"),
        anulado = c.entero("anulado") == 1,
        idUsuarioAnula = c.longOpcional("id_usuario_anula"),
        fechaAnulacion = c.textoOpcional("fecha_anulacion"),
        motivoAnulacion = c.textoOpcional("motivo_anulacion")
    )
}
