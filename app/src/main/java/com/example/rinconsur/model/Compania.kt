package com.example.rinconsur.model

import com.example.rinconsur.data.CatalogoDelServidor

enum class Compania(private val etiquetaBase: String, val idTipo: Long) {
    SOLO("Solo", 1),
    PAREJA("Pareja", 2),
    CON_NINOS("Con niños", 3),
    GRUPO_3_O_MAS("En grupo de 3 o más", 4);

    val etiqueta: String
        get() = CatalogoDelServidor.compania(idTipo) ?: etiquetaBase

    companion object {
        fun porId(id: Long): Compania = entries.firstOrNull { it.idTipo == id } ?: SOLO
    }
}
