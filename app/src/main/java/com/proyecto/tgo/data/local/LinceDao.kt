package com.proyecto.tgo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LinceDao {
    @Query("SELECT * FROM viajes ORDER BY id ASC")
    fun observarViajes(): Flow<List<ViajeEntity>>

    @Query("SELECT COUNT(*) FROM viajes")
    suspend fun contarViajes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarViaje(entity: ViajeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarViajes(entities: List<ViajeEntity>)

    @Query("SELECT * FROM cola_pendiente WHERE sincronizada = 0 ORDER BY id DESC")
    fun observarPendientes(): Flow<List<OperacionPendienteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun encolarOperacion(op: OperacionPendienteEntity)

    @Query("UPDATE cola_pendiente SET sincronizada = 1 WHERE sincronizada = 0")
    suspend fun marcarPendientesSincronizadas()

    @Query("UPDATE viajes SET pendienteSincronizacion = 0 WHERE pendienteSincronizacion = 1")
    suspend fun limpiarFlagPendienteViajes()
}