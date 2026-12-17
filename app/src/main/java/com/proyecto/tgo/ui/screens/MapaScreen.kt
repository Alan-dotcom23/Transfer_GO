package com.proyecto.tgo.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.proyecto.tgo.model.Lugares
import com.proyecto.tgo.model.Viaje
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun MapaScreen(
    viajeActivo: Viaje? = null,
    onCheckInGps: (lat: Double?, lon: Double?, bloquearFuera: Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Configuración inicial de osmdroid
    LaunchedEffect(Unit) {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = context.packageName
    }

    var tienePermisoUbicacion by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var bloquearFueraDeRadio by remember { mutableStateOf(false) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        tienePermisoUbicacion =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!tienePermisoUbicacion) {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val mapView = remember { MapView(context) }
    val locationOverlay = remember(mapView) {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    // Ciclo de vida del MapView
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            locationOverlay.disableMyLocation()
            mapView.onDetach()
        }
    }

    // Punto objetivo: origen del viaje activo o Aeropuerto El Tepual por defecto
    val puntoOrigen = viajeActivo?.origen ?: Lugares.Tepual
    val puntoDestino = viajeActivo?.destino
    val radioMetros = viajeActivo?.radioPermitidoMetros ?: 250.0

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                mapView.apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(15.0)
                }
            },
            update = { view ->
                view.overlays.clear()

                val geoOrigen = GeoPoint(puntoOrigen.lat, puntoOrigen.lon)
                view.controller.setCenter(geoOrigen)

                // Círculo visual del radio permitido para check-in GPS
                val circuloRadio = Polygon(view).apply {
                    points = Polygon.pointsAsCircle(geoOrigen, radioMetros)
                    fillPaint.color = AndroidColor.argb(45, 33, 150, 243)
                    outlinePaint.color = AndroidColor.rgb(25, 118, 210)
                    outlinePaint.strokeWidth = 3f
                    title = "Radio GPS permitido (${radioMetros.toInt()} m)"
                }
                view.overlays.add(circuloRadio)

                // Marcador de punto de recogida / pickup
                val marcadorOrigen = Marker(view).apply {
                    position = geoOrigen
                    title = puntoOrigen.nombre
                    snippet = viajeActivo?.let {
                        "${it.id} (${it.tipoServicio.codigo}) · Radio ${radioMetros.toInt()} m"
                    } ?: "Punto de recogida"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                view.overlays.add(marcadorOrigen)

                // Marcador de destino y línea de ruta si hay viaje activo
                if (puntoDestino != null) {
                    val geoDestino = GeoPoint(puntoDestino.lat, puntoDestino.lon)
                    val marcadorDestino = Marker(view).apply {
                        position = geoDestino
                        title = puntoDestino.nombre
                        snippet = "Destino del servicio"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(marcadorDestino)

                    val lineaRuta = Polyline(view).apply {
                        setPoints(listOf(geoOrigen, geoDestino))
                        outlinePaint.color = AndroidColor.rgb(0, 121, 107)
                        outlinePaint.strokeWidth = 6f
                    }
                    view.overlays.add(lineaRuta)
                }

                // Capa de ubicación real del dispositivo si el permiso fue concedido
                if (tienePermisoUbicacion) {
                    locationOverlay.enableMyLocation()
                    view.overlays.add(locationOverlay)
                }

                view.invalidate()
            }
        )

        // Banner superior si no hay permisos de ubicación
        if (!tienePermisoUbicacion) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(12.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Permiso de GPS desactivado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            requestPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    ) {
                        Text("Activar")
                    }
                }
            }
        }

        // Panel inferior de validación de Check-in GPS
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = viajeActivo?.let {
                        "Servicio ${it.id} (${it.tipoServicio.codigo}) · ${it.origen.nombre}"
                    } ?: "Punto de referencia: ${puntoOrigen.nombre}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = viajeActivo?.let {
                        "Estado GPS: ${it.estadoCheckInGps.etiqueta}" +
                                (it.distanciaCheckInMetros?.let { d -> " (${d.toInt()} m)" } ?: "")
                    } ?: "Selecciona un servicio activo para validar check-in por radio (${radioMetros.toInt()} m).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (viajeActivo != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bloquear si está fuera de radio",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Switch(
                            checked = bloquearFueraDeRadio,
                            onCheckedChange = { bloquearFueraDeRadio = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val real = locationOverlay.myLocation
                                if (real != null) {
                                    onCheckInGps(real.latitude, real.longitude, bloquearFueraDeRadio)
                                } else {
                                    // Si el emulador no tiene fix GPS, usa el punto exacto para demo
                                    onCheckInGps(puntoOrigen.lat, puntoOrigen.lon, bloquearFueraDeRadio)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Check-in GPS")
                        }

                        OutlinedButton(
                            onClick = {
                                // Simula ubicación a ~1.3 km fuera del radio para demostrar bloqueo/observación
                                onCheckInGps(
                                    puntoOrigen.lat + 0.012,
                                    puntoOrigen.lon + 0.012,
                                    bloquearFueraDeRadio
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Fuera de radio")
                        }
                    }
                }
            }
        }
    }
}