package com.proyecto.tgo.model

/**
 * Flujo de un viaje:
 * DISPONIBLE → ACEPTADO → EN_CAMINO → EN_PUNTO → A_BORDO → FINALIZADO
 */
enum class EstadoViaje(val etiqueta: String) {
    DISPONIBLE("Disponible"),
    ACEPTADO("Aceptado"),
    EN_CAMINO("En camino"),
    EN_PUNTO("En el punto"),
    A_BORDO("Cliente a bordo"),
    FINALIZADO("Finalizado");

    /** Siguiente estado dentro del flujo (null si no hay avance posible). */
    fun siguiente(): EstadoViaje? = when (this) {
        ACEPTADO -> EN_CAMINO
        EN_CAMINO -> EN_PUNTO
        EN_PUNTO -> A_BORDO
        A_BORDO -> FINALIZADO
        else -> null
    }

    /** Texto del botón que lleva al siguiente estado. */
    val textoAccion: String?
        get() = when (this) {
            ACEPTADO -> "Voy en camino"
            EN_CAMINO -> "Llegué al punto"
            EN_PUNTO -> "Cliente a bordo"
            A_BORDO -> "Finalizar viaje"
            else -> null
        }

    /** El viaje está en ejecución (el conductor ya salió y aún no termina). */
    val enEjecucion: Boolean
        get() = this == EN_CAMINO || this == EN_PUNTO || this == A_BORDO

    /** El viaje es del conductor y todavía no termina. */
    val activo: Boolean
        get() = this == ACEPTADO || enEjecucion
}
