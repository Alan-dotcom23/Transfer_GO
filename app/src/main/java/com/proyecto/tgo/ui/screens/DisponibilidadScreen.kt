package com.proyecto.tgo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.ui.components.EstadoVacio
import com.proyecto.tgo.ui.components.SelectorFecha
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale("es", "CL"))

/**
 * Ya no se agenda "disponibilidad por hora": el conductor elige los viajes que los clientes
 * agendaron. Aquí solo registra los días completos que no quiere recibir viajes.
 */
@Composable
fun DisponibilidadScreen(
    diasDescanso: List<LocalDate>,
    onBloquear: (LocalDate) -> Unit,
    onDesbloquear: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarFecha by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Días de descanso", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Los días que bloquees no te mostrarán viajes disponibles. " +
                            "Debes pedirlos con al menos 7 días de anticipación y sin viajes aceptados ese día.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = { mostrarFecha = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Bloquear un día")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (diasDescanso.isEmpty()) {
            EstadoVacio("Sin días bloqueados", "Estás disponible todos los días.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(diasDescanso, key = { it.toEpochDay() }) { dia ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(dia.format(FORMATO).replaceFirstChar { it.uppercase() })
                            IconButton(onClick = { onDesbloquear(dia) }) {
                                Icon(Icons.Default.Close, contentDescription = "Quitar día de descanso")
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarFecha) {
        SelectorFecha(
            onFechaSeleccionada = { millis ->
                if (millis != null) {
                    // El selector entrega la fecha en UTC
                    onBloquear(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                }
            },
            onCerrar = { mostrarFecha = false },
            soloDesdeHoy = true
        )
    }
}
