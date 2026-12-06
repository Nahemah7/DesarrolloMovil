package com.example.rinconsur.model

import com.example.rinconsur.data.CatalogoDelServidor

enum class Clasificacion(private val etiquetaBase: String, val idClasificacion: Long) {
    TRANSITO("Tránsito", 1),
    VISITA("Visita", 2),
    NO_DETERMINADO("No determinado", 3);

    val etiqueta: String
        get() = CatalogoDelServidor.clasificacion(idClasificacion) ?: etiquetaBase

    companion object {
        fun porNombre(nombre: String): Clasificacion =
            entries.firstOrNull { it.etiqueta.equals(nombre, ignoreCase = true) } ?: NO_DETERMINADO

        fun porId(id: Long): Clasificacion =
            entries.firstOrNull { it.idClasificacion == id } ?: NO_DETERMINADO
    }
}
