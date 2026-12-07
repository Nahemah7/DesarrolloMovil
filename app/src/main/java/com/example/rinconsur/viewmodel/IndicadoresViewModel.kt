package com.example.rinconsur.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.rinconsur.data.FlujoRepository
import com.example.rinconsur.model.IndicadoresUiState
import com.example.rinconsur.model.MedicionPeriodo
import com.example.rinconsur.model.SesionResumen
import com.example.rinconsur.model.EstadoSesion
import com.example.rinconsur.model.SemanaIndicadores
import com.example.rinconsur.model.TipoPeriodo
import com.example.rinconsur.data.remoto.ConsultaIndicadores
import com.example.rinconsur.data.remoto.DireccionServidor
import com.example.rinconsur.data.remoto.RepositorioIndicadoresRemoto
import com.example.rinconsur.data.remoto.TokenPreferencias
import com.example.rinconsur.data.remoto.TrabajoDeFondo
import com.example.rinconsur.model.FuenteDatos
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IndicadoresViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = FlujoRepository(application)
    private val tokens = TokenPreferencias(application)
    private val direccion = DireccionServidor(application)

    private val hoy = repositorio.fechaHoy()
    private val semanaActual = SemanaIndicadores.de(java.time.LocalDate.parse(hoy))

    private val _uiState = MutableStateFlow(estadoDe(TipoPeriodo.HOY, null))
    val uiState: StateFlow<IndicadoresUiState> = _uiState.asStateFlow()

    init {
        sincronizar()
    }

    fun onPeriodo(periodo: TipoPeriodo) {
        val semana = when {
            periodo == TipoPeriodo.HOY -> null
            _uiState.value.semana == null -> semanaActual
            else -> _uiState.value.semana
        }
        _uiState.value = estadoDe(periodo, semana)
        sincronizar()
    }

    fun onSemana(fecha: java.time.LocalDate) {
        _uiState.value = estadoDe(periodoDeSemana(_uiState.value.periodo), SemanaIndicadores.de(fecha))
        sincronizar()
    }

    fun onTodasLasSemanas() {
        _uiState.value = estadoDe(periodoDeSemana(_uiState.value.periodo), null)
        sincronizar()
    }

    private fun sincronizar() {
        val token = tokens.leer()
        if (token == null) {
            _uiState.value = _uiState.value.copy(fuente = FuenteDatos.SIN_SESION, deEjemplo = true)
            return
        }
        TrabajoDeFondo.alcance.launch {
            val s = _uiState.value
            val remoto = RepositorioIndicadoresRemoto(direccion.leer(), token)
            val tipo = s.periodo.tipoDiaBd
            val semana = s.semanaElegida
            val consulta = if (tipo == null) {
                remoto.consultaDelDia(s.fecha)
            } else {
                remoto.consultaDelPeriodo(tipo, semana?.desde, semana?.hasta)
            }

            val accesos = if (tipo == null) {
                remoto.accesosDelDia(s.fecha)
            } else {
                remoto.accesosDelPeriodo(tipo, semana?.desde, semana?.hasta)
            }

            val medicionRemota = if (tipo == null) {
                remoto.sesionesDeFecha(s.fecha)?.let { medicionDe(it) }
            } else {
                remoto.medicionDelPeriodo(tipo, semana?.desde, semana?.hasta)
            }

            when (consulta) {
                is ConsultaIndicadores.Cifras -> {
                    val cifras = consulta.datos
                    val medicion = medicionRemota ?: if (tipo == null) {
                        repositorio.medicionDeFecha(cifras.desde)
                    } else {
                        repositorio.medicionDeTipo(tipo, cifras.desde, cifras.hasta)
                    }
                    _uiState.value = _uiState.value.copy(
                        indicadores = cifras,
                        medicion = medicion,
                        porAcceso = accesos?.takeIf { it.isNotEmpty() } ?: _uiState.value.porAcceso,
                        fuente = FuenteDatos.EN_LINEA,
                        deEjemplo = false
                    )
                }

                ConsultaIndicadores.SinCifras -> {
                    _uiState.value = _uiState.value.copy(
                        indicadores = null,
                        medicion = medicionRemota ?: _uiState.value.medicion,
                        fuente = FuenteDatos.EN_LINEA,
                        deEjemplo = false
                    )
                }

                ConsultaIndicadores.SesionVencida -> {
                    _uiState.value = _uiState.value.copy(fuente = FuenteDatos.SIN_SESION, deEjemplo = true)
                }

                ConsultaIndicadores.SinRespuesta -> {
                    _uiState.value = _uiState.value.copy(fuente = FuenteDatos.SIN_RESPUESTA)
                }
            }
        }
    }

    fun onSemanaAnterior() {
        val s = _uiState.value
        val base = s.semana ?: semanaActual
        _uiState.value = estadoDe(periodoDeSemana(s.periodo), base.anterior())
        sincronizar()
    }

    fun onSemanaSiguiente() {
        val s = _uiState.value
        val base = s.semana ?: return
        if (!s.puedeAvanzarSemana) return
        _uiState.value = estadoDe(periodoDeSemana(s.periodo), base.siguiente())
        sincronizar()
    }

    fun recargar() {
        _uiState.value = estadoDe(_uiState.value.periodo, _uiState.value.semana)
        sincronizar()
    }

    private fun periodoDeSemana(periodo: TipoPeriodo): TipoPeriodo =
        if (periodo == TipoPeriodo.HOY) TipoPeriodo.HABILES else periodo

    private fun medicionDe(sesiones: List<SesionResumen>): MedicionPeriodo {
        val validas = sesiones.filter { it.estado == EstadoSesion.VALIDADA }
        return MedicionPeriodo(
            personas = validas.sumOf { it.registrosValidos },
            bloques = validas.map { it.idBloque }.filter { it > 0 }.distinct().size,
            dias = validas.map { it.fecha }.distinct().size,
            sesionesValidadas = validas.size
        )
    }

    private fun estadoDe(periodo: TipoPeriodo, semana: SemanaIndicadores?): IndicadoresUiState {
        val bloquesDelDia = repositorio.bloques().size
        val tipo = periodo.tipoDiaBd
        if (tipo == null) {
            return IndicadoresUiState(
                indicadores = repositorio.indicadoresDeFecha(hoy),
                porAcceso = repositorio.transitoPorAcceso(hoy),
                periodo = periodo,
                fecha = hoy,
                sesionesHoy = repositorio.sesionesDeFecha(hoy),
                hayDatosEnHabiles = repositorio.indicadoresDeTipoDia(TipoPeriodo.HABILES.tipoDiaBd!!) != null,
                semana = null,
                deEjemplo = repositorio.datosDeEjemplo(),
                medicion = repositorio.medicionDeFecha(hoy),
                bloquesDelDia = bloquesDelDia
            )
        }
        return IndicadoresUiState(
            indicadores = repositorio.indicadoresDeTipoDia(tipo, semana?.desde, semana?.hasta),
            porAcceso = repositorio.transitoPorAccesoDeTipo(tipo, semana?.desde, semana?.hasta),
            periodo = periodo,
            tipoDia = tipo,
            fecha = hoy,
            sesionesHoy = repositorio.sesionesDeFecha(hoy),
            hayDatosEnHabiles = repositorio.indicadoresDeTipoDia(TipoPeriodo.HABILES.tipoDiaBd!!) != null,
            semana = semana,
            puedeAvanzarSemana = semana != null && semana.hasta < semanaActual.hasta,
            deEjemplo = repositorio.datosDeEjemplo(),
            medicion = repositorio.medicionDeTipo(tipo, semana?.desde, semana?.hasta),
            bloquesDelDia = bloquesDelDia
        )
    }

    override fun onCleared() {
        repositorio.cerrar()
        super.onCleared()
    }
}
