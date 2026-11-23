package com.proyecto.tgo.network

import retrofit2.http.GET
import retrofit2.http.Query

interface ClimaApi {
    @GET("data/2.5/weather")
    suspend fun obtenerClima(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "es"
    ): ClimaResponse

    /** Pronóstico de los próximos 5 días, en bloques de 3 horas. */
    @GET("data/2.5/forecast")
    suspend fun obtenerPronostico(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "es"
    ): PronosticoResponse
}
