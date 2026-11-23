package com.proyecto.tgo.repository

import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.Lugares
import com.proyecto.tgo.model.Viaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Repositorio en memoria con datos de ejemplo.
 * Cuando se conecte la BD solo hay que cambiar esta clase: el resto de la app
 * consume el flujo `viajes` y no sabe de dónde vienen los datos.
 */
open class ViajeRepository {

    private val _viajes = MutableStateFlow(datosDeEjemplo())
    val viajes: StateFlow<List<Viaje>> = _viajes.asStateFlow()

    fun obtener(id: String): Viaje? = _viajes.value.firstOrNull { it.id == id }

    fun actualizar(id: String, cambio: (Viaje) -> Viaje) {
        _viajes.update { lista -> lista.map { if (it.id == id) cambio(it) else it } }
    }

    private fun datosDeEjemplo(): List<Viaje> {
        // Los viajes de hoy se calculan respecto a la hora actual para que la demo siempre tenga sentido
        val base = LocalDateTime.now().plusHours(2).withMinute(0).withSecond(0).withNano(0)
        val hoy = LocalDate.now()

        fun enDias(dias: Long, h: Int, m: Int = 0): Pair<LocalDate, LocalTime> =
            hoy.plusDays(dias) to LocalTime.of(h, m)

        fun viaje(
            id: String, cliente: String, tel: String,
            cuando: Pair<LocalDate, LocalTime>,
            origen: com.proyecto.tgo.model.Lugar, destino: com.proyecto.tgo.model.Lugar,
            pax: Int, tarifa: Int, duracion: Int,
            obs: String? = null, estado: EstadoViaje = EstadoViaje.DISPONIBLE,
            salida: LocalDateTime? = null, llegada: LocalDateTime? = null, fin: LocalDateTime? = null
        ) = Viaje(
            id = id, cliente = cliente, telefono = tel,
            fecha = cuando.first, hora = cuando.second,
            origen = origen, destino = destino,
            pasajeros = pax, tarifaCLP = tarifa, duracionMin = duracion,
            observacion = obs, estado = estado,
            salidaReal = salida, llegadaPuntoReal = llegada, finReal = fin
        )

        // Finalizados (alimentan el reporte)
        fun finalizado(
            id: String, cliente: String, diasAtras: Long, h: Int, m: Int,
            origen: com.proyecto.tgo.model.Lugar, destino: com.proyecto.tgo.model.Lugar,
            pax: Int, duracion: Int, minutosTarde: Long, minutosExtra: Long
        ): Viaje {
            val fecha = hoy.minusDays(diasAtras)
            val pickup = LocalDateTime.of(fecha, LocalTime.of(h, m))
            val llegada = pickup.plusMinutes(minutosTarde)
            return viaje(
                id, cliente, "+56 9 5555 0000", fecha to LocalTime.of(h, m),
                origen, destino, pax, 30000, duracion,
                estado = EstadoViaje.FINALIZADO,
                salida = pickup.minusMinutes(25),
                llegada = llegada,
                fin = llegada.plusMinutes(duracion + minutosExtra)
            )
        }

        return listOf(
            // Ya aceptados por el conductor
            viaje(
                "VJ-101", "María González", "+56 9 8765 4321",
                base.toLocalDate() to base.toLocalTime(),
                Lugares.Tepual, Lugares.HotelLago, 3, 25000, 45,
                "Llegan en el vuelo de Santiago", EstadoViaje.ACEPTADO
            ),
            viaje(
                "VJ-102", "Empresa Salmones Sur", "+56 9 9988 7766",
                base.plusHours(5).toLocalDate() to base.plusHours(5).toLocalTime(),
                Lugares.PuertoMonttCentro, Lugares.Tepual, 6, 22000, 30,
                estado = EstadoViaje.ACEPTADO
            ),
            // Disponibles: este se cruza con VJ-101 (para ver el bloqueo por horario)
            viaje(
                "VJ-103", "Carlos Silva", "+56 9 1122 3344",
                base.plusMinutes(30).toLocalDate() to base.plusMinutes(30).toLocalTime(),
                Lugares.TerminalBuses, Lugares.PuertoVaras, 2, 18000, 50
            ),
            viaje(
                "VJ-104", "Hotel Muelle de las Almas", "+56 9 4455 6677",
                enDias(1, 8, 30), Lugares.Castro, Lugares.Cucao, 4, 45000, 50,
                "Pasajeros requieren silla de bebé"
            ),
            viaje(
                "VJ-105", "Ana Torres", "+56 9 3322 1100",
                enDias(1, 15, 0), Lugares.Tepual, Lugares.Frutillar, 5, 35000, 50
            ),
            viaje(
                "VJ-106", "Grupo Ski Chile", "+56 9 7788 9900",
                enDias(2, 7, 0), Lugares.Tepual, Lugares.Antillanca, 6, 90000, 150,
                "Llevan equipo de ski"
            ),
            viaje(
                "VJ-107", "Tour Saltos del Petrohué", "+56 9 6677 8899",
                enDias(3, 9, 0), Lugares.PuertoVaras, Lugares.Petrohue, 8, 60000, 75
            ),
            // Excede la capacidad de un vehículo de 10 pasajeros: queda oculto en la bolsa
            viaje(
                "VJ-108", "Colegio San Javier", "+56 9 2211 0099",
                enDias(4, 8, 0), Lugares.PuertoMonttCentro, Lugares.Petrohue, 14, 110000, 90
            ),
            viaje(
                "VJ-109", "Pedro Rojas", "+56 9 1010 2020",
                enDias(6, 18, 30), Lugares.Frutillar, Lugares.Tepual, 3, 35000, 50
            ),
            // Finalizados
            finalizado("VJ-090", "Hotel Cabaña del Lago", 1, 10, 0, Lugares.Tepual, Lugares.HotelLago, 4, 45, -5, 0),
            finalizado("VJ-091", "Laura Méndez", 2, 14, 30, Lugares.PuertoVaras, Lugares.Frutillar, 2, 40, 8, 5),
            finalizado("VJ-092", "Tour Petrohué", 3, 9, 0, Lugares.PuertoVaras, Lugares.Petrohue, 9, 75, -10, 10),
            finalizado("VJ-093", "Empresa Salmones Sur", 5, 7, 15, Lugares.Tepual, Lugares.PuertoMonttCentro, 5, 25, 0, 0),
            finalizado("VJ-094", "Grupo Ski Chile", 9, 6, 30, Lugares.Tepual, Lugares.Antillanca, 7, 150, -3, 20)
        )
    }
}
