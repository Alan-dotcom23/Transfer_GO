package com.proyecto.tgo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.EstadoCheckInGps
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.Viaje
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("EEE dd/MM", Locale("es", "CL"))

fun textoFecha(fecha: LocalDate): String = when (fecha) {
    LocalDate.now() -> "Hoy"
    LocalDate.now().plusDays(1) -> "Mañana"
    else -> fecha.format(FORMATO_FECHA).replaceFirstChar { it.uppercase() }
}

@Composable
fun ViajeCard(
    viaje: Viaje,
    modifier: Modifier = Modifier,
    mostrarClima: Boolean = true,
    avisoExtra: String? = null,
    acciones: @Composable RowScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${textoFecha(viaje.fecha)} ·${viaje.hora}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${viaje.id} · ${viaje.tipoServicio.codigo} (${viaje.tipoServicio.etiqueta})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                EstadoBadge(viaje.estado)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            RutaVisual(origen = viaje.origen.nombre, destino = viaje.destino.nombre)

            // Cliente, cantidad de pasajeros e idiomas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Person, contentDescription = null,
                        modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(viaje.cliente, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Groups, contentDescription = null,
                        modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("${viaje.cantidadPasajerosReal} pax", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Language, contentDescription = null,
                    modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Idiomas: ${viaje.idiomasConsolidados.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (viaje.listaPasajeros.isNotEmpty()) {
                Text(
                    text = "Pasajeros: " + viaje.listaPasajeros.joinToString(" · ") {
                        "${it.nombre} (${it.idiomas.joinToString("/")})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Recurso y guía asignados
            val asignacion = buildList {
                viaje.recursoAsignado?.let { add("Recurso: $it") }
                viaje.guiaAsignado?.let { add("Guía: $it") }
            }
            if (asignacion.isNotEmpty()) {
                Text(
                    text = asignacion.joinToString(" | "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            // Información de vuelo (si es traslado de aeropuerto)
            viaje.infoVuelo?.let { vuelo ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Flight, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (vuelo.tieneRetraso) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Vuelo ${vuelo.codigoVuelo} ·${vuelo.horaActualizada}" +
                                if (vuelo.tieneRetraso) " (Retraso +${vuelo.retrasoMinutos} min)" else " (A tiempo)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (vuelo.tieneRetraso) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (vuelo.tieneRetraso) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            // Estado GPS y bandera offline si aplican
            if (viaje.estadoCheckInGps != EstadoCheckInGps.NO_REGISTRADO || viaje.pendienteSincronizacion) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viaje.estadoCheckInGps != EstadoCheckInGps.NO_REGISTRADO) {
                        Text(
                            text = "GPS: ${viaje.estadoCheckInGps.etiqueta}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (viaje.pendienteSincronizacion) {
                        Text(
                            text = "• Pendiente sync offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            viaje.observacion?.let {
                Text(
                    text = "Nota: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (mostrarClima) ClimaRutaCard(viaje)

            avisoExtra?.let {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = it,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = acciones
            )
        }
    }
}

@Composable
fun RutaVisual(origen: String, destino: String) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(12.dp))
            Text(origen, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.LocationOn, contentDescription = null,
                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(destino, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun EstadoBadge(estado: EstadoViaje) {
    val (fondo, texto) = when (estado) {
        EstadoViaje.DISPONIBLE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        EstadoViaje.ACEPTADO -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        EstadoViaje.EN_CAMINO, EstadoViaje.EN_PUNTO, EstadoViaje.A_BORDO ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        EstadoViaje.FINALIZADO -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = fondo, shape = RoundedCornerShape(10.dp)) {
        Text(
            text = estado.etiqueta,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = texto
        )
    }
}

@Composable
fun EstadoVacio(titulo: String, detalle: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.size(4.dp))
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}