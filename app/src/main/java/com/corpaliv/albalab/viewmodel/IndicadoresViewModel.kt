package com.corpaliv.albalab.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.corpaliv.albalab.data.model.UiState
import com.corpaliv.albalab.repository.IndicadoresRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.roundToInt

class IndicadoresViewModel(private val repo: IndicadoresRepository = IndicadoresRepository()) : ViewModel() {

    // Valor del dólar en pesos. Se consulta una vez al abrir la app (cambia una vez al día):
    // no usa el sondeo de 3 s de los microservicios propios.
    private val _dolar = MutableStateFlow<UiState<Double>>(UiState.Cargando)
    val dolar: StateFlow<UiState<Double>> = _dolar

    init {
        cargar()
    }

    fun cargar() {
        _dolar.value = UiState.Cargando
        viewModelScope.launch {
            _dolar.value = try {
                UiState.Exito(repo.obtenerDolar())
            } catch (e: IOException) {
                UiState.Error("No se pudo consultar el dólar (sin conexión a internet).")
            } catch (e: HttpException) {
                UiState.Error("El servicio del dólar respondió con un error (${e.code()}).")
            } catch (e: IllegalStateException) {
                UiState.Error("El servicio del dólar no entregó datos.")
            }
        }
    }
}

/** Convierte un precio en pesos a dólares con 2 decimales, por ejemplo 4500 y 1029.09 dan "4.37". */
fun precioEnDolares(precioPesos: Int, valorDolar: Double): String {
    val centavos = (precioPesos / valorDolar * 100).roundToInt()
    return "%d.%02d".format(centavos / 100, centavos % 100)
}
