package com.example.rinconsur.data.remoto

import com.example.rinconsur.model.MedicionPeriodo
import com.example.rinconsur.model.PersonalRendimiento
import com.example.rinconsur.model.IndicadoresDia
import com.example.rinconsur.model.SesionResumen
import com.example.rinconsur.model.OrigenTransito
import com.example.rinconsur.model.TransitoPorAcceso

class RepositorioIndicadoresRemoto(
    direccion: String,
    private val token: String
) {
    private val cliente = ClienteRemoto(direccion)
    private val autorizacion = "Bearer " + token

    suspend fun delDia(fecha: String): IndicadoresDia? = when (val consulta = consultaDelDia(fecha)) {
        is ConsultaIndicadores.Cifras -> consulta.datos
        else -> null
    }

    suspend fun delPeriodo(tipoDia: String, desde: String? = null, hasta: String? = null): IndicadoresDia? =
        when (val consulta = consultaDelPeriodo(tipoDia, desde, hasta)) {
            is ConsultaIndicadores.Cifras -> consulta.datos
            else -> null
        }

    suspend fun consultaDelDia(fecha: String): ConsultaIndicadores = try {
        val respuesta = cliente.medicion.indicadorDelDia(autorizacion, fecha)
        when {
            respuesta.code() == 401 -> ConsultaIndicadores.SesionVencida
            !respuesta.isSuccessful -> ConsultaIndicadores.SinRespuesta
            respuesta.body() == null -> ConsultaIndicadores.SinCifras
            else -> ConsultaIndicadores.Cifras(respuesta.body()!!.aIndicadores(fecha, fecha))
        }
    } catch (e: Exception) {
        ConsultaIndicadores.SinRespuesta
    }

    suspend fun consultaDelPeriodo(tipoDia: String, desde: String? = null, hasta: String? = null): ConsultaIndicadores =
        try {
            val respuesta = cliente.medicion.indicadoresDelTipo(autorizacion, tipoDia, desde, hasta)
            when {
                respuesta.code() == 401 -> ConsultaIndicadores.SesionVencida
            !respuesta.isSuccessful -> ConsultaIndicadores.SinRespuesta
                respuesta.body() == null -> ConsultaIndicadores.SinCifras
                else -> ConsultaIndicadores.Cifras(
                    respuesta.body()!!.aIndicadores(desde ?: respuesta.body()!!.desde ?: "", hasta ?: respuesta.body()!!.hasta ?: "")
                )
            }
        } catch (e: Exception) {
            ConsultaIndicadores.SinRespuesta
        }

    suspend fun medicionDelPeriodo(tipoDia: String, desde: String?, hasta: String?): MedicionPeriodo? = try {
        val respuesta = cliente.medicion.medicionDelPeriodo(autorizacion, tipoDia, desde, hasta)
        respuesta.body()?.let {
            MedicionPeriodo(
                personas = (it.personas ?: 0L).toInt(),
                bloques = it.bloques ?: 0,
                dias = it.dias ?: 0,
                sesionesValidadas = it.sesionesValidadas ?: 0
            )
        }
    } catch (e: Exception) {
        null
    }

    suspend fun sesionesDeFecha(fecha: String): List<SesionResumen>? = try {
        val respuesta = cliente.medicion.sesionesDelDia(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aResumen() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun accesosDelDia(fecha: String): List<TransitoPorAcceso>? = try {
        val respuesta = cliente.medicion.accesosDelDia(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aTransito() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun accesosDelPeriodo(tipoDia: String, desde: String? = null, hasta: String? = null): List<TransitoPorAcceso>? = try {
        val respuesta = cliente.medicion.accesosDelTipo(autorizacion, tipoDia, desde, hasta)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aTransito() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun pendientes(fecha: String): List<PendienteRemoto>? = try {
        val respuesta = cliente.medicion.pendientes(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body() else null
    } catch (e: Exception) {
        null
    }

    suspend fun reporte(fecha: String): ReporteRemoto? = try {
        val respuesta = cliente.medicion.reporte(autorizacion, fecha)
        if (respuesta.isSuccessful) respuesta.body() else null
    } catch (e: Exception) {
        null
    }

    private fun AccesoMedidoRemoto.aTransito() = TransitoPorAcceso(
        acceso = if (idAcceso == 0) "Sin repartir" else "A" + idAcceso,
        ingresos = ingresos.toInt(),

        transitoEstimado = transito?.toDouble(),
        origen = OrigenTransito.porNombre(origen)
    )

    private fun IndicadorRemoto.aIndicadores(desdePedido: String, hastaPedido: String) = IndicadoresDia(
        fecha = desde ?: desdePedido,
        tipoDia = tipoDia ?: "Habil",
        ingresos = (ingresos ?: 0L).toInt(),
        transacciones = (transacciones ?: 0L).toInt(),
        conversionBruta = conversionBruta,
        estadoDia = dia ?: "Sin información",
        transito = transito,

        flujoSinTransito = transito?.let { (ingresos ?: 0L) - it }?.takeIf { transito != null && transito!! > 0 },
        conversionSinTransito = null,
        bloquesMedidos = medidos ?: 0,
        bloquesEstimados = 0,
        bloquesSinInformacion = sinInformacion ?: 0,
        dias = maxOf(1, diasEntre(desde ?: desdePedido, hasta ?: hastaPedido)),
        desde = desde ?: desdePedido,
        hasta = hasta ?: hastaPedido
    )

    private fun diasEntre(desde: String, hasta: String): Int = try {
        val a = java.time.LocalDate.parse(desde)
        val b = java.time.LocalDate.parse(hasta)
        (java.time.temporal.ChronoUnit.DAYS.between(a, b) + 1).toInt()
    } catch (e: Exception) {
        1
    }

    suspend fun personal(): List<PersonalRendimiento>? = try {
        val respuesta = cliente.medicion.personal(autorizacion)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aRendimiento() } else null
    } catch (e: Exception) {
        null
    }

    suspend fun supervisores(): List<com.example.rinconsur.model.RendimientoSupervisor>? = try {
        val respuesta = cliente.medicion.supervisores(autorizacion)
        if (respuesta.isSuccessful) respuesta.body()?.map { it.aSupervisor() } else null
    } catch (e: Exception) {
        null
    }
}

sealed interface ConsultaIndicadores {
    data class Cifras(val datos: IndicadoresDia) : ConsultaIndicadores

    data object SinCifras : ConsultaIndicadores

    data object SinRespuesta : ConsultaIndicadores

    data object SesionVencida : ConsultaIndicadores
}
