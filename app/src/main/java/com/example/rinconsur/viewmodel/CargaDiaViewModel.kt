package com.example.rinconsur.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.rinconsur.data.FlujoRepository
import com.example.rinconsur.data.SesionPreferencias
import com.example.rinconsur.model.CargaDia
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CargaDiaViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = FlujoRepository(application)
    private val sesion = SesionPreferencias(application)
    private val tokens = com.example.rinconsur.data.remoto.TokenPreferencias(application)
    private val direccion = com.example.rinconsur.data.remoto.DireccionServidor(application)

    private val idUsuario: Long = sesion.leer()

    private val _carga = MutableStateFlow<CargaDia?>(null)
    val carga: StateFlow<CargaDia?> = _carga.asStateFlow()

    private val _aviso = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val aviso: SharedFlow<String> = _aviso.asSharedFlow()

    init {
        traerDelServidor()
    }

    fun cargar() {
        _carga.value = repositorio.cargaDelDia()
    }

    private fun traerDelServidor() {
        val guardado = tokens.leer() ?: return
        val fecha = repositorio.fechaHoy()
        viewModelScope.launch {
            val remota = com.example.rinconsur.data.remoto.RepositorioCargaRemoto(direccion.leer(), guardado)
                .deFecha(fecha) ?: return@launch
            if (remota.bloques.isEmpty()) return@launch
            repositorio.espejarCargaDelDia(remota, idUsuario)
            _carga.value = repositorio.cargaDelDia()
        }
    }

    fun onIngresos(idBloque: Long, valor: String) =
        _carga.update { it?.conIngresos(idBloque, soloNumero(valor)) }

    fun onBoletas(idBloque: Long, valor: String) =
        _carga.update { it?.conBoletas(idBloque, soloNumero(valor)) }

    fun onDetalle(idBloque: Long, idAcceso: Long, valor: String) =
        _carga.update { it?.conDetalle(idBloque, idAcceso, soloNumero(valor)) }

    fun alternarDetalle(idBloque: Long) {
        val actual = _carga.value ?: return
        val bloque = actual.bloque(idBloque) ?: return
        if (bloque.detallado) {
            _carga.value = actual.alternarDetalle(idBloque)
            return
        }
        val total = bloque.ingresosNumero ?: run {
            _aviso.tryEmit("Escribe el total del bloque antes de repartirlo por acceso.")
            return
        }

        val primero = actual.accesos.firstOrNull() ?: return
        _carga.value = actual
            .alternarDetalle(idBloque)
            .conDetalle(idBloque, primero.id, total.toString())
    }

    fun guardar(): Boolean {
        val carga = _carga.value ?: return false
        val faltas = carga.errores
        if (faltas.isNotEmpty()) {
            _aviso.tryEmit(faltas.first())
            return false
        }
        if (!carga.puedeGuardar) {
            _aviso.tryEmit("No hay nada que guardar todavía.")
            return false
        }
        val guardado = repositorio.guardarCargaDelDia(carga, idUsuario)
        if (!guardado) {
            _aviso.tryEmit("No pudimos guardar la carga del día.")
            return false
        }
        val tokenGuardado = tokens.leer()
        if (tokenGuardado == null) {
            _aviso.tryEmit(
                "Quedó guardado en este teléfono, pero sin sesión en el servidor: " +
                    "vuelve a entrar con conexión para enviarlo."
            )
        } else {
            com.example.rinconsur.data.remoto.TrabajoDeFondo.alcance.launch {
                val enviado = com.example.rinconsur.data.remoto.RepositorioCargaRemoto(direccion.leer(), tokenGuardado)
                    .guardar(carga)
                _aviso.tryEmit(
                    if (enviado) "El día también quedó en el servidor."
                    else "Quedó en este teléfono, pero el servidor no lo recibió: revisa la conexión y vuelve a guardar."
                )
            }
        }
        cargar()
        val aparte = if (carga.bloquesAPartar > 0)
            " · " + carga.bloquesAPartar + " bloque(s) con un solo dato" else ""
        _aviso.tryEmit(
            "Día guardado: " + carga.totalIngresos + " ingresos y " + carga.totalBoletas +
                " boletas, conversión " + carga.conversionTexto + "." + aparte
        )
        return true
    }

    private fun soloNumero(valor: String): String = valor.filter { it.isDigit() }.take(5)

    override fun onCleared() {
        repositorio.cerrar()
        super.onCleared()
    }
}
