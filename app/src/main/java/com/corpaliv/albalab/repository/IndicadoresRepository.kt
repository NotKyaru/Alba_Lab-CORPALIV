package com.corpaliv.albalab.repository

import com.corpaliv.albalab.data.remote.ApiExternaInstance
import com.corpaliv.albalab.data.remote.IndicadoresApi

class IndicadoresRepository(private val api: IndicadoresApi = ApiExternaInstance.indicadoresApi) {

    /** Valor más reciente del dólar en pesos chilenos. La serie viene ordenada de más nueva a más antigua. */
    suspend fun obtenerDolar(): Double =
        api.obtenerDolar().serie.firstOrNull()?.valor
            ?: throw IllegalStateException("La API no devolvió valores del dólar.")
}
