package com.proyecto.tgo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.ui.components.AccionesViaje
import com.proyecto.tgo.ui.components.EstadoBadge
import com.proyecto.tgo.ui.components.ViajeCard
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "CL"))

/** Pantalla de inicio: lo que el conductor necesita saber ahora mismo. */
@Composable
fun HoyScreen(
    viajes: List<Viaje>,
    onAvanzar: (String) -> Unit,
    onCancelar: (String) -> Unit,
    onVerDisponibles: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Reloj que se refresca cada 30 s para la cuenta regresiva
    var ahora by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            ahora = LocalDateTime.now()
        }
    }

    val hoy = LocalDate.now()
    val activos = viajes.filter { it.estado.activo }.sortedBy { it.inicio }
    val principal = activos.firstOrNull { it.estado.enEjecucion } ?: activos.firstOrNull()
    val restantesHoy = activos.filter { it.fecha == hoy && it.id != principal?.id }
    val finalizadosHoy = viajes.count { it.estado == EstadoViaje.FINALIZADO && it.finReal?.toLocalDate() == hoy }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = hoy.format(FORMATO_DIA).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${activos.count { it.fecha == hoy }} viaje(s) por hacer hoy · $finalizadosHoy finalizado(s)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (principal == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("No tienes viajes aceptados", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Revisa los viajes que los clientes ya agendaron y toma los que te acomoden.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onVerDisponibles) { Text("Ver viajes disponibles") }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (principal.estado.enEjecucion) "Viaje en curso" else "Próximo viaje",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (!principal.estado.enEjecucion) {
                    Text(
                        text = cuentaRegresiva(ahora, principal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            ViajeCard(viaje = principal) {
                AccionesViaje(
                    viaje = principal,
                    onAvanzar = { onAvanzar(principal.id) },
                    onCancelar = { onCancelar(principal.id) }
                )
            }
        }

        if (restantesHoy.isNotEmpty()) {
            Text(
                text = "Más viajes de hoy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            restantesHoy.forEach { v ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${v.hora} · ${v.cliente}", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${v.origen.nombre} → ${v.destino.nombre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        EstadoBadge(v.estado)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun cuentaRegresiva(ahora: LocalDateTime, viaje: Viaje): String {
    val d = Duration.between(ahora, viaje.inicio)
    return if (d.isNegative) "Atrasado ${textoDuracion(d.negated())}" else "Sale en ${textoDuracion(d)}"
}

/** "1 h 25 min", "45 min", "2 d 3 h". */
fun textoDuracion(d: Duration): String {
    val dias = d.toDays()
    val horas = d.toHours() % 24
    val minutos = d.toMinutes() % 60
    return when {
        dias > 0 -> "$dias d $horas h"
        horas > 0 -> "$horas h $minutos min"
        else -> "$minutos min"
    }
}
