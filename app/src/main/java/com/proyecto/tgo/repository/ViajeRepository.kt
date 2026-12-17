package com.proyecto.tgo.repository

import com.proyecto.tgo.data.local.GsonProvider
import com.proyecto.tgo.data.local.LinceDao
import com.proyecto.tgo.data.local.OperacionPendienteEntity
import com.proyecto.tgo.data.local.ViajeEntity
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.InfoVuelo
import com.proyecto.tgo.model.Lugar
import com.proyecto.tgo.model.Lugares
import com.proyecto.tgo.model.Pasajero
import com.proyecto.tgo.model.TipoServicio
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.network.ActualizacionEstadoDto
import com.proyecto.tgo.network.LinceApi
import com.proyecto.tgo.network.LinceRetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

open class ViajeRepository(
    private val dao: LinceDao,
    private val api: LinceApi = LinceRetrofitClient.api
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = GsonProvider.gson

    val viajes: StateFlow<List<Viaje>> = dao.observarViajes()
        .map { lista -> lista.map { gson.fromJson(it.payloadJson, Viaje::class.java) } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val operacionesPendientes: Flow<List<OperacionPendienteEntity>> = dao.observarPendientes()

    init {
        scope.launch {
            if (dao.contarViajes() == 0) {
                val iniciales = datosDeEjemplo().map { viaje ->
                    ViajeEntity(
                        id = viaje.id,
                        payloadJson = gson.toJson(viaje),
                        pendienteSincronizacion = false
                    )
                }
                dao.guardarViajes(iniciales)
            }
        }
    }

    fun obtener(id: String): Viaje? = viajes.value.firstOrNull { it.id == id }

    suspend fun actualizar(
        id: String,
        hayConexion: Boolean,
        tipoOperacion: String,
        detalleOperacion: String,
        cambio: (Viaje) -> Viaje
    ) {
        val actual = obtener(id) ?: return
        val actualizado = cambio(actual).copy(pendienteSincronizacion = !hayConexion)

        dao.guardarViaje(
            ViajeEntity(
                id = actualizado.id,
                payloadJson = gson.toJson(actualizado),
                pendienteSincronizacion = !hayConexion
            )
        )

        if (!hayConexion) {
            dao.encolarOperacion(
                OperacionPendienteEntity(
                    viajeId = id,
                    tipoOperacion = tipoOperacion,
                    detalle = detalleOperacion,
                    fechaHoraIso = LocalDateTime.now().toString()
                )
            )
        } else {
            // Intento de sincronización con API académica sin bloquear si el endpoint no responde
            runCatching {
                api.actualizarEstado(
                    id = id,
                    body = ActualizacionEstadoDto(
                        estado = actualizado.estado.name,
                        observacion = detalleOperacion
                    )
                )
            }
        }
    }

    /** Consulta la API académica de Lince y actualiza el respaldo local si responde OK. */
    suspend fun sincronizarDesdeApi(): Result<String> {
        return try {
            val response = api.obtenerServicios()
            if (response.isSuccessful && response.body() != null) {
                val remotos = response.body()!!
                Result.success("API Lince conectada: ${remotos.size} servicios consultados.")
            } else {
                Result.failure(Exception("API Lince respondió HTTP ${response.code()}. Usando datos locales."))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión con API Lince (${e.message ?: "error de red"}). Operando offline."))
        }
    }

    /** Sincronización académica simulada de la cola offline. */
    suspend fun sincronizarColaPendiente(): Int {
        dao.marcarPendientesSincronizadas()
        dao.limpiarFlagPendienteViajes()
        return viajes.value.count { it.pendienteSincronizacion }
    }

    private fun datosDeEjemplo(): List<Viaje> {
        val base = LocalDateTime.now().plusHours(2).withMinute(0).withSecond(0).withNano(0)
        val hoy = LocalDate.now()

        fun enDias(dias: Long, h: Int, m: Int = 0): Pair<LocalDate, LocalTime> =
            hoy.plusDays(dias) to LocalTime.of(h, m)

        fun finalizado(
            id: String, cliente: String, diasAtras: Long, h: Int, m: Int,
            origen: Lugar, destino: Lugar,
            pax: Int, duracion: Int, minutosTarde: Long, minutosExtra: Long
        ): Viaje {
            val fecha = hoy.minusDays(diasAtras)
            val pickup = LocalDateTime.of(fecha, LocalTime.of(h, m))
            val llegada = pickup.plusMinutes(minutosTarde)
            return Viaje(
                id = id, cliente = cliente, telefono = "+56 9 0000 0090",
                fecha = fecha, hora = LocalTime.of(h, m),
                origen = origen, destino = destino,
                pasajeros = pax, tarifaCLP = 30000, duracionMin = duracion,
                estado = EstadoViaje.FINALIZADO,
                tipoServicio = TipoServicio.TR,
                recursoAsignado = "Van Demo 01",
                idiomas = listOf("Español", "Inglés"),
                salidaReal = pickup.minusMinutes(25),
                llegadaPuntoReal = llegada,
                finReal = llegada.plusMinutes(duracion + minutosExtra)
            )
        }

        return listOf(
            // TR: Transfer de aeropuerto con vuelo, pasajeros ficticios, idiomas y guía asignado
            Viaje(
                id = "TR-101",
                cliente = "Grupo Demo Patagonia",
                telefono = "+56 9 0000 0101",
                fecha = base.toLocalDate(),
                hora = base.toLocalTime(),
                origen = Lugares.Tepual,
                destino = Lugares.HotelLago,
                pasajeros = 3,
                tarifaCLP = 25000,
                duracionMin = 45,
                observacion = "Traslado desde aeropuerto con recepción",
                estado = EstadoViaje.ACEPTADO,
                tipoServicio = TipoServicio.TR,
                recursoAsignado = "Van Demo 01 (Transportista A)",
                guiaAsignado = "Guía Demo 1",
                idiomas = listOf("Español", "Inglés"),
                listaPasajeros = listOf(
                    Pasajero("Pasajero Ficticio 1", listOf("Inglés")),
                    Pasajero("Pasajero Ficticio 2", listOf("Inglés", "Español")),
                    Pasajero("Pasajero Ficticio 3", listOf("Español"))
                ),
                infoVuelo = InfoVuelo(
                    codigoVuelo = "LA-001",
                    horaOriginal = base.toLocalTime().minusMinutes(30)
                )
            ),
            // GS: Servicio guiado
            Viaje(
                id = "GS-102",
                cliente = "Delegación Demo Norte",
                telefono = "+56 9 0000 0102",
                fecha = base.plusHours(4).toLocalDate(),
                hora = base.plusHours(4).toLocalTime(),
                origen = Lugares.PuertoMonttCentro,
                destino = Lugares.Tepual,
                pasajeros = 4,
                tarifaCLP = 32000,
                duracionMin = 40,
                observacion = "City tour breve antes de aeropuerto",
                estado = EstadoViaje.ACEPTADO,
                tipoServicio = TipoServicio.GS,
                recursoAsignado = "Minibús Demo 02",
                guiaAsignado = "Guía Demo 2",
                idiomas = listOf("Español", "Portugués"),
                listaPasajeros = listOf(
                    Pasajero("Pasajero Ficticio 4", listOf("Portugués")),
                    Pasajero("Pasajero Ficticio 5", listOf("Portugués", "Español")),
                    Pasajero("Pasajero Ficticio 6", listOf("Español")),
                    Pasajero("Pasajero Ficticio 7", listOf("Portugués"))
                ),
                infoVuelo = InfoVuelo(
                    codigoVuelo = "JA-204",
                    horaOriginal = base.plusHours(5).toLocalTime()
                )
            ),
            // EX: Excursión disponible (choca con TR-101 para demostrar validación de conflicto)
            Viaje(
                id = "EX-103",
                cliente = "Excursión Demo Lagos",
                telefono = "+56 9 0000 0103",
                fecha = base.plusMinutes(30).toLocalDate(),
                hora = base.plusMinutes(30).toLocalTime(),
                origen = Lugares.PuertoVaras,
                destino = Lugares.Petrohue,
                pasajeros = 5,
                tarifaCLP = 60000,
                duracionMin = 90,
                observacion = "Excursión guiada a Saltos del Petrohué",
                estado = EstadoViaje.DISPONIBLE,
                tipoServicio = TipoServicio.EX,
                guiaAsignado = "Guía Demo 1",
                idiomas = listOf("Inglés", "Alemán"),
                listaPasajeros = listOf(
                    Pasajero("Pasajero Ficticio 8", listOf("Alemán")),
                    Pasajero("Pasajero Ficticio 9", listOf("Inglés"))
                )
            ),
            // EX: Excursión disponible mañana
            Viaje(
                id = "EX-104",
                cliente = "Tour Demo Chiloé",
                telefono = "+56 9 0000 0104",
                fecha = enDias(1, 8, 30).first,
                hora = enDias(1, 8, 30).second,
                origen = Lugares.Castro,
                destino = Lugares.Cucao,
                pasajeros = 4,
                tarifaCLP = 45000,
                duracionMin = 60,
                observacion = "Requiere silla infantil",
                estado = EstadoViaje.DISPONIBLE,
                tipoServicio = TipoServicio.EX,
                guiaAsignado = "Guía Demo 2",
                idiomas = listOf("Español", "Francés")
            ),
            // TR: Transfer disponible mañana
            Viaje(
                id = "TR-105",
                cliente = "Reserva Demo Frutillar",
                telefono = "+56 9 0000 0105",
                fecha = enDias(1, 15, 0).first,
                hora = enDias(1, 15, 0).second,
                origen = Lugares.Tepual,
                destino = Lugares.Frutillar,
                pasajeros = 3,
                tarifaCLP = 35000,
                duracionMin = 50,
                estado = EstadoViaje.DISPONIBLE,
                tipoServicio = TipoServicio.TR,
                idiomas = listOf("Español", "Inglés"),
                infoVuelo = InfoVuelo(
                    codigoVuelo = "H2-310",
                    horaOriginal = LocalTime.of(14, 30)
                )
            ),
            // Finalizados (alimentan reportes)
            finalizado("TR-090", "Hotel Demo Lago", 1, 10, 0, Lugares.Tepual, Lugares.HotelLago, 4, 45, -5, 0),
            finalizado("GS-091", "Visitante Demo Sur", 2, 14, 30, Lugares.PuertoVaras, Lugares.Frutillar, 2, 40, 8, 5)
        )
    }
}