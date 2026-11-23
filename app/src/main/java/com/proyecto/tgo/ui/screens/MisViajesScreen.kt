package com.proyecto.tgo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.ui.components.AccionesViaje
import com.proyecto.tgo.ui.components.EstadoVacio
import com.proyecto.tgo.ui.components.ViajeCard

private enum class FiltroMisViajes(val titulo: String) {
    ACTIVOS("Activos"), FINALIZADOS("Finalizados")
}

/** Los viajes que el conductor ya tomó, con el flujo completo hasta finalizar. */
@Composable
fun MisViajesScreen(
    viajes: List<Viaje>,
    onAvanzar: (String) -> Unit,
    onCancelar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtro by remember { mutableStateOf(FiltroMisViajes.ACTIVOS) }

    val lista = viajes
        .filter { it.estado != EstadoViaje.DISPONIBLE }
        .filter {
            when (filtro) {
                FiltroMisViajes.ACTIVOS -> it.estado.activo
                FiltroMisViajes.FINALIZADOS -> it.estado == EstadoViaje.FINALIZADO
            }
        }
        .let { l ->
            if (filtro == FiltroMisViajes.ACTIVOS) l.sortedBy { it.inicio }
            else l.sortedByDescending { it.inicio }
        }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FiltroMisViajes.entries) { f ->
                FilterChip(
                    selected = filtro == f,
                    onClick = { filtro = f },
                    label = { Text(f.titulo) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (lista.isEmpty()) {
            EstadoVacio(
                titulo = if (filtro == FiltroMisViajes.ACTIVOS) "No tienes viajes activos" else "Aún no has finalizado viajes",
                detalle = "Toma un viaje desde \"Viajes disponibles\"."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(lista, key = { it.id }) { viaje ->
                    ViajeCard(viaje = viaje, mostrarClima = viaje.estado != EstadoViaje.FINALIZADO) {
                        AccionesViaje(
                            viaje = viaje,
                            onAvanzar = { onAvanzar(viaje.id) },
                            onCancelar = { onCancelar(viaje.id) }
                        )
                    }
                }
            }
        }
    }
}
