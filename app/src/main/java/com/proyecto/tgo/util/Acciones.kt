package com.proyecto.tgo.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.proyecto.tgo.model.Lugar

/** Abre el marcador del teléfono con el número (no requiere permisos). */
fun marcarTelefono(context: Context, telefono: String) {
    val numero = telefono.filter { it.isDigit() || it == '+' }
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero")))
    } catch (e: Exception) {
        Toast.makeText(context, "No se pudo abrir el marcador", Toast.LENGTH_SHORT).show()
    }
}

/** Abre la app de mapas con las coordenadas exactas del lugar. */
fun abrirNavegacion(context: Context, lugar: Lugar) {
    val uri = Uri.parse("geo:${lugar.lat},${lugar.lon}?q=${lugar.lat},${lugar.lon}(${Uri.encode(lugar.nombre)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: Exception) {
        Toast.makeText(context, "No hay una app de mapas instalada", Toast.LENGTH_SHORT).show()
    }
}
