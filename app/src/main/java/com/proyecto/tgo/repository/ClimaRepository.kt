package com.proyecto.tgo.repository

import com.proyecto.tgo.BuildConfig
import com.proyecto.tgo.model.Lugar
import com.proyecto.tgo.network.PronosticoItem
import com.proyecto.tgo.network.RetrofitClient
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

/** Clima de un punto de la ruta a la hora del viaje. */
data class ClimaPunto(
    val temperatura: Int,
    val descripcion: String,
    val emoji: String,
    /** true = pronóstico para la hora del viaje; false = clima actual (el viaje está muy lejos). */
    val esPronostico: Boolean
)

/**
 * Obtiene el clima de cada punto de la ruta a la hora del viaje.
 * Guarda el pronóstico en memoria 15 minutos para no repetir llamadas.
 */
object ClimaRepository {
    private const val VIGENCIA_MS = 15 * 60 * 1000L
    private const val TOLERANCIA_SEG = 3 * 3600L // el pronóstico viene cada 3 horas

    private data class Entrada(val items: List<PronosticoItem>, val guardadoEn: Long)

    private val cache = mutableMapOf<String, Entrada>()

    val tieneApiKey: Boolean get() = BuildConfig.OPENWEATHER_API_KEY.isNotBlank()

    /** Devuelve null si no hay API key o falla la red. */
    suspend fun climaEn(lugar: Lugar, momento: LocalDateTime): ClimaPunto? {
        if (!tieneApiKey) return null
        return try {
            val objetivo = momento.atZone(ZoneId.systemDefault()).toEpochSecond()
            val pronostico = pronosticoDe(lugar)
            val cercano = pronostico.minByOrNull { abs(it.dt - objetivo) }

            if (cercano != null && abs(cercano.dt - objetivo) <= TOLERANCIA_SEG) {
                cercano.aPunto(esPronostico = true)
            } else {
                // Viaje fuera de los 5 días del pronóstico: se muestra el clima actual
                val actual = RetrofitClient.apiService.obtenerClima(
                    lugar.lat, lugar.lon, BuildConfig.OPENWEATHER_API_KEY
                )
                val w = actual.weather.firstOrNull()
                ClimaPunto(
                    temperatura = actual.main.temp.toInt(),
                    descripcion = w?.description.orEmpty(),
                    emoji = emojiDe(w?.icon),
                    esPronostico = false
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun pronosticoDe(lugar: Lugar): List<PronosticoItem> {
        val clave = "${"%.2f".format(lugar.lat)},${"%.2f".format(lugar.lon)}"
        val ahora = System.currentTimeMillis()
        cache[clave]?.let { if (ahora - it.guardadoEn < VIGENCIA_MS) return it.items }

        val items = RetrofitClient.apiService
            .obtenerPronostico(lugar.lat, lugar.lon, BuildConfig.OPENWEATHER_API_KEY)
            .lista
        cache[clave] = Entrada(items, ahora)
        return items
    }

    private fun PronosticoItem.aPunto(esPronostico: Boolean): ClimaPunto {
        val w = weather.firstOrNull()
        return ClimaPunto(
            temperatura = main.temp.toInt(),
            descripcion = w?.description.orEmpty(),
            emoji = emojiDe(w?.icon),
            esPronostico = esPronostico
        )
    }

    /** Convierte el código de ícono de OpenWeather (ej. "13d") en un emoji. */
    private fun emojiDe(icono: String?): String = when (icono?.take(2)) {
        "01" -> "☀️"
        "02" -> "⛅"
        "03", "04" -> "☁️"
        "09", "10" -> "🌧️"
        "11" -> "⛈️"
        "13" -> "❄️"
        "50" -> "🌫️"
        else -> "🌡️"
    }
}
