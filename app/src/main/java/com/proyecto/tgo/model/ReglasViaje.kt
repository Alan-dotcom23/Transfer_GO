package com.proyecto.tgo.model

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Reglas de negocio puras (sin Android), fáciles de probar. */
object ReglasViaje {
    /** Margen entre dos viajes seguidos (volver, esperar, cargar combustible). */
    const val MARGEN_ENTRE_VIAJES_MIN = 30L

    /** El recordatorio se programa tantos minutos antes de la hora de recogida. */
    const val RECORDATORIO_ANTES_MIN = 60L

    fun cabeEnVehiculo(viaje: Viaje, capacidad: Int): Boolean = viaje.pasajeros <= capacidad

    fun caeEnDescanso(viaje: Viaje, diasDescanso: List<LocalDate>): Boolean =
        viaje.fecha in diasDescanso

    /** Devuelve el viaje ya tomado con el que choca el horario, o null si no hay cruce. */
    fun conflictoCon(viaje: Viaje, todos: List<Viaje>): Viaje? {
        val margen = Duration.ofMinutes(MARGEN_ENTRE_VIAJES_MIN)
        return todos.firstOrNull { otro ->
            otro.id != viaje.id &&
                    otro.estado.activo &&
                    viaje.inicio < otro.finEstimado.plus(margen) &&
                    otro.inicio < viaje.finEstimado.plus(margen)
        }
    }

    fun momentoRecordatorio(viaje: Viaje): LocalDateTime =
        viaje.inicio.minusMinutes(RECORDATORIO_ANTES_MIN)
}
