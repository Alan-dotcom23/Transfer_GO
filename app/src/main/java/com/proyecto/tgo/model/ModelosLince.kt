package com.proyecto.tgo.model

import java.time.LocalDateTime
import java.time.LocalTime

enum class TipoServicio(val codigo: String, val etiqueta: String) {
    TR("TR", "Transfer"),
    GS("GS", "Servicio Guiado"),
    EX("EX", "Excursión")
}

enum class RolUsuario(val etiqueta: String) {
    TRANSFER("Transfer / Transportista"),
    GUIA("Guía"),
    COORDINADOR("Coordinador")
}

data class Pasajero(
    val nombre: String,
    val idiomas: List<String>
)

enum class EstadoCheckInGps(val etiqueta: String) {
    NO_REGISTRADO("Sin check-in"),
    APROBADO("Aprobado en radio GPS"),
    OBSERVADO("Observado (fuera de radio)"),
    BLOQUEADO("Bloqueado por GPS")
}

data class InfoVuelo(
    val codigoVuelo: String,
    val horaOriginal: LocalTime,
    val horaActualizada: LocalTime = horaOriginal,
    val retrasoMinutos: Int = 0,
    val motivoRetraso: String? = null
) {
    val tieneRetraso: Boolean
        get() = retrasoMinutos > 0 || horaActualizada.isAfter(horaOriginal)
}

enum class CategoriaBitacora(val etiqueta: String) {
    OPERACION("Operación normal"),
    RETRASO("Retraso"),
    INCIDENCIA("Incidencia"),
    EQUIPAJE("Equipaje"),
    OTRO("Otro")
}

enum class EstadoBitacora(val etiqueta: String) {
    ABIERTA("Abierta"),
    EN_REVISION("En revisión"),
    RESUELTA("Resuelta")
}

data class BitacoraRegistro(
    val id: String,
    val viajeId: String,
    val fechaHora: LocalDateTime,
    val autorNombre: String,
    val autorRol: RolUsuario,
    val categoria: CategoriaBitacora,
    val descripcion: String,
    val estado: EstadoBitacora = EstadoBitacora.ABIERTA,
    val evidenciaSimulada: String? = null
)

enum class TipoEventoHistorial(val etiqueta: String) {
    ESTADO("Cambio de estado"),
    CHECK_IN_GPS("Check-in GPS"),
    CHECK_OUT("Check-out"),
    VUELO("Actualización de vuelo"),
    BITACORA("Bitácora / Incidencia"),
    CORREO("Correo preparado"),
    REASIGNACION("Reasignación")
}

data class EventoHistorial(
    val id: String,
    val fechaHora: LocalDateTime,
    val tipo: TipoEventoHistorial,
    val descripcion: String,
    val autorRol: RolUsuario,
    val latitud: Double? = null,
    val longitud: Double? = null
)