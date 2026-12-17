package com.arieldavid.gymapplication.local.QrLocal

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object WifiLocal {

    /**
     * Devuelve la red WiFi del teléfono, aunque Android esté usando los
     * datos móviles como red principal. Pasa cuando la WiFi del gimnasio
     * no tiene internet: el sistema la deja conectada pero enruta el
     * tráfico por los datos, y las peticiones al servidor local
     * (192.168.x.x) nunca salen por la WiFi y fallan.
     */
    fun obtenerRedWifi(context: Context): Network? {

        val cm = context.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        // 1. WiFi con internet validado
        for (red in cm.allNetworks) {

            val caps = cm.getNetworkCapabilities(red) ?: continue

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) {
                return red
            }
        }

        // 2. Cualquier WiFi (aunque no tenga internet: el servidor local)
        for (red in cm.allNetworks) {

            val caps = cm.getNetworkCapabilities(red) ?: continue

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return red
            }
        }

        return null
    }

    /**
     * OkHttpClient con los sockets atados a la red WiFi si hay una,
     * para que el tráfico al servidor local no se vaya por los datos
     * móviles cuando el sistema los eligió como red principal.
     */
    fun crearClienteLocal(
        context: Context,
        connectMs: Long = 1500,
        readMs: Long = 3000
    ): OkHttpClient {

        val builder = OkHttpClient.Builder()
            .connectTimeout(connectMs, TimeUnit.MILLISECONDS)
            .readTimeout(readMs, TimeUnit.MILLISECONDS)

        val red = obtenerRedWifi(context)

        if (red != null) {
            builder.socketFactory(red.socketFactory)
            Log.d("WIFI_LOCAL", "Cliente local atado a la red WiFi")
        } else {
            Log.d("WIFI_LOCAL", "Sin red WiFi: cliente con la red por defecto")
        }

        return builder.build()
    }
}
