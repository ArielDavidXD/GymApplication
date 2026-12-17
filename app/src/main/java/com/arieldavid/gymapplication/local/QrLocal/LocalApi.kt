package com.arieldavid.gymapplication.local.QrLocal

import android.content.Context
import android.util.Log
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object LocalApi {

    private var service: LocalApiService? = null

    fun actualizarIp(context: Context, ip: String) {

        val baseUrl = "http://$ip:8080/"

        // Atado a la WiFi local: funciona aunque los datos móviles
        // sean la red principal del teléfono.
        val cliente = WifiLocal.crearClienteLocal(context)

        service = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LocalApiService::class.java)
        Log.d("SPRING", "BASE_URL = $baseUrl")
    }

    fun getService(): LocalApiService {

        return service
            ?: error("Servidor no inicializado")
    }

}object LocalQrRepository {

    suspend fun procesarQR(
        qr: String,
        idCliente: String
    ): QrResponse {

        return LocalApi
            .getService()
            .procesarQR(QrRequest(qr, idCliente))
    }
}
