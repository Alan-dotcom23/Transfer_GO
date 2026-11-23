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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.ui.components.EstadoVacio
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class Periodo(val titulo: String, val dias: Long?) {
    HOY("Hoy", 0), SEMANA("7 días", 7), MES("30 días", 30), TODO("Todo", null)
}

private val FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Reporte de los viajes ya realizados. No incluye ganancias: eso lo ve el administrador.
 */
@Composable
fun ReporteScreen(viajes: List<Viaje>, modifier: Modifier = Modifier) {
    var periodo by remember { mutableStateOf(Periodo.SEMANA) }
    val hoy = LocalDate.now()

    val realizados = viajes
        .filter { it.estado == EstadoViaje.FINALIZADO }
        .filter { v -> periodo.dias == null || !v.fecha.isBefore(hoy.minusDays(periodo.dias!!)) }
        .sortedByDescending { it.inicio }

    val totalPasajeros = realizados.sumOf { it.pasajeros }
    val tiempoEnRuta = realizados.mapNotNull { it.duracionReal }
        .fold(Duration.ZERO) { acc, d -> acc.plus(d) }
    val conPuntualidad = realizados.mapNotNull { it.fuePuntual }
    val porcentajePuntual =
        if (conPuntualidad.isEmpty()) null
        else conPuntualidad.count { it } * 100 / conPuntualidad.size

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Periodo.entries) { p ->
                FilterChip(selected = periodo == p, onClick = { periodo = p }, label = { Text(p.titulo) })
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Resumen("Viajes", realizados.size.toString(), Modifier.weight(1f))
            Resumen("Pasajeros", totalPasajeros.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Resumen("Tiempo en ruta", textoDuracion(tiempoEnRuta), Modifier.weight(1f))
            Resumen("Puntualidad", porcentajePuntual?.let { "$it%" } ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))

        if (realizados.isEmpty()) {
            EstadoVacio("Sin viajes en este período", "Los viajes finalizados aparecerán aquí.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(realizados, key = { it.id }) { v -> FilaReporte(v) }
            }
        }
    }
}

@Composable
private fun Resumen(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FilaReporte(v: Viaje) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${v.fecha.format(FORMATO)} · ${v.hora}", fontWeight = FontWeight.SemiBold)
                Text(v.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
            Text("${v.origen.nombre} → ${v.destino.nombre}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${v.cliente} · ${v.pasajeros} pasajero(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val detalle = buildList {
                v.duracionReal?.let { add("Duración ${textoDuracion(it)}") }
                v.llegadaPuntoReal?.let { llegada ->
                    val minutos = Duration.between(v.inicio, llegada).toMinutes()
                    add(
                        when {
                            minutos <= 0 -> "Llegó puntual"
                            else -> "Llegó $minutos min tarde"
                        }
                    )
                }
            }
            if (detalle.isNotEmpty()) {
                Text(
                    text = detalle.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
