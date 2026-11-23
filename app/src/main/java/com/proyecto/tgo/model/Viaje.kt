package com.proyecto.tgo.model

import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/** Único modelo de viaje de la app (reemplaza a ServicioTuristico y ServicioItem). */
data class Viaje(
    val id: String,
    val cliente: String,
    val telefono: String,
    val fecha: LocalDate,
    val hora: LocalTime,
    val origen: Lugar,
    val destino: Lugar,
    val pasajeros: Int,
    val tarifaCLP: Int,
    /** Duración estimada del traslado, sirve para detectar viajes que se cruzan. */
    val duracionMin: Int,
    val observacion: String? = null,
    val estado: EstadoViaje = EstadoViaje.DISPONIBLE,
    // Horas reales registradas al avanzar el estado (alimentan el reporte)
    val salidaReal: LocalDateTime? = null,
    val llegadaPuntoReal: LocalDateTime? = null,
    val finReal: LocalDateTime? = null
) {
    val inicio: LocalDateTime get() = LocalDateTime.of(fecha, hora)
    val finEstimado: LocalDateTime get() = inicio.plusMinutes(duracionMin.toLong())

    val tarifaFormateada: String
        get() = NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(tarifaCLP)

    /** Hacia dónde debe navegar el conductor: al cliente primero, al destino cuando ya va a bordo. */
    val lugarDeNavegacion: Lugar
        get() = if (estado == EstadoViaje.A_BORDO) destino else origen

    /** Tiempo real desde que salió hasta que finalizó. */
    val duracionReal: Duration?
        get() = if (salidaReal != null && finReal != null) Duration.between(salidaReal, finReal) else null

    /** Llegó al punto de recogida a la hora pactada o antes. */
    val fuePuntual: Boolean?
        get() = llegadaPuntoReal?.let { !it.isAfter(inicio) }
}
