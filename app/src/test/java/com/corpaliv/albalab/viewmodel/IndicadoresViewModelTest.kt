package com.corpaliv.albalab.viewmodel

import com.corpaliv.albalab.data.model.UiState
import com.corpaliv.albalab.data.remote.IndicadoresApi
import com.corpaliv.albalab.data.remote.RespuestaIndicador
import com.corpaliv.albalab.data.remote.ValorIndicador
import com.corpaliv.albalab.repository.IndicadoresRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class IndicadoresViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    beforeTest { Dispatchers.setMain(dispatcher) }
    afterTest { Dispatchers.resetMain() }

    "muestra el valor del dólar que entrega la API externa" {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtenerDolar() } returns 1029.09

        val vm = IndicadoresViewModel(repo)
        vm.dolar.value shouldBe UiState.Cargando
        dispatcher.scheduler.runCurrent()

        vm.dolar.value shouldBe UiState.Exito(1029.09)
    }

    "sin internet muestra un error y no se cae" {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtenerDolar() } throws IOException("sin red")

        val vm = IndicadoresViewModel(repo)
        dispatcher.scheduler.runCurrent()

        vm.dolar.value.shouldBeInstanceOf<UiState.Error>().mensaje shouldContain "sin conexión"
    }

    "si la API responde con error muestra el código" {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtenerDolar() } throws errorHttp(503)

        val vm = IndicadoresViewModel(repo)
        dispatcher.scheduler.runCurrent()

        vm.dolar.value.shouldBeInstanceOf<UiState.Error>().mensaje shouldContain "503"
    }

    "cargar() reintenta y se recupera" {
        val repo = mockk<IndicadoresRepository>()
        coEvery { repo.obtenerDolar() } throws IOException("sin red") andThen 1000.0

        val vm = IndicadoresViewModel(repo)
        dispatcher.scheduler.runCurrent()
        vm.cargar()
        dispatcher.scheduler.runCurrent()

        vm.dolar.value shouldBe UiState.Exito(1000.0)
    }

    "convierte pesos a dólares con dos decimales" {
        precioEnDolares(4500, 1029.09) shouldBe "4.37"
        precioEnDolares(1000, 1000.0) shouldBe "1.00"
        precioEnDolares(0, 950.0) shouldBe "0.00"
    }

    "el repositorio toma el valor más reciente de la serie" {
        val api = mockk<IndicadoresApi>()
        coEvery { api.obtenerDolar() } returns RespuestaIndicador(
            "Dólar observado",
            listOf(ValorIndicador("2026-12-11", 1029.09), ValorIndicador("2026-12-10", 1024.18))
        )

        IndicadoresRepository(api).obtenerDolar() shouldBe 1029.09
    }

    "el repositorio avisa si la serie viene vacía" {
        val api = mockk<IndicadoresApi>()
        coEvery { api.obtenerDolar() } returns RespuestaIndicador("Dólar observado", emptyList())

        shouldThrow<IllegalStateException> { IndicadoresRepository(api).obtenerDolar() }
    }
})
