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
    val finReal: LocalDateTime? = null,
    // Extensiones de dominio para Proyecto Lince
    val tipoServicio: TipoServicio = TipoServicio.TR,
    val recursoAsignado: String? = null,
    val guiaAsignado: String? = null,
    val idiomas: List<String> = listOf("Español"),
    val listaPasajeros: List<Pasajero> = emptyList(),
    val radioPermitidoMetros: Double = 250.0,
    val infoVuelo: InfoVuelo? = null,
    val estadoCheckInGps: EstadoCheckInGps = EstadoCheckInGps.NO_REGISTRADO,
    val distanciaCheckInMetros: Double? = null,
    val motivoRechazo: String? = null,
    val bitacoras: List<BitacoraRegistro> = emptyList(),
    val historial: List<EventoHistorial> = emptyList(),
    val pendienteSincronizacion: Boolean = false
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

    val cantidadPasajerosReal: Int
        get() = if (listaPasajeros.isNotEmpty()) listaPasajeros.size else pasajeros

    val idiomasConsolidados: List<String>
        get() = (idiomas + listaPasajeros.flatMap { it.idiomas })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf("Español") }

    val esTrasladoAeropuerto: Boolean
        get() = infoVuelo != null ||
                origen.nombre.contains("Aeropuerto", ignoreCase = true) ||
                destino.nombre.contains("Aeropuerto", ignoreCase = true)
}