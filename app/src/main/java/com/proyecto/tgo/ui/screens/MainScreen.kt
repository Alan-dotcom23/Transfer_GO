package com.proyecto.tgo.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.proyecto.tgo.model.MenuSeccion
import com.proyecto.tgo.model.RolUsuario
import com.proyecto.tgo.ui.components.AppDrawer
import com.proyecto.tgo.ui.components.GestionLinceDialog
import com.proyecto.tgo.viewmodel.AuthViewModel
import com.proyecto.tgo.viewmodel.ViajeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ViajeViewModel = viewModel(),
    onCerrarSesion: () -> Unit = {},
    authViewModel: AuthViewModel
) {
    val seccionActual by viewModel.seccionActual.collectAsStateWithLifecycle<MenuSeccion>()
    val mensajeUsuario by viewModel.mensajeUsuario.collectAsStateWithLifecycle<String?>()
    val viajes by viewModel.viajes.collectAsStateWithLifecycle()
    val capacidad by viewModel.capacidadVehiculo.collectAsStateWithLifecycle<Int>()
    val diasDescanso by viewModel.diasDescanso.collectAsStateWithLifecycle()
    val estaConectado by viewModel.estaConectado.collectAsStateWithLifecycle<Boolean>()
    val pendientes by viewModel.operacionesPendientes.collectAsStateWithLifecycle()
    val rolAuth by authViewModel.rolActual.collectAsStateWithLifecycle<RolUsuario>()

    var mostrarGestion by remember { mutableStateOf(false) }

    LaunchedEffect(rolAuth) {
        viewModel.cambiarRol(rolAuth)
    }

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
                    title = {
                        Column {
                            Text(seccionActual.titulo)
                            Text(
                                text = rolAuth.etiqueta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.sincronizarConApi() }) {
                            Icon(Icons.Default.Sync, contentDescription = "Sincronizar API Lince")
                        }
                        IconButton(onClick = { mostrarGestion = true }) {
                            Icon(Icons.Default.Build, contentDescription = "Gestión operativa")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Column(modifier = Modifier.padding(paddingValues)) {
                if (!estaConectado || pendientes.isNotEmpty()) {
                    Surface(
                        color = if (!estaConectado) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (!estaConectado) {
                                    "Modo offline · ${pendientes.size} cambio(s) en cola local"
                                } else {
                                    "${pendientes.size} cambio(s) pendientes de sincronizar"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (pendientes.isNotEmpty()) {
                                TextButton(onClick = { viewModel.sincronizarPendientes() }) {
                                    Text("Sincronizar")
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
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
                        MenuSeccion.MAPA -> {
                            val viajeActivo = viajes.firstOrNull { it.estado.activo } ?: viajes.firstOrNull()
                            MapaScreen(
                                viajeActivo = viajeActivo,
                                onCheckInGps = { lat, lon, bloquear ->
                                    viajeActivo?.let {
                                        viewModel.registrarCheckInGps(
                                            id = it.id,
                                            latActual = lat,
                                            lonActual = lon,
                                            bloquearFueraDeRadio = bloquear
                                        )
                                    }
                                }
                            )
                        }
                        MenuSeccion.REPORTE -> ReporteScreen(viajes = viajes)
                        MenuSeccion.DISPONIBILIDAD -> DisponibilidadScreen(
                            diasDescanso = diasDescanso,
                            onBloquear = viewModel::bloquearDia,
                            onDesbloquear = viewModel::desbloquearDia
                        )
                        MenuSeccion.PERFIL -> PerfilScreen(
                            capacidadGuardada = capacidad,
                            onGuardarCapacidad = viewModel::cambiarCapacidad,
                            viewModel = authViewModel,
                            onCerrarSesion = onCerrarSesion
                        )
                    }
                }
            }
        }
    }

    if (mostrarGestion) {
        GestionLinceDialog(
            viajes = viajes,
            rolActual = rolAuth,
            onDismiss = { mostrarGestion = false },
            onRegistrarBitacora = viewModel::registrarBitacora,
            onActualizarVuelo = viewModel::actualizarVuelo,
            onRegistrarCorreo = viewModel::registrarCorreoPreparado,
            onReasignar = viewModel::reasignarServicio
        )
    }
}