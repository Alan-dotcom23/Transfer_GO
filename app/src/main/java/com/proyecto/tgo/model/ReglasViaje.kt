package com.proyecto.tgo.model

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Reglas de negocio puras (sin Android), fáciles de probar con JUnit. */
object ReglasViaje {
    /** Margen entre dos viajes seguidos (volver, esperar, cargar combustible). */
    const val MARGEN_ENTRE_VIAJES_MIN = 30L

    /** El recordatorio se programa tantos minutos antes de la hora de recogida. */
    const val RECORDATORIO_ANTES_MIN = 60L

    private const val RADIO_TIERRA_METROS = 6371000.0

    fun cabeEnVehiculo(viaje: Viaje, capacidad: Int): Boolean =
        viaje.cantidadPasajerosReal <= capacidad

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

    /** Valida permisos por rol (Transfer, Guía, Coordinador). */
    fun tienePermiso(rol: RolUsuario, accion: AccionOperativa): Boolean = when (rol) {
        RolUsuario.TRANSFER -> accion in setOf(
            AccionOperativa.VER_SERVICIOS,
            AccionOperativa.CONFIRMAR_RECHAZAR,
            AccionOperativa.MODIFICAR_DISPONIBILIDAD,
            AccionOperativa.CHECK_IN_OUT,
            AccionOperativa.REGISTRAR_BITACORA,
            AccionOperativa.ACTUALIZAR_VUELO,
            AccionOperativa.PREPARAR_CORREO
        )
        RolUsuario.GUIA -> accion in setOf(
            AccionOperativa.VER_SERVICIOS,
            AccionOperativa.CONFIRMAR_RECHAZAR,
            AccionOperativa.MODIFICAR_DISPONIBILIDAD,
            AccionOperativa.CHECK_IN_OUT,
            AccionOperativa.REGISTRAR_BITACORA,
            AccionOperativa.ACTUALIZAR_VUELO,
            AccionOperativa.PREPARAR_CORREO
        )
        RolUsuario.COORDINADOR -> true
    }

    fun exigirPermiso(rol: RolUsuario, accion: AccionOperativa) {
        if (!tienePermiso(rol, accion)) {
            throw ReglaNegocioException(
                codigo = "PERMISO_DENEGADO",
                message = "El rol ${rol.etiqueta} no tiene permiso para ejecutar $accion."
            )
        }
    }

    /** Valida reglas antes de confirmar/aceptar un servicio. */
    fun validarConfirmacion(
        viaje: Viaje,
        todos: List<Viaje>,
        capacidadVehiculo: Int,
        diasDescanso: List<LocalDate>,
        rol: RolUsuario
    ) {
        exigirPermiso(rol, AccionOperativa.CONFIRMAR_RECHAZAR)
        if (viaje.cliente.isBlank()) {
            throw ReglaNegocioException("DATOS_INCOMPLETOS", "El servicio debe tener un cliente asignado.")
        }
        if (viaje.cantidadPasajerosReal <= 0) {
            throw ReglaNegocioException("PASAJEROS_INVALIDOS", "La cantidad de pasajeros debe ser mayor a 0.")
        }
        if (rol == RolUsuario.TRANSFER && !cabeEnVehiculo(viaje, capacidadVehiculo)) {
            throw ReglaNegocioException(
                "CAPACIDAD_EXCEDIDA",
                "El servicio requiere ${viaje.cantidadPasajerosReal} plazas y tu vehículo admite $capacidadVehiculo."
            )
        }
        if (caeEnDescanso(viaje, diasDescanso)) {
            throw ReglaNegocioException("DIA_DESCANSO", "El servicio cae en un día marcado como descanso.")
        }
        val choque = conflictoCon(viaje, todos)
        if (choque != null) {
            throw ReglaNegocioException(
                "CONFLICTO_HORARIO",
                "Choca con el servicio ${choque.id} (${choque.hora})."
            )
        }
    }

    /** Valida motivo obligatorio al rechazar un servicio. */
    fun validarRechazo(motivo: String?, rol: RolUsuario): String {
        exigirPermiso(rol, AccionOperativa.CONFIRMAR_RECHAZAR)
        val limpio = motivo?.trim().orEmpty()
        if (limpio.length < 5) {
            throw ReglaNegocioException(
                "MOTIVO_OBLIGATORIO",
                "Debes indicar un motivo de rechazo de al menos 5 caracteres."
            )
        }
        return limpio
    }

    /** Distancia geodésica en metros (fórmula de Haversine). */
    fun calcularDistanciaMetros(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return RADIO_TIERRA_METROS * c
    }

    /**
     * Evalúa el check-in GPS respecto al radio definido para el servicio.
     * Si bloquearFueraDeRadio es true, bloquea el check-in; si es false, queda OBSERVADO.
     */
    fun validarCheckInGps(
        latActual: Double?,
        lonActual: Double?,
        latObjetivo: Double,
        lonObjetivo: Double,
        radioPermitidoMetros: Double,
        bloquearFueraDeRadio: Boolean = false
    ): ResultadoCheckInGps {
        if (latActual == null || lonActual == null) {
            throw ReglaNegocioException(
                "UBICACION_NO_DISPONIBLE",
                "No se obtuvo ubicación GPS. Activa permisos o usa ubicación simulada."
            )
        }
        if (radioPermitidoMetros <= 0.0) {
            throw ReglaNegocioException("RADIO_INVALIDO", "El radio GPS permitido debe ser mayor a 0.")
        }

        val distancia = calcularDistanciaMetros(latActual, lonActual, latObjetivo, lonObjetivo)
        return if (distancia <= radioPermitidoMetros) {
            ResultadoCheckInGps(
                estadoGps = EstadoCheckInGps.APROBADO,
                distanciaMetros = distancia,
                mensaje = "Check-in aprobado a ${distancia.toInt()} m del punto (radio ${radioPermitidoMetros.toInt()} m)."
            )
        } else {
            val estado = if (bloquearFueraDeRadio) EstadoCheckInGps.BLOQUEADO else EstadoCheckInGps.OBSERVADO
            ResultadoCheckInGps(
                estadoGps = estado,
                distanciaMetros = distancia,
                mensaje = "Fuera de radio: ${distancia.toInt()} m (máximo ${radioPermitidoMetros.toInt()} m)."
            )
        }
    }

    /** Valida campos obligatorios antes de registrar una bitácora o incidencia. */
    fun validarBitacora(
        categoria: CategoriaBitacora?,
        descripcion: String?,
        rol: RolUsuario
    ): Pair<CategoriaBitacora, String> {
        exigirPermiso(rol, AccionOperativa.REGISTRAR_BITACORA)
        if (categoria == null) {
            throw ReglaNegocioException("CATEGORIA_OBLIGATORIA", "Selecciona una categoría para la bitácora.")
        }
        val texto = descripcion?.trim().orEmpty()
        if (texto.length < 5) {
            throw ReglaNegocioException(
                "DESCRIPCION_OBLIGATORIA",
                "La descripción debe tener al menos 5 caracteres."
            )
        }
        return categoria to texto
    }

    /** Valida actualización o retraso de vuelo en traslados de aeropuerto. */
    fun validarActualizacionVuelo(
        viaje: Viaje,
        nuevaHora: LocalTime,
        motivo: String?,
        rol: RolUsuario
    ): InfoVuelo {
        exigirPermiso(rol, AccionOperativa.ACTUALIZAR_VUELO)
        val vueloActual = viaje.infoVuelo ?: throw ReglaNegocioException(
            "NO_ES_AEROPUERTO",
            "Este servicio no corresponde a un traslado con vuelo asociado."
        )
        val retrasoMin = Duration.between(vueloActual.horaOriginal, nuevaHora).toMinutes().toInt()
        val motivoLimpio = motivo?.trim().orEmpty()
        if (retrasoMin > 0 && motivoLimpio.length < 4) {
            throw ReglaNegocioException(
                "MOTIVO_RETRASO_OBLIGATORIO",
                "Indica el motivo del retraso del vuelo (mínimo 4 caracteres)."
            )
        }
        return vueloActual.copy(
            horaActualizada = nuevaHora,
            retrasoMinutos = maxOf(0, retrasoMin),
            motivoRetraso = motivoLimpio.ifBlank { vueloActual.motivoRetraso }
        )
    }

    /** Valida reasignación académica (exclusiva del Coordinador). */
    fun validarReasignacion(
        nuevoRecurso: String?,
        nuevoGuia: String?,
        tipoServicio: TipoServicio,
        rol: RolUsuario
    ) {
        exigirPermiso(rol, AccionOperativa.REASIGNAR_RECURSO)
        if (nuevoRecurso.isNullOrBlank()) {
            throw ReglaNegocioException("RECURSO_OBLIGATORIO", "Debes asignar un transportista o vehículo.")
        }
        if (tipoServicio != TipoServicio.TR && nuevoGuia.isNullOrBlank()) {
            throw ReglaNegocioException(
                "GUIA_OBLIGATORIO",
                "Los servicios ${tipoServicio.etiqueta} requieren un guía asignado."
            )
        }
    }
}