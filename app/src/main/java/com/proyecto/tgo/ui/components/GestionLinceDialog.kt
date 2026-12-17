package com.proyecto.tgo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proyecto.tgo.model.CategoriaBitacora
import com.proyecto.tgo.model.RolUsuario
import com.proyecto.tgo.model.Viaje
import com.proyecto.tgo.util.enviarCorreoResumenAcademico
import java.time.LocalTime

@Composable
fun GestionLinceDialog(
    viajes: List<Viaje>,
    rolActual: RolUsuario,
    onDismiss: () -> Unit,
    onRegistrarBitacora: (String, CategoriaBitacora, String, String?) -> Unit,
    onActualizarVuelo: (String, LocalTime, String) -> Unit,
    onRegistrarCorreo: (String, String, String) -> Unit,
    onReasignar: (String, String, String?) -> Unit
) {
    val context = LocalContext.current
    var viajeSeleccionado by remember(viajes) { mutableStateOf(viajes.firstOrNull()) }

    // Estados de formularios
    var categoria by remember { mutableStateOf(CategoriaBitacora.INCIDENCIA) }
    var descBitacora by remember { mutableStateOf("") }
    var evidencia by remember { mutableStateOf("foto_evidencia_demo.jpg") }
    var minutosRetraso by remember { mutableStateOf("30") }
    var motivoVuelo by remember { mutableStateOf("Congestión aérea") }
    var nuevoRecurso by remember { mutableStateOf("Van Demo 03") }
    var nuevoGuia by remember { mutableStateOf("Guía Demo 3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gestión Operativa · ${rolActual.etiqueta}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Servicio:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    viajes.take(4).forEach { v ->
                        FilterChip(
                            selected = viajeSeleccionado?.id == v.id,
                            onClick = { viajeSeleccionado = v },
                            label = { Text(v.id) }
                        )
                    }
                }

                val actual = viajeSeleccionado
                if (actual != null) {
                    // 1. Bitácora
                    HorizontalDivider()
                    Text("1. Registrar Bitácora / Incidencia", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            CategoriaBitacora.OPERACION,
                            CategoriaBitacora.RETRASO,
                            CategoriaBitacora.INCIDENCIA
                        ).forEach { cat ->
                            FilterChip(
                                selected = categoria == cat,
                                onClick = { categoria = cat },
                                label = { Text(cat.etiqueta.take(10)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = descBitacora,
                        onValueChange = { descBitacora = it },
                        label = { Text("Descripción obligatoria") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onRegistrarBitacora(actual.id, categoria, descBitacora, evidencia)
                            descBitacora = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar bitácora")
                    }

                    // 2. Vuelo + Correo
                    if (actual.esTrasladoAeropuerto) {
                        HorizontalDivider()
                        Text(
                            "2. Vuelo ${actual.infoVuelo?.codigoVuelo} (${actual.infoVuelo?.horaActualizada})",
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = minutosRetraso,
                            onValueChange = { minutosRetraso = it.filter(Char::isDigit) },
                            label = { Text("Minutos de retraso") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = motivoVuelo,
                            onValueChange = { motivoVuelo = it },
                            label = { Text("Motivo del retraso") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val baseHora = actual.infoVuelo?.horaOriginal ?: actual.hora
                                    val mins = minutosRetraso.toLongOrNull() ?: 0L
                                    onActualizarVuelo(actual.id, baseHora.plusMinutes(mins), motivoVuelo)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Actualizar vuelo")
                            }
                            OutlinedButton(
                                onClick = {
                                    val destinatario = "coordinacion.demo@southbound-academico.cl"
                                    val asunto = "Aviso Proyecto Lince · ${actual.id} (${actual.infoVuelo?.codigoVuelo})"
                                    val cuerpo = """
                                        Resumen académico de servicio ${actual.id} (${actual.tipoServicio.etiqueta})
                                        Cliente: ${actual.cliente} (${actual.cantidadPasajerosReal} pax)
                                        Vuelo: ${actual.infoVuelo?.codigoVuelo} · Nueva hora: ${actual.infoVuelo?.horaActualizada}
                                        Motivo: $motivoVuelo
                                    """.trimIndent()
                                    onRegistrarCorreo(actual.id, destinatario, asunto)
                                    enviarCorreoResumenAcademico(context, destinatario, asunto, cuerpo)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Enviar correo")
                            }
                        }
                    }

                    // 3. Reasignación (solo Coordinador)
                    if (rolActual == RolUsuario.COORDINADOR) {
                        HorizontalDivider()
                        Text("3. Reasignación (Coordinador)", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = nuevoRecurso,
                            onValueChange = { nuevoRecurso = it },
                            label = { Text("Nuevo recurso / vehículo") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nuevoGuia,
                            onValueChange = { nuevoGuia = it },
                            label = { Text("Nuevo guía") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onReasignar(actual.id, nuevoRecurso, nuevoGuia) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reasignar servicio")
                        }
                    }

                    // 4. Historial legible
                    HorizontalDivider()
                    Text("Historial del servicio (${actual.historial.size})", fontWeight = FontWeight.Bold)
                    if (actual.historial.isEmpty()) {
                        Text("Aún sin eventos registrados.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        actual.historial.takeLast(5).reversed().forEach { ev ->
                            Text(
                                text = "• [${ev.tipo.etiqueta}] ${ev.descripcion}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}