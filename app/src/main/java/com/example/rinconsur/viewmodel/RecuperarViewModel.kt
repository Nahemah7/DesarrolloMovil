package com.example.rinconsur.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.rinconsur.data.Clave
import com.example.rinconsur.data.FlujoRepository
import com.example.rinconsur.data.Rut
import com.example.rinconsur.data.mensajeDeClave
import com.example.rinconsur.data.remoto.DireccionServidor
import com.example.rinconsur.data.remoto.RepositorioRecuperacionRemoto
import com.example.rinconsur.data.remoto.TokenPreferencias
import com.example.rinconsur.data.remoto.TrabajoDeFondo
import com.example.rinconsur.model.Colaborador
import com.example.rinconsur.model.PasoRecuperar
import com.example.rinconsur.model.RecuperarUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecuperarViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = FlujoRepository(application)
    private val tokens = TokenPreferencias(application)
    private val direccion = DireccionServidor(application)

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    private var persona: Colaborador? = null
    private var remoto = false
    private var pares: List<Pair<Long, String>> = emptyList()

    fun onRutCambia(valor: String) {
        _uiState.update { it.copy(rut = valor, errorRut = null, errorGeneral = null) }
    }

    fun buscar(): Boolean {
        val escrito = _uiState.value.rut
        val problema = Rut.validar(escrito)
        if (problema != null) {
            _uiState.update { it.copy(errorRut = problema, errorGeneral = null) }
            return false
        }
        val rut = Rut.formatear(escrito)
        val encontrado = repositorio.colaboradorPorRut(rut)
        val cantidad = encontrado?.let { repositorio.preguntasDe(it.id).size } ?: 0
        persona = encontrado
        if (encontrado == null || cantidad == 0) {
            consultarAlServicio(rut, encontrado != null)
            return true
        }
        remoto = false
        _uiState.update {
            it.copy(
                paso = PasoRecuperar.PREGUNTAS,
                catalogo = repositorio.preguntas(),
                elegidas = List(cantidad) { -1 },
                respuestas = List(cantidad) { "" },
                errorGeneral = null,
                consultando = false
            )
        }
        return true
    }

    private fun consultarAlServicio(rut: String, existeLocal: Boolean) {
        _uiState.update { it.copy(consultando = true, errorGeneral = null, errorRut = null) }
        val guardado = tokens.leer()
        TrabajoDeFondo.alcance.launch {
            val ids = RepositorioRecuperacionRemoto(direccion.leer(), guardado).preguntas(rut)
            val catalogo = repositorio.preguntas()
            val posiciones = ids.orEmpty().mapNotNull { id ->
                catalogo.indexOfFirst { it.id == id }.takeIf { it >= 0 }
            }
            when {
                posiciones.isEmpty() -> _uiState.update {
                    it.copy(
                        consultando = false,
                        errorGeneral = if (existeLocal) {
                            "Tu cuenta todavía no tiene preguntas de seguridad. Pídele a tu supervisor que las registre."
                        } else {
                            "No pudimos validar tus datos. Revisa el RUT o consulta con tu supervisor."
                        }
                    )
                }
                else -> {
                    remoto = true
                    _uiState.update {
                        it.copy(
                            paso = PasoRecuperar.PREGUNTAS,
                            catalogo = catalogo,
                            elegidas = List(posiciones.size) { -1 },
                            respuestas = List(posiciones.size) { "" },
                            consultando = false,
                            errorGeneral = null
                        )
                    }
                }
            }
        }
    }

    fun onPreguntaElegida(indice: Int, posicion: Int) {
        _uiState.update {
            val nuevas = it.elegidas.toMutableList()
            if (indice in nuevas.indices) nuevas[indice] = posicion
            it.copy(elegidas = nuevas, errorRespuestas = null, errorGeneral = null)
        }
    }

    fun onRespuestaCambia(indice: Int, valor: String) {
        _uiState.update {
            val nuevas = it.respuestas.toMutableList()
            if (indice in nuevas.indices) nuevas[indice] = valor
            it.copy(respuestas = nuevas, errorRespuestas = null, errorGeneral = null)
        }
    }

    fun verificar(): Boolean {
        val estado = _uiState.value
        if (estado.elegidas.any { it !in estado.catalogo.indices }) {
            _uiState.update { it.copy(errorRespuestas = "Elige tu pregunta de seguridad.") }
            return false
        }
        if (estado.elegidas.toSet().size != estado.elegidas.size) {
            _uiState.update { it.copy(errorRespuestas = "Elige preguntas distintas.") }
            return false
        }
        if (estado.respuestas.any { it.isBlank() }) {
            _uiState.update { it.copy(errorRespuestas = "Responde tu pregunta.") }
            return false
        }
        pares = estado.elegidas.mapIndexed { i, posicion -> estado.catalogo[posicion].id to estado.respuestas[i] }
        val local = persona
        if (remoto || local == null) {
            _uiState.update { it.copy(paso = PasoRecuperar.CLAVE, errorRespuestas = null) }
            return true
        }
        if (!repositorio.verificarRespuestas(local.id, local.rut, pares)) {
            _uiState.update {
                it.copy(errorRespuestas = "La pregunta o la respuesta no coinciden. Revísalas.")
            }
            return false
        }
        _uiState.update { it.copy(paso = PasoRecuperar.CLAVE, errorRespuestas = null) }
        return true
    }

    fun onClaveCambia(valor: String) {
        _uiState.update { it.copy(clave = valor, errorClave = null) }
    }

    fun onRepetirCambia(valor: String) {
        _uiState.update { it.copy(repetir = valor, errorRepetir = null) }
    }

    fun onAlternarClave() {
        _uiState.update { it.copy(claveVisible = !it.claveVisible) }
    }

    fun cambiar(): Boolean {
        val estado = _uiState.value
        mensajeDeClave(estado.clave)?.let {
            _uiState.update { s -> s.copy(errorClave = it) }
            return false
        }
        if (estado.clave != estado.repetir) {
            _uiState.update { it.copy(errorRepetir = "Las dos claves no coinciden.") }
            return false
        }
        val local = persona
        if (!remoto && local != null) {
            repositorio.cambiarClave(local.id, Clave.hash(local.rut, estado.clave))
            _uiState.update { it.copy(paso = PasoRecuperar.LISTO, errorClave = null, errorRepetir = null) }
            return true
        }
        val rut = Rut.formatear(estado.rut)
        _uiState.update { it.copy(errorClave = null, errorRepetir = null, consultando = true) }
        val guardado = tokens.leer()
        TrabajoDeFondo.alcance.launch {
            val codigo = RepositorioRecuperacionRemoto(direccion.leer(), guardado)
                .recuperar(rut, pares, estado.clave)
            when (codigo) {
                200 -> {
                    local?.let { repositorio.cambiarClave(it.id, Clave.hash(it.rut, estado.clave)) }
                    _uiState.update { it.copy(paso = PasoRecuperar.LISTO, consultando = false) }
                }
                401, 403 -> _uiState.update {
                    it.copy(
                        paso = PasoRecuperar.PREGUNTAS,
                        consultando = false,
                        errorRespuestas = "La pregunta o la respuesta no coinciden. Revísalas."
                    )
                }
                else -> _uiState.update {
                    it.copy(
                        consultando = false,
                        errorGeneral = "No pudimos validar con el servicio. Revisa tu conexión e inténtalo de nuevo."
                    )
                }
            }
        }
        return true
    }

    fun volver(): Boolean = when (_uiState.value.paso) {
        PasoRecuperar.RUT -> false
        PasoRecuperar.PREGUNTAS -> { _uiState.update { it.copy(paso = PasoRecuperar.RUT) }; true }
        PasoRecuperar.CLAVE -> { _uiState.update { it.copy(paso = PasoRecuperar.PREGUNTAS) }; true }
        PasoRecuperar.LISTO -> true
    }

    override fun onCleared() {
        repositorio.cerrar()
        super.onCleared()
    }
}
