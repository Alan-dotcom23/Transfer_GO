package com.proyecto.tgo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.ReglasViaje
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.ui.components.EstadoVacio
import com.proyecto.tgo.ui.components.ViajeCard
import java.time.LocalDate
import java.time.LocalDateTime

private enum class FiltroFecha(val titulo: String) {
    TODOS("Todos"), HOY("Hoy"), SEMANA("7 días")
}

/**
 * Bolsa de viajes: el conductor elige entre los viajes que los clientes ya agendaron.
 * Solo muestra los que caben en su vehículo y no caen en un día de descanso.
 */
@Composable
fun BolsaScreen(
    viajes: List<Viaje>,
    capacidad: Int,
    diasDescanso: List<LocalDate>,
    onAceptar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var busqueda by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf(FiltroFecha.TODOS) }

    val ahora = LocalDateTime.now()
    val hoy = LocalDate.now()

    val disponibles = viajes
        .filter { it.estado == EstadoViaje.DISPONIBLE && !it.inicio.isBefore(ahora) }
        .filter { !ReglasViaje.caeEnDescanso(it, diasDescanso) }
    val queCaben = disponibles.filter { ReglasViaje.cabeEnVehiculo(it, capacidad) }
    val ocultosPorCapacidad = disponibles.size - queCaben.size

    val visibles = queCaben
        .filter {
            when (filtro) {
                FiltroFecha.TODOS -> true
                FiltroFecha.HOY -> it.fecha == hoy
                FiltroFecha.SEMANA -> it.fecha <= hoy.plusDays(7)
            }
        }
        .filter {
            busqueda.isBlank() ||
                    it.cliente.contains(busqueda, ignoreCase = true) ||
                    it.origen.nombre.contains(busqueda, ignoreCase = true) ||
                    it.destino.nombre.contains(busqueda, ignoreCase = true) ||
                    it.id.contains(busqueda, ignoreCase = true)
        }
        .sortedBy { it.inicio }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            placeholder = { Text("Buscar por cliente, origen o destino...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FiltroFecha.entries) { f ->
                FilterChip(
                    selected = filtro == f,
                    onClick = { filtro = f },
                    label = { Text(f.titulo) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Tu vehículo: hasta $capacidad pasajeros" +
                    if (ocultosPorCapacidad > 0) " · $ocultosPorCapacidad viaje(s) oculto(s) por capacidad" else "",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline
        )

        Spacer(Modifier.height(8.dp))

        if (visibles.isEmpty()) {
            EstadoVacio(
                titulo = "No hay viajes disponibles",
                detalle = "Cuando un cliente agende un traslado compatible con tu vehículo aparecerá aquí."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(visibles, key = { it.id }) { viaje ->
                    val choque = ReglasViaje.conflictoCon(viaje, viajes)
                    ViajeCard(
                        viaje = viaje,
                        avisoExtra = choque?.let {
                            "Se cruza con ${it.id} (${it.hora}). No puedes tomarlo."
                        }
                    ) {
                        Text(
                            text = viaje.tarifaFormateada,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { onAceptar(viaje.id) },
                            enabled = choque == null,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Aceptar viaje", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
