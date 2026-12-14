package com.corpaliv.albalab.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

// API externa pública (mindicador.cl): valor del dólar observado en Chile. No necesita clave.
// Va en su propia instancia de Retrofit, separada de los microservicios propios (RetrofitInstance):
// otra URL base (HTTPS en internet, no 127.0.0.1) y datos que la app solo lee, nunca guarda.

data class ValorIndicador(val fecha: String, val valor: Double)

data class RespuestaIndicador(val nombre: String, val serie: List<ValorIndicador>)

interface IndicadoresApi {
    @GET("api/dolar")
    suspend fun obtenerDolar(): RespuestaIndicador
}

object ApiExternaInstance {
    private const val URL_BASE = "https://mindicador.cl/"

    val indicadoresApi: IndicadoresApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IndicadoresApi::class.java)
    }
}
