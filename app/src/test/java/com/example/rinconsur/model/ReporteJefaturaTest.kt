package com.example.rinconsur.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReporteJefaturaTest {

    private fun reporte(vararg horas: HoraPunta) = ReporteJefatura(
        meta = MetaDelMes(anio = 2026, mes = 12, objetivo = 9.5, actual = null, dias = 0),
        horas = horas.toList(),
        bloques = listOf("10:00", "11:00", "12:00", "13:00")
    )

    @Test
    fun bloquePunta_eligeElBloqueConMasIngresos() {
        val r = reporte(
            HoraPunta("10:00", ingresos = 40, transito = 0, medidos = 0, bloques = 1),
            HoraPunta("12:00", ingresos = 120, transito = 0, medidos = 0, bloques = 2),
            HoraPunta("13:00", ingresos = 50, transito = 0, medidos = 0, bloques = 1)
        )

        assertEquals("12:00", r.bloquePunta?.hora)
    }

    @Test
    fun ejeDeBloques_mantieneLosBloquesSinCargaEnOrden() {
        val r = reporte(HoraPunta("12:00", ingresos = 120, transito = 0, medidos = 0, bloques = 2))

        assertEquals(listOf("10:00", "11:00", "12:00", "13:00"), r.ejeDeBloques)
        assertEquals(0, r.ingresosDelBloque("11:00"))
        assertEquals(120, r.ingresosDelBloque("12:00"))
    }
}
