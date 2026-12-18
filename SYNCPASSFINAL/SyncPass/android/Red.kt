package com.example.syncpass

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object Config {
    const val BASE_URL = "http://10.0.2.2:8080/"
}

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginDto): Response<UsuarioDto>

    @POST("api/sync")
    suspend fun subir(@Body datos: SyncRequest): Response<SyncResponse>

    @GET("api/sync/descarga")
    suspend fun descargar(@Query("desde") desde: Long): Response<DescargaResponse>
}

object Api {
    private val cliente = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val servicio: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(Config.BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

object Sincronizador {

    suspend fun loginRemoto(baseDatos: BaseDatos, correo: String, clave: String): Usuario? =
        withContext(Dispatchers.IO) {
            try {
                val respuesta = Api.servicio.login(LoginDto(correo.lowercase(), clave))
                val usuario = respuesta.body()
                if (respuesta.isSuccessful && usuario != null) {
                    baseDatos.guardarUsuarioDescargado(usuario)
                    Usuario(usuario.nombre, usuario.correo, usuario.rol)
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }

    suspend fun sincronizar(baseDatos: BaseDatos, context: Context): String =
        withContext(Dispatchers.IO) {
            try {
                val pendientes = baseDatos.obtenerPendientes()
                val total = pendientes.usuarios.size +
                        pendientes.eventos.size +
                        pendientes.asignaciones.size +
                        pendientes.asistencias.size +
                        pendientes.encuestas.size

                if (total > 0) {
                    val respuesta = Api.servicio.subir(pendientes)
                    if (!respuesta.isSuccessful) {
                        return@withContext "Error del servidor (${respuesta.code()}). Los datos siguen pendientes"
                    }
                    baseDatos.marcarSincronizados(pendientes)
                }

                val prefs = context.getSharedPreferences("syncpass", Context.MODE_PRIVATE)
                val desde = prefs.getLong("ultima_sync", 0L)
                val descarga = Api.servicio.descargar(desde)
                val cuerpo = descarga.body()
                var nuevoDesde = desde
                if (descarga.isSuccessful && cuerpo != null) {
                    baseDatos.guardarDescarga(cuerpo)
                    nuevoDesde = cuerpo.serverTime
                }
                prefs.edit()
                    .putLong("ultima_sync", nuevoDesde)
                    .putLong("ultima_hora", System.currentTimeMillis())
                    .apply()

                "Sincronización completa. Registros enviados: $total"
            } catch (e: Exception) {
                "Sin conexión con el servidor. Los datos siguen guardados en el teléfono"
            }
        }
}
