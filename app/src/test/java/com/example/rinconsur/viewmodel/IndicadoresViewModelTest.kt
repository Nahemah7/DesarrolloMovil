package com.example.rinconsur.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.rinconsur.model.TipoPeriodo
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IndicadoresViewModelTest {

    private lateinit var vm: IndicadoresViewModel

    @Before
    fun preparar() {
        val application: Application = ApplicationProvider.getApplicationContext()
        vm = IndicadoresViewModel(application)
    }

    @Test
    fun onPeriodo_enHabiles_muestraElTipoDeDiaHabil() {
        vm.onPeriodo(TipoPeriodo.HABILES)

        assertEquals("Habil", vm.uiState.value.tipoDia)
    }

    @Test
    fun onSemanaAnterior_retrocedeUnaSemana() {
        vm.onPeriodo(TipoPeriodo.HABILES)
        val antes = vm.uiState.value.semana!!

        vm.onSemanaAnterior()

        val despues = vm.uiState.value.semana!!
        assertEquals(java.time.LocalDate.parse(antes.desde).minusDays(7).toString(), despues.desde)
    }

    @Test
    fun onSemana_conUnaFechaSaltaASuSemana() {
        vm.onSemana(java.time.LocalDate.of(2026, 10, 24))

        val semana = vm.uiState.value.semana!!
        assertEquals("2026-10-19", semana.desde)
        assertEquals("2026-10-25", semana.hasta)
    }

    @Test
    fun onTodasLasSemanas_quitaElFiltroDeSemana() {
        vm.onPeriodo(TipoPeriodo.HABILES)
        vm.onTodasLasSemanas()

        assertEquals(null, vm.uiState.value.semana)
    }
}
