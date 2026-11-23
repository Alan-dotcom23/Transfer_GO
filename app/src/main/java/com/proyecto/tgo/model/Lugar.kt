package com.proyecto.tgo.model

/** Un punto del mapa con sus coordenadas reales (se usa para el clima y la navegación). */
data class Lugar(
    val nombre: String,
    val lat: Double,
    val lon: Double
)

/** Lugares conocidos de la zona. Cuando exista una BD, esto vendrá de ahí. */
object Lugares {
    val Tepual = Lugar("Aeropuerto El Tepual", -41.4388, -73.0940)
    val PuertoMonttCentro = Lugar("Centro de Puerto Montt", -41.4693, -72.9424)
    val TerminalBuses = Lugar("Terminal de Buses Puerto Montt", -41.4680, -72.9560)
    val PuertoVaras = Lugar("Puerto Varas Centro", -41.3195, -72.9854)
    val HotelLago = Lugar("Hotel Cabaña del Lago, Puerto Varas", -41.3170, -72.9800)
    val Frutillar = Lugar("Frutillar", -41.1260, -73.0600)
    val Petrohue = Lugar("Saltos del Petrohué", -41.1667, -72.4333)
    val Antillanca = Lugar("Centro de Ski Antillanca", -40.7790, -72.2000)
    val Castro = Lugar("Centro de Castro", -42.4800, -73.7640)
    val Cucao = Lugar("Cucao", -42.6360, -74.1090)
}
