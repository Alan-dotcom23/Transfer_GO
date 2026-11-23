package com.proyecto.tgo.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.ui.graphics.vector.ImageVector

enum class MenuSeccion(val titulo: String, val icono: ImageVector) {
    HOY("Hoy", Icons.Default.Today),
    BOLSA("Viajes disponibles", Icons.Default.Inbox),
    MIS_VIAJES("Mis viajes", Icons.Default.DirectionsCar),
    MAPA("Mapa", Icons.Default.Map),
    REPORTE("Reporte de viajes", Icons.Default.Assessment),
    DISPONIBILIDAD("Días de descanso", Icons.Default.EventBusy),
    PERFIL("Mi Perfil", Icons.Default.Person)
}
