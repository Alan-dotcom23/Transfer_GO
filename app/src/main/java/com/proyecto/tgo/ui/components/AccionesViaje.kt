package com.proyecto.tgo.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.EstadoViaje
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.util.abrirNavegacion
import com.proyecto.tgo.util.marcarTelefono

/**
 * Botones de un viaje ya tomado: llamar, navegar, cancelar (solo si aún no sale)
 * y el botón principal que avanza al siguiente estado del flujo.
 */
@Composable
fun RowScope.AccionesViaje(
    viaje: Viaje,
    onAvanzar: () -> Unit,
    onCancelar: () -> Unit
) {
    val context = LocalContext.current

    if (viaje.estado == EstadoViaje.ACEPTADO) {
        TextButton(onClick = onCancelar) {
            Text("Cancelar", color = MaterialTheme.colorScheme.error)
        }
    }

    if (viaje.estado != EstadoViaje.FINALIZADO) {
        FilledTonalIconButton(
            onClick = { marcarTelefono(context, viaje.telefono) },
            modifier = Modifier.size(44.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Default.Call, contentDescription = "Llamar al cliente", modifier = Modifier.size(20.dp))
        }
    }

    if (viaje.estado.enEjecucion) {
        FilledTonalIconButton(
            onClick = { abrirNavegacion(context, viaje.lugarDeNavegacion) },
            modifier = Modifier.size(44.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Default.Navigation, contentDescription = "Navegar", modifier = Modifier.size(20.dp))
        }
    }

    viaje.estado.textoAccion?.let { texto ->
        Button(onClick = onAvanzar, shape = RoundedCornerShape(12.dp)) {
            Text(texto, fontWeight = FontWeight.SemiBold)
        }
    }

    if (viaje.estado == EstadoViaje.FINALIZADO) {
        Icon(
            Icons.Default.CheckCircle, contentDescription = "Finalizado",
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp)
        )
    }
}
