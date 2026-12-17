package com.proyecto.tgo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "viajes")
data class ViajeEntity(
    @PrimaryKey val id: String,
    val payloadJson: String,
    val pendienteSincronizacion: Boolean = false,
    val ultimaActualizacionMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cola_pendiente")
data class OperacionPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val viajeId: String,
    val tipoOperacion: String,
    val detalle: String,
    val fechaHoraIso: String,
    val sincronizada: Boolean = false
)