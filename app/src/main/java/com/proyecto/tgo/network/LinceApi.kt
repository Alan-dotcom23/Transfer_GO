package com.proyecto.tgo.network

import com.proyecto.tgo.BuildConfig
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

data class ServicioLinceDto(
    val id: String,
    val tipo: String,          // "TR", "GS", "EX"
    val cliente: String,
    val fecha: String,         // "2026-12-16"
    val hora: String,          // "10:00"
    val pickup: String,
    val destino: String,
    val estado: String,
    val recursoAsignado: String? = null,
    val guiaAsignado: String? = null,
    val idiomas: List<String> = emptyList(),
    val cantidadPasajeros: Int = 1,
    val codigoVuelo: String? = null
)

data class RecursoLinceDto(
    val id: String,
    val nombre: String,
    val rol: String,           // "TRANSFER" o "GUIA"
    val idiomas: List<String> = emptyList(),
    val disponible: Boolean = true
)

data class ActualizacionEstadoDto(
    val estado: String,
    val observacion: String? = null
)

interface LinceApi {
    @GET("servicios")
    suspend fun obtenerServicios(): Response<List<ServicioLinceDto>>

    @GET("servicios/{id}")
    suspend fun obtenerDetalleServicio(@Path("id") id: String): Response<ServicioLinceDto>

    @GET("guias")
    suspend fun obtenerGuias(): Response<List<RecursoLinceDto>>

    @GET("transportistas")
    suspend fun obtenerTransportistas(): Response<List<RecursoLinceDto>>

    @PATCH("servicios/{id}/estado")
    suspend fun actualizarEstado(
        @Path("id") id: String,
        @Body body: ActualizacionEstadoDto
    ): Response<ServicioLinceDto>
}

object LinceRetrofitClient {
    val api: LinceApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.LINCE_API_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LinceApi::class.java)
    }
}