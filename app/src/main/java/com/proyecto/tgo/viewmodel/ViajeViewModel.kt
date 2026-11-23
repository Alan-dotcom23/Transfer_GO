package com.proyecto.tgo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.MenuSeccion
import com.proyecto.tgo.model.ReglasViaje
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.repository.ViajeRepository
import com.proyecto.tgo.util.ViajeScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Estado único de la app: todas las pantallas leen y modifican los viajes desde aquí. */
class ViajeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ViajeRepository()
    private val formatoHora = DateTimeFormatter.ofPattern("HH:mm")

    val viajes: StateFlow<List<Viaje>> = repository.viajes

    private val _seccionActual = MutableStateFlow(MenuSeccion.HOY)
    val seccionActual: StateFlow<MenuSeccion> = _seccionActual.asStateFlow()

    private val _capacidadVehiculo = MutableStateFlow(10)
    val capacidadVehiculo: StateFlow<Int> = _capacidadVehiculo.asStateFlow()

    private val _diasDescanso = MutableStateFlow<List<LocalDate>>(emptyList())
    val diasDescanso: StateFlow<List<LocalDate>> = _diasDescanso.asStateFlow()

    private val _mensajeUsuario = MutableStateFlow<String?>(null)
    val mensajeUsuario: StateFlow<String?> = _mensajeUsuario.asStateFlow()

    fun cambiarSeccion(seccion: MenuSeccion) {
        _seccionActual.value = seccion
    }

    fun cambiarCapacidad(nueva: Int) {
        _capacidadVehiculo.value = nueva.coerceIn(1, 60)
    }

    // ---------------------------------------------------------------- Bolsa de viajes

    /** Viaje ya tomado con el que choca este (para deshabilitar el botón Aceptar). */
    fun conflictoDe(viaje: Viaje): Viaje? = ReglasViaje.conflictoCon(viaje, viajes.value)

    fun aceptarViaje(id: String) {
        val viaje = repository.obtener(id) ?: return
        val ahora = LocalDateTime.now()

        when {
            viaje.estado != EstadoViaje.DISPONIBLE ->
                return avisar("Este viaje ya fue tomado")
            viaje.inicio.isBefore(ahora) ->
                return avisar("Este viaje ya pasó")
            !ReglasViaje.cabeEnVehiculo(viaje, _capacidadVehiculo.value) ->
                return avisar("Tu vehículo no tiene capacidad para ${viaje.pasajeros} pasajeros")
            ReglasViaje.caeEnDescanso(viaje, _diasDescanso.value) ->
                return avisar("Ese día lo marcaste como descanso")
        }
        ReglasViaje.conflictoCon(viaje, viajes.value)?.let { otro ->
            return avisar("Se cruza con ${otro.id} (${otro.hora.format(formatoHora)})")
        }

        repository.actualizar(id) { it.copy(estado = EstadoViaje.ACEPTADO) }

        // Recordatorio automático 1 hora antes de la recogida
        val momento = ReglasViaje.momentoRecordatorio(viaje)
        val agendado = ViajeScheduler.agendar(
            context = getApplication(),
            servicioId = viaje.id,
            titulo = "Viaje ${viaje.id} en ${ReglasViaje.RECORDATORIO_ANTES_MIN} minutos",
            descripcion = "${viaje.cliente} · ${viaje.origen.nombre} → ${viaje.destino.nombre}",
            momento = momento
        )
        avisar(
            if (agendado) "Viaje aceptado. Te avisaremos ${ReglasViaje.RECORDATORIO_ANTES_MIN} min antes"
            else "Viaje aceptado"
        )
    }

    /** Devuelve el viaje a la bolsa (solo si todavía no salió). */
    fun cancelarViaje(id: String) {
        val viaje = repository.obtener(id) ?: return
        if (viaje.estado != EstadoViaje.ACEPTADO) {
            return avisar("Solo puedes cancelar viajes que aún no inicias")
        }
        ViajeScheduler.cancelar(getApplication(), id)
        repository.actualizar(id) { it.copy(estado = EstadoViaje.DISPONIBLE) }
        avisar("Viaje ${viaje.id} devuelto a los disponibles")
    }

    // ---------------------------------------------------------------- Flujo del viaje

    fun avanzarEstado(id: String) {
        val viaje = repository.obtener(id) ?: return
        val siguiente = viaje.estado.siguiente() ?: return
        val ahora = LocalDateTime.now()

        if (viaje.estado == EstadoViaje.ACEPTADO) {
            if (viaje.fecha != LocalDate.now()) {
                return avisar("Solo puedes salir el día del viaje (${viaje.fecha})")
            }
            val enCurso = viajes.value.firstOrNull { it.estado.enEjecucion && it.id != id }
            if (enCurso != null) {
                return avisar("Primero finaliza el viaje ${enCurso.id}")
            }
            ViajeScheduler.cancelar(getApplication(), id)
        }

        repository.actualizar(id) {
            it.copy(
                estado = siguiente,
                salidaReal = if (siguiente == EstadoViaje.EN_CAMINO) ahora else it.salidaReal,
                llegadaPuntoReal = if (siguiente == EstadoViaje.EN_PUNTO) ahora else it.llegadaPuntoReal,
                finReal = if (siguiente == EstadoViaje.FINALIZADO) ahora else it.finReal
            )
        }
        if (siguiente == EstadoViaje.FINALIZADO) avisar("Viaje ${viaje.id} finalizado")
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
            return avisar("Ya tienes el viaje ${viajeEseDia.id} ese día. Cancélalo primero")
        }
        _diasDescanso.update { (it + fecha).sorted() }
        avisar("Descanso registrado para $fecha")
    }

    fun desbloquearDia(fecha: LocalDate) {
        _diasDescanso.update { it - fecha }
    }

    // ---------------------------------------------------------------- Mensajes

    private fun avisar(mensaje: String) {
        _mensajeUsuario.value = mensaje
    }

    fun limpiarMensaje() {
        _mensajeUsuario.value = null
    }
}
