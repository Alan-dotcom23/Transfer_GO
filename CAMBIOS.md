# Cambios realizados en Transfer GO (versión 2: lógica del conductor)

Todo funciona con datos de ejemplo en memoria (sin BD). Para conectar una BD solo hay que
reemplazar `repository/ViajeRepository.kt`; las pantallas no cambian.

## Lógica nueva
1. **Un solo modelo** (`model/Viaje.kt`, `EstadoViaje.kt`, `Lugar.kt`): se eliminaron los dos modelos y los dos
   estados duplicados. Todas las pantallas comparten `ViajeViewModel`.
2. **Bolsa de viajes** (menú "Viajes disponibles"): el conductor elige los viajes que los clientes ya agendaron.
   Ya no agenda "disponibilidad por hora".
3. **Solo viajes compatibles**: se ocultan los que superan la capacidad del vehículo (Perfil) y los que caen en un día de descanso.
4. **Sin cruces de horario**: no se puede aceptar un viaje que choque con otro ya tomado
   (duración estimada + 30 min de margen). Ver `model/ReglasViaje.kt`.
5. **Flujo del viaje**: Aceptado → Voy en camino → Llegué al punto → Cliente a bordo → Finalizar.
   Solo se puede salir el día del viaje y un conductor no puede tener dos viajes en ejecución.
   La navegación apunta al cliente y, cuando va a bordo, al destino.
6. **Clima de la ruta** (`ClimaRutaCard`): pronóstico en origen y destino a la hora del viaje (OpenWeather /forecast).
   Si el viaje está a más de 5 días muestra el clima actual.
7. **Recordatorio automático**: al aceptar un viaje se programa una notificación 1 hora antes. Se cancela al cancelar o salir.
8. **Pantalla "Hoy"**: próximo viaje con cuenta regresiva, clima de la ruta y botones de acción.
9. **Reporte de viajes** (sin ganancias): viajes, pasajeros, tiempo en ruta y puntualidad por período.
10. **Días de descanso**: reemplaza la antigua pantalla de disponibilidad (regla de 7 días de anticipación,
    y no permite bloquear un día que ya tiene un viaje aceptado).

## Otros
- Cerrar sesión funciona. La paleta TGO ahora se aplica al tema.
- Se eliminaron `ServicioListScreen`, `ServicioCard`, `IniciarViajeDialog`, `ClimaCard` y el repositorio/ViewModel antiguos.

## Versión 1
Menú de cajón con íconos, ícono de la app, tarjeta "Mi Vehículo", recursos nativos (cámara, GPS/mapa, teléfono,
mapas externos, AlarmManager + notificaciones).
