package com.arieldavid.gymapplication.ui.racha

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.arieldavid.gymapplication.SupabaseConfig
import com.arieldavid.gymapplication.local.Clase.EntradasHoy
import com.arieldavid.gymapplication.local.database.DatabaseProvider
import com.arieldavid.gymapplication.local.entity.EntradaEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Interruptor del sistema de rachas.
 * En false: no se muestra la chip ni se sincroniza nada, pero todo el
 * código queda listo. Para reactivarlo más tarde, ponerlo en true.
 */
const val RACHAS_ACTIVAS = false

object Racha {

    /**
     * Días consecutivos. Si hoy todavía no se entró, la racha se mide
     * hasta ayer: abrir la app a la mañana no corta nada.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun calcular(fechas: List<String>, hoy: LocalDate = LocalDate.now()): Int {

        val dias = fechas
            .mapNotNull {
                try {
                    LocalDate.parse(it.take(10))
                } catch (e: Exception) {
                    null
                }
            }
            .toSet()

        if (dias.isEmpty()) return 0

        var dia = if (dias.contains(hoy)) hoy else hoy.minusDays(1)

        var racha = 0

        while (dias.contains(dia)) {
            racha++
            dia = dia.minusDays(1)
        }

        return racha
    }
}

object RachaRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    /** Suma el día de hoy a las entradas locales. */
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun registrarHoy(context: Context) = withContext(Dispatchers.IO) {

        DatabaseProvider
            .getDatabase(context)
            .entradaDAO()
            .insert(EntradaEntity(LocalDate.now().toString()))
    }

    /** Racha con lo guardado en el celular: funciona sin internet. */
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun rachaLocal(context: Context): Int = withContext(Dispatchers.IO) {

        Racha.calcular(
            DatabaseProvider.getDatabase(context).entradaDAO().getRecent()
        )
    }

    /**
     * Trae el historial de entradas de Supabase (últimos ~120 días) y lo
     * guarda en Room. Devuelve false si no se pudo sincronizar: la racha
     * se sigue mostrando con lo que hay en el celular.
     */
    suspend fun sincronizar(
        context: Context,
        token: String,
        idCliente: String
    ): Boolean = withContext(Dispatchers.IO) {

        try {

            val request = Request.Builder()
                .url(
                    "${SupabaseConfig.URL}/rest/v1/Entradas" +
                            "?id_clientes=eq.$idCliente" +
                            "&select=fecha_hora" +
                            "&order=fecha_hora.desc" +
                            "&limit=120"
                )
                .addHeader("apikey", SupabaseConfig.API_KEY)
                .addHeader("Authorization", "Bearer $token")
                .build()

            val response = client.newCall(request).execute()

            if (!response.isSuccessful) return@withContext false

            val body = response.body?.string() ?: return@withContext false

            val fechas =
                Json { ignoreUnknownKeys = true }
                    .decodeFromString<List<EntradasHoy>>(body)
                    .map { it.fecha_hora.take(10) }
                    .filter { it.length == 10 }

            DatabaseProvider
                .getDatabase(context)
                .entradaDAO()
                .insertAll(fechas.map { EntradaEntity(it) })

            true

        } catch (e: Exception) {

            Log.d("RACHA", "Historial no sincronizado: ${e.message}")

            false
        }
    }
}
