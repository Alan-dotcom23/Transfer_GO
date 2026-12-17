package com.proyecto.tgo.model

/** Excepción de dominio desacoplada de la UI para validaciones de Proyecto Lince. */
class ReglaNegocioException(
    val codigo: String,
    message: String
) : IllegalArgumentException(message)

enum class AccionOperativa {
    VER_SERVICIOS,
    CONFIRMAR_RECHAZAR,
    MODIFICAR_DISPONIBILIDAD,
    CHECK_IN_OUT,
    REGISTRAR_BITACORA,
    ACTUALIZAR_VUELO,
    PREPARAR_CORREO,
    REASIGNAR_RECURSO,
    REVISAR_ALERTAS_COORDINACION
}

data class ResultadoCheckInGps(
    val estadoGps: EstadoCheckInGps,
    val distanciaMetros: Double,
    val mensaje: String
)