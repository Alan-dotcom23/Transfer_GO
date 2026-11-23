package com.proyecto.tgo.network

import com.google.gson.annotations.SerializedName

/** Clima actual (endpoint /weather). */
data class ClimaResponse(
    @SerializedName("weather") val weather: List<Weather>,
    @SerializedName("main") val main: Main
)

/** Pronóstico cada 3 horas para 5 días (endpoint /forecast). */
data class PronosticoResponse(
    @SerializedName("list") val lista: List<PronosticoItem>
)

data class PronosticoItem(
    /** Momento del pronóstico en segundos epoch (UTC). */
    @SerializedName("dt") val dt: Long,
    @SerializedName("weather") val weather: List<Weather>,
    @SerializedName("main") val main: Main
)

data class Weather(
    @SerializedName("description") val description: String,
    @SerializedName("icon") val icon: String
)

data class Main(
    @SerializedName("temp") val temp: Double
)
