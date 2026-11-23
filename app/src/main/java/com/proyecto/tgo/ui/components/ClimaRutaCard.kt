package com.proyecto.tgo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.Lugar
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.repository.ClimaPunto
import com.proyecto.tgo.repository.ClimaRepository
import java.time.LocalDateTime

/**
 * Clima de TODA la ruta: origen y destino a la hora del viaje.
 * Así el conductor sabe qué se va a encontrar allá (nieve, lluvia, frío) antes de salir.
 */
@Composable
fun ClimaRutaCard(viaje: Viaje, modifier: Modifier = Modifier) {
    if (!ClimaRepository.tieneApiKey) {
        Text(
            text = "Clima no disponible: falta OPENWEATHER_API_KEY en local.properties",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = modifier
        )
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Clima de la ruta a las ${viaje.hora}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PuntoClima(titulo = "Origen", lugar = viaje.origen, momento = viaje.inicio)
                PuntoClima(titulo = "Destino", lugar = viaje.destino, momento = viaje.finEstimado)
            }
        }
    }
}

@Composable
private fun RowScope.PuntoClima(titulo: String, lugar: Lugar, momento: LocalDateTime) {
    var clima by remember(lugar, momento) { mutableStateOf<ClimaPunto?>(null) }
    var fallo by remember(lugar, momento) { mutableStateOf(false) }

    LaunchedEffect(lugar, momento) {
        val resultado = ClimaRepository.climaEn(lugar, momento)
        clima = resultado
        fallo = resultado == null
    }

    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
        when {
            clima != null -> {
                val c = clima!!
                Text(
                    text = "${c.emoji} ${c.temperatura}°C",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = c.descripcion.replaceFirstChar { it.uppercase() } +
                            if (c.esPronostico) "" else " (ahora)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            fallo -> Text(
                text = "Sin datos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            else -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        }
    }
}
