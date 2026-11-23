package com.proyecto.tgo.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.tgo.model.MenuSeccion
import com.proyecto.tgo.ui.components.AppDrawer
import com.proyecto.tgo.viewmodel.ViajeViewModel
import com.proyecto.tgo.viewmodel.AuthViewModel // <-- Importamos el AuthViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ViajeViewModel = viewModel(),
    onCerrarSesion: () -> Unit = {},
    authViewModel: AuthViewModel // <-- Le cambiamos el nombre aquí para evitar conflicto
) {
    val seccionActual by viewModel.seccionActual.collectAsStateWithLifecycle()
    val mensajeUsuario by viewModel.mensajeUsuario.collectAsStateWithLifecycle()
    val viajes by viewModel.viajes.collectAsStateWithLifecycle()
    val capacidad by viewModel.capacidadVehiculo.collectAsStateWithLifecycle()
    val diasDescanso by viewModel.diasDescanso.collectAsStateWithLifecycle()

    // Permiso de notificaciones (Android 13+) para los recordatorios de viajes aceptados
    val context = LocalContext.current
    val permisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(mensajeUsuario) {
        mensajeUsuario?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.limpiarMensaje()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // En el mapa se desactiva el gesto lateral para no chocar con el desplazamiento del mapa
        gesturesEnabled = seccionActual != MenuSeccion.MAPA,
        drawerContent = {
            AppDrawer(
                seccionSeleccionada = seccionActual,
                onSeccionSeleccionada = { nuevaSeccion ->
                    viewModel.cambiarSeccion(nuevaSeccion)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(seccionActual.titulo) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (seccionActual) {
                    MenuSeccion.HOY -> HoyScreen(
                        viajes = viajes,
                        onAvanzar = viewModel::avanzarEstado,
                        onCancelar = viewModel::cancelarViaje,
                        onVerDisponibles = { viewModel.cambiarSeccion(MenuSeccion.BOLSA) }
                    )
                    MenuSeccion.BOLSA -> BolsaScreen(
                        viajes = viajes,
                        capacidad = capacidad,
                        diasDescanso = diasDescanso,
                        onAceptar = viewModel::aceptarViaje
                    )
                    MenuSeccion.MIS_VIAJES -> MisViajesScreen(
                        viajes = viajes,
                        onAvanzar = viewModel::avanzarEstado,
                        onCancelar = viewModel::cancelarViaje
                    )
                    MenuSeccion.MAPA -> MapaScreen()
                    MenuSeccion.REPORTE -> ReporteScreen(viajes = viajes)
                    MenuSeccion.DISPONIBILIDAD -> DisponibilidadScreen(
                        diasDescanso = diasDescanso,
                        onBloquear = viewModel::bloquearDia,
                        onDesbloquear = viewModel::desbloquearDia
                    )
                    MenuSeccion.PERFIL -> PerfilScreen(
                        capacidadGuardada = capacidad,
                        onGuardarCapacidad = viewModel::cambiarCapacidad,
                        viewModel = authViewModel, // <-- Aquí pasamos el authViewModel a PerfilScreen
                        onCerrarSesion = onCerrarSesion
                    )
                }
            }
        }
    }
}