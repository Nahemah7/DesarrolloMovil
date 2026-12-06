package com.example.rinconsur.data

import android.content.ContentValues
import com.example.rinconsur.model.Acceso
import com.example.rinconsur.model.BloqueHorario
import com.example.rinconsur.model.Compania
import com.example.rinconsur.model.RangoEtario

internal class CatalogoDao(private val helper: FlujoDbHelper) {

    fun listarAccesos(): List<Acceso> {
        val lista = mutableListOf<Acceso>()
        helper.readableDatabase.rawQuery("SELECT * FROM acceso ORDER BY id_acceso", null).use { c ->
            while (c.moveToNext()) {
                lista.add(
                    Acceso(
                        id = c.long("id_acceso"),
                        codigo = c.texto("codigo"),
                        nombre = c.texto("nombre"),
                        ubicacion = c.texto("ubicacion"),
                        observacion = c.texto("observacion")
                    )
                )
            }
        }
        return lista
    }

    fun listarBloques(): List<BloqueHorario> {
        val lista = mutableListOf<BloqueHorario>()
        helper.readableDatabase.rawQuery("SELECT * FROM bloque_horario ORDER BY id_bloque", null).use { c ->
            while (c.moveToNext()) {
                lista.add(BloqueHorario(c.long("id_bloque"), c.texto("hora_inicio"), c.texto("hora_fin")))
            }
        }
        return lista
    }

    fun actualizarAccesos(accesos: List<Acceso>) {
        val db = helper.writableDatabase
        accesos.forEach { a ->
            db.execSQL(
                "UPDATE acceso SET codigo = ?, nombre = ?, ubicacion = ?, observacion = ? WHERE id_acceso = ?",
                arrayOf(a.codigo, a.nombre, a.ubicacion, a.observacion, a.id)
            )
        }
    }

    fun actualizarBloques(bloques: List<BloqueHorario>) {
        val db = helper.writableDatabase
        bloques.forEach { b ->
            db.execSQL(
                "UPDATE bloque_horario SET hora_inicio = ?, hora_fin = ? WHERE id_bloque = ?",
                arrayOf(b.horaInicio, b.horaFin, b.id)
            )
        }
    }

    fun actualizarNombres(
        rangos: Map<Long, String>,
        companias: Map<Long, String>,
        clasificaciones: Map<Long, String>
    ) {
        val db = helper.writableDatabase
        rangos.forEach { (id, nombre) ->
            db.execSQL("UPDATE rango_etario SET nombre = ? WHERE id_rango = ?", arrayOf(nombre, id))
        }
        companias.forEach { (id, nombre) ->
            db.execSQL("UPDATE tipo_compania SET nombre = ? WHERE id_tipo_compania = ?", arrayOf(nombre, id))
        }
        clasificaciones.forEach { (id, nombre) ->
            db.execSQL("UPDATE clasificacion SET nombre = ? WHERE id_clasificacion = ?", arrayOf(nombre, id))
        }
    }

    fun listarRangosEtarios(): List<Pair<RangoEtario, String>> =
        RangoEtario.entries.map { it to it.etiqueta }

    fun listarCompanias(): List<Compania> = Compania.entries

    fun fechaHoy(): String = FechaTienda.hoy()

    fun fechaDeTrabajo(): String =
        helper.readableDatabase.rawQuery("SELECT MAX(fecha) AS fecha FROM conteo_ingreso", null).use { c ->
            if (c.moveToNext()) c.texto("fecha") else ""
        }
}
