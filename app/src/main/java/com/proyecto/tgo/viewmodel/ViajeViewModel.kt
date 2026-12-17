package com.proyecto.tgo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.proyecto.tgo.data.local.AppDatabase
import com.proyecto.tgo.data.local.OperacionPendienteEntity
import com.proyecto.tgo.model.BitacoraRegistro
import com.proyecto.tgo.model.CategoriaBitacora
import com.proyecto.tgo.model.EstadoCheckInGps
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.EventoHistorial
import com.proyecto.tgo.model.MenuSeccion
import com.proyecto.tgo.model.ReglaNegocioException
import com.proyecto.tgo.model.ReglasViaje
import com.proyecto.tgo.model.RolUsuario
import com.proyecto.tgo.model.TipoEventoHistorial
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.repository.ViajeRepository
import com.proyecto.tgo.util.NetworkMonitor
import com.proyecto.tgo.util.ViajeScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

class ViajeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = ViajeRepository(db.linceDao())
    private val networkMonitor = NetworkMonitor(application)
    private val formatoHora = DateTimeFormatter.ofPattern("HH:mm")

    val viajes: StateFlow<List<Viaje>> = repository.viajes

    val estaConectado: StateFlow<Boolean> = networkMonitor.conectado.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = networkMonitor.estaConectadoActualmente()
    )

    val operacionesPendientes: StateFlow<List<OperacionPendienteEntity>> =
        repository.operacionesPendientes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _seccionActual = MutableStateFlow(MenuSeccion.HOY)
    val seccionActual: StateFlow<MenuSeccion> = _seccionActual.asStateFlow()

    private val _rolActual = MutableStateFlow(RolUsuario.TRANSFER)
    val rolActual: StateFlow<RolUsuario> = _rolActual.asStateFlow()

    private val _capacidadVehiculo = MutableStateFlow(10)
    val capacidadVehiculo: StateFlow<Int> = _capacidadVehiculo.asStateFlow()

    private val _diasDescanso = MutableStateFlow<List<LocalDate>>(emptyList())
    val diasDescanso: StateFlow<List<LocalDate>> = _diasDescanso.asStateFlow()

    private val _mensajeUsuario = MutableStateFlow<String?>(null)
    val mensajeUsuario: StateFlow<String?> = _mensajeUsuario.asStateFlow()

    fun cambiarSeccion(seccion: MenuSeccion) {
        _seccionActual.value = seccion
    }

    fun cambiarRol(rol: RolUsuario) {
        _rolActual.value = rol
        avisar("Rol activo: ${rol.etiqueta}")
    }

    fun cambiarCapacidad(nueva: Int) {
        _capacidadVehiculo.value = nueva.coerceIn(1, 60)
    }

    fun conflictoDe(viaje: Viaje): Viaje? = ReglasViaje.conflictoCon(viaje, viajes.value)

    // ---------------------------------------------------------------- Confirmar / Rechazar

    fun aceptarViaje(id: String) {
        val viaje = repository.obtener(id) ?: return
        val ahora = LocalDateTime.now()
        if (viaje.estado != EstadoViaje.DISPONIBLE) return avisar("Este servicio ya fue tomado")
        if (viaje.inicio.isBefore(ahora)) return avisar("Este servicio ya pasó")

        try {
            ReglasViaje.validarConfirmacion(
                viaje = viaje,
                todos = viajes.value,
                capacidadVehiculo = _capacidadVehiculo.value,
                diasDescanso = _diasDescanso.value,
                rol = _rolActual.value
            )
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "Validación fallida")
        }

        val evento = crearEvento(TipoEventoHistorial.ESTADO, "Servicio confirmado por ${_rolActual.value.etiqueta}")
        viewModelScope.launch {
            repository.actualizar(id, estaConectado.value, "CONFIRMAR", evento.descripcion) {
                it.copy(estado = EstadoViaje.ACEPTADO, historial = it.historial + evento)
            }
        }

        val momento = ReglasViaje.momentoRecordatorio(viaje)
        val agendado = ViajeScheduler.agendar(
            context = getApplication(),
            servicioId = viaje.id,
            titulo = "Servicio ${viaje.id} en ${ReglasViaje.RECORDATORIO_ANTES_MIN} minutos",
            descripcion = "${viaje.cliente} · ${viaje.origen.nombre} → ${viaje.destino.nombre}",
            momento = momento
        )
        avisar(
            if (agendado) "Servicio confirmado. Recordatorio ${ReglasViaje.RECORDATORIO_ANTES_MIN} min antes"
            else "Servicio confirmado"
        )
    }

    fun rechazarViaje(id: String, motivo: String) {
        val viaje = repository.obtener(id) ?: return
        val motivoValido = try {
            ReglasViaje.validarRechazo(motivo, _rolActual.value)
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "Motivo inválido")
        }

        ViajeScheduler.cancelar(getApplication(), id)
        val evento = crearEvento(TipoEventoHistorial.ESTADO, "Servicio rechazado: $motivoValido")
        viewModelScope.launch {
            repository.actualizar(id, estaConectado.value, "RECHAZAR", evento.descripcion) {
                it.copy(
                    estado = EstadoViaje.DISPONIBLE,
                    motivoRechazo = motivoValido,
                    historial = it.historial + evento
                )
            }
        }
        avisar("Servicio ${viaje.id} rechazado y registrado en historial")
    }

    fun cancelarViaje(id: String) {
        val viaje = repository.obtener(id) ?: return
        if (viaje.estado != EstadoViaje.ACEPTADO) {
            return avisar("Solo puedes cancelar servicios que aún no inician")
        }
        ViajeScheduler.cancelar(getApplication(), id)
        val evento = crearEvento(TipoEventoHistorial.ESTADO, "Servicio devuelto a disponibles")
        viewModelScope.launch {
            repository.actualizar(id, estaConectado.value, "CANCELAR", evento.descripcion) {
                it.copy(estado = EstadoViaje.DISPONIBLE, historial = it.historial + evento)
            }
        }
        avisar("Servicio ${viaje.id} devuelto a disponibles")
    }

    // ---------------------------------------------------------------- Flujo + Check-in GPS

    fun avanzarEstado(id: String) {
        val viaje = repository.obtener(id) ?: return
        val siguiente = viaje.estado.siguiente() ?: return
        val ahora = LocalDateTime.now()

        if (viaje.estado == EstadoViaje.ACEPTADO) {
            if (viaje.fecha != LocalDate.now()) {
                return avisar("Solo puedes iniciar el día del servicio (${viaje.fecha})")
            }
            val enCurso = viajes.value.firstOrNull { it.estado.enEjecucion && it.id != id }
            if (enCurso != null) {
                return avisar("Primero finaliza el servicio ${enCurso.id}")
            }
            ViajeScheduler.cancelar(getApplication(), id)
        }

        val tipoEvento = if (siguiente == EstadoViaje.FINALIZADO) TipoEventoHistorial.CHECK_OUT else TipoEventoHistorial.ESTADO
        val evento = crearEvento(tipoEvento, "Estado actualizado a ${siguiente.etiqueta}")

        viewModelScope.launch {
            repository.actualizar(id, estaConectado.value, "AVANZAR_ESTADO", evento.descripcion) {
                it.copy(
                    estado = siguiente,
                    salidaReal = if (siguiente == EstadoViaje.EN_CAMINO) ahora else it.salidaReal,
                    llegadaPuntoReal = if (siguiente == EstadoViaje.EN_PUNTO) ahora else it.llegadaPuntoReal,
                    finReal = if (siguiente == EstadoViaje.FINALIZADO) ahora else it.finReal,
                    historial = it.historial + evento
                )
            }
        }
        if (siguiente == EstadoViaje.FINALIZADO) avisar("Check-out registrado: ${viaje.id} finalizado")
    }

    /** Valida check-in contra el radio GPS del punto de recogida y guarda trazabilidad. */
    fun registrarCheckInGps(
        id: String,
        latActual: Double?,
        lonActual: Double?,
        bloquearFueraDeRadio: Boolean = false
    ) {
        val viaje = repository.obtener(id) ?: return
        val resultado = try {
            ReglasViaje.validarCheckInGps(
                latActual = latActual,
                lonActual = lonActual,
                latObjetivo = viaje.origen.lat,
                lonObjetivo = viaje.origen.lon,
                radioPermitidoMetros = viaje.radioPermitidoMetros,
                bloquearFueraDeRadio = bloquearFueraDeRadio
            )
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "Error de ubicación GPS")
        }

        val ahora = LocalDateTime.now()
        val evento = crearEvento(
            tipo = TipoEventoHistorial.CHECK_IN_GPS,
            descripcion = "${resultado.estadoGps.etiqueta} - ${resultado.mensaje}",
            lat = latActual,
            lon = lonActual
        )

        viewModelScope.launch {
            repository.actualizar(id, estaConectado.value, "CHECK_IN_GPS", evento.descripcion) {
                val nuevoEstado = if (resultado.estadoGps == EstadoCheckInGps.BLOQUEADO) {
                    it.estado
                } else {
                    EstadoViaje.EN_PUNTO
                }
                it.copy(
                    estado = nuevoEstado,
                    llegadaPuntoReal = if (resultado.estadoGps != EstadoCheckInGps.BLOQUEADO) ahora else it.llegadaPuntoReal,
                    estadoCheckInGps = resultado.estadoGps,
                    distanciaCheckInMetros = resultado.distanciaMetros,
                    historial = it.historial + evento
                )
            }
        }
        avisar(resultado.mensaje)
    }

    // ---------------------------------------------------------------- Bitácora, Vuelo y Correo

    fun registrarBitacora(
        viajeId: String,
        categoria: CategoriaBitacora?,
        descripcion: String,
        evidenciaSimulada: String? = null
    ) {
        val (catValida, descValida) = try {
            ReglasViaje.validarBitacora(categoria, descripcion, _rolActual.value)
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "Completa los campos obligatorios de la bitácora")
        }

        val registro = BitacoraRegistro(
            id = UUID.randomUUID().toString().take(8),
            viajeId = viajeId,
            fechaHora = LocalDateTime.now(),
            autorNombre = _rolActual.value.etiqueta,
            autorRol = _rolActual.value,
            categoria = catValida,
            descripcion = descValida,
            evidenciaSimulada = evidenciaSimulada?.ifBlank { null }
        )
        val evento = crearEvento(TipoEventoHistorial.BITACORA, "[${catValida.etiqueta}] $descValida")

        viewModelScope.launch {
            repository.actualizar(viajeId, estaConectado.value, "BITACORA", evento.descripcion) {
                it.copy(bitacoras = it.bitacoras + registro, historial = it.historial + evento)
            }
        }
        avisar("Bitácora guardada en el servicio $viajeId")
    }

    fun actualizarVuelo(viajeId: String, nuevaHora: LocalTime, motivo: String) {
        val viaje = repository.obtener(viajeId) ?: return
        val vueloActualizado = try {
            ReglasViaje.validarActualizacionVuelo(viaje, nuevaHora, motivo, _rolActual.value)
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "No se pudo actualizar el vuelo")
        }

        val detalle = "Vuelo ${vueloActualizado.codigoVuelo} actualizado a ${nuevaHora.format(formatoHora)}" +
                if (vueloActualizado.retrasoMinutos > 0) " (+${vueloActualizado.retrasoMinutos} min: ${vueloActualizado.motivoRetraso})" else ""
        val evento = crearEvento(TipoEventoHistorial.VUELO, detalle)

        viewModelScope.launch {
            repository.actualizar(viajeId, estaConectado.value, "ACTUALIZAR_VUELO", detalle) {
                it.copy(infoVuelo = vueloActualizado, historial = it.historial + evento)
            }
        }
        avisar(detalle)
    }

    fun registrarCorreoPreparado(viajeId: String, destinatario: String, asunto: String) {
        val evento = crearEvento(TipoEventoHistorial.CORREO, "Correo preparado para $destinatario: $asunto")
        viewModelScope.launch {
            repository.actualizar(viajeId, estaConectado.value, "CORREO", evento.descripcion) {
                it.copy(historial = it.historial + evento)
            }
        }
        avisar("Resumen de correo registrado en el historial")
    }

    // ---------------------------------------------------------------- Coordinador + Sync

    fun reasignarServicio(viajeId: String, nuevoRecurso: String, nuevoGuia: String?) {
        val viaje = repository.obtener(viajeId) ?: return
        try {
            ReglasViaje.validarReasignacion(nuevoRecurso, nuevoGuia, viaje.tipoServicio, _rolActual.value)
        } catch (e: ReglaNegocioException) {
            return avisar(e.message ?: "Error al reasignar")
        }

        val detalle = "Reasignado a recurso '$nuevoRecurso'" +
                (nuevoGuia?.takeIf { it.isNotBlank() }?.let { " y guía '$it'" } ?: "")
        val evento = crearEvento(TipoEventoHistorial.REASIGNACION, detalle)

        viewModelScope.launch {
            repository.actualizar(viajeId, estaConectado.value, "REASIGNAR", detalle) {
                it.copy(
                    recursoAsignado = nuevoRecurso.trim(),
                    guiaAsignado = nuevoGuia?.trim()?.ifBlank { it.guiaAsignado } ?: it.guiaAsignado,
                    historial = it.historial + evento
                )
            }
        }
        avisar(detalle)
    }

    fun sincronizarConApi() {
        viewModelScope.launch {
            val resultado = repository.sincronizarDesdeApi()
            resultado.onSuccess { avisar(it) }.onFailure { avisar(it.message ?: "Modo offline activo") }
        }
    }

    fun sincronizarPendientes() {
        if (!estaConectado.value) {
            return avisar("Sin conexión a internet. La cola se sincronizará cuando vuelva la red.")
        }
        viewModelScope.launch {
            repository.sincronizarColaPendiente()
            avisar("Cola offline sincronizada correctamente (simulación académica)")
        }
    }

    // ---------------------------------------------------------------- Días de descanso

    fun bloquearDia(fecha: LocalDate) {
        val hoy = LocalDate.now()
        val anticipacion = ChronoUnit.DAYS.between(hoy, fecha)

        when {
            fecha.isBefore(hoy) -> return avisar("No es posible bloquear fechas pasadas")
            anticipacion < 7 -> return avisar("Debes pedir el descanso con al menos 7 días de anticipación")
            fecha in _diasDescanso.value -> return avisar("Ese día ya está bloqueado")
        }
        val viajeEseDia = viajes.value.firstOrNull { it.fecha == fecha && it.estado.activo }
        if (viajeEseDia != null) {
            return avisar("Ya tienes el servicio ${viajeEseDia.id} ese día. Cancélalo primero")
        }
        _diasDescanso.update { (it + fecha).sorted() }
        avisar("Descanso registrado para $fecha")
    }

    fun desbloquearDia(fecha: LocalDate) {
        _diasDescanso.update { it - fecha }
    }

    private fun crearEvento(
        tipo: TipoEventoHistorial,
        descripcion: String,
        lat: Double? = null,
        lon: Double? = null
    ) = EventoHistorial(
        id = UUID.randomUUID().toString().take(8),
        fechaHora = LocalDateTime.now(),
        tipo = tipo,
        descripcion = descripcion,
        autorRol = _rolActual.value,
        latitud = lat,
        longitud = lon
    )

    private fun avisar(mensaje: String) {
        _mensajeUsuario.value = mensaje
    }

    fun limpiarMensaje() {
        _mensajeUsuario.value = null
    }
}