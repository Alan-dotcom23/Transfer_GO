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
fun enviarCorreoResumenAcademico(
    context: android.content.Context,
    destinatario: String = "coordinacion.demo@southbound-academico.cl",
    asunto: String,
    cuerpo: String
) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
        data = android.net.Uri.parse("mailto:")
        putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(destinatario))
        putExtra(android.content.Intent.EXTRA_SUBJECT, asunto)
        putExtra(android.content.Intent.EXTRA_TEXT, cuerpo)
    }
    val chooser = android.content.Intent.createChooser(intent, "Enviar resumen académico")
    context.startActivity(chooser)
}