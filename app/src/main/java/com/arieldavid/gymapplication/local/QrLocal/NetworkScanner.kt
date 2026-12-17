package com.arieldavid.gymapplication.local.QrLocal

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object NetworkScanner {

    /**
     * Busca el servidor del gimnasio (IP guardada o escaneo de la subred)
     * y lo deja configurado en LocalApi y SpringRepository.
     * Devuelve true si hay servidor disponible.
     */
    suspend fun asegurarServidor(context: Context): Boolean {

        val ip = buscarServidor(context)
            ?: return false

        SpringRepository.actualizarIp(context, ip)
        LocalApi.actualizarIp(context, ip)
        Log.d("SCAN", "Servidor configurado: $ip")

        return true
    }

    private fun obtenerRed(): String {

        val interfaces = java.net.NetworkInterface.getNetworkInterfaces()

        while (interfaces.hasMoreElements()) {

            val network = interfaces.nextElement()

            if (!network.isUp || network.isLoopback) continue

            val direcciones = network.inetAddresses

            while (direcciones.hasMoreElements()) {

                val direccion = direcciones.nextElement()

                if (!direccion.isLoopbackAddress &&
                    direccion is java.net.Inet4Address
                ) {

                    val ip = direccion.hostAddress ?: continue

                    if (ip.startsWith("192.") ||
                        ip.startsWith("10.") ||
                        ip.startsWith("172.")
                    ) {

                        return ip.substringBeforeLast(".")
                    }
                }
            }
        }

        throw Exception("No se encontró una red local")
    }

    // Prueba UNA ip: true solo si /api/ping responde GYM_SERVER
    private fun probar(cliente: OkHttpClient, ip: String): Boolean {
        return try {
            val request = Request.Builder()
                .url("http://$ip:8080/api/ping")
                .build()

            cliente.newCall(request).execute().use { response ->
                response.isSuccessful &&
                        response.body?.string()?.trim() == "GYM_SERVER"
            }
        } catch (e: Exception) {
            false
        }
    }

    // Prueba las 254 ips en paralelo y devuelve la primera que responde
    private suspend fun escanear(cliente: OkHttpClient, red: String): String? = coroutineScope {

        val encontrado = CompletableDeferred<String?>()

        val tareas = (1..254).map { host ->
            launch(Dispatchers.IO) {
                val ip = "$red.$host"
                if (probar(cliente, ip)) {
                    encontrado.complete(ip)
                }
            }
        }

        // Si terminan todas sin éxito, se completa con null
        launch {
            tareas.joinAll()
            encontrado.complete(null)
        }

        val resultado = encontrado.await()

        // Ya tenemos respuesta: no hace falta seguir probando
        coroutineContext.cancelChildren()

        resultado
    }

    /**
     * Solo prueba la IP guardada (un pedido rapido, sin escanear la subred).
     * Sirve para refrescos periodicos: si el servidor esta apagado
     * no conviene escanear la red cada pocos segundos.
     * Devuelve la IP si responde, o null.
     */
    suspend fun probarGuardada(context: Context): String? {

        val prefs = context.getSharedPreferences("server", Context.MODE_PRIVATE)
        val guardada = prefs.getString("server_ip", null) ?: return null

        // Atado a la WiFi local: funciona aunque los datos móviles
        // sean la red principal del teléfono.
        val cliente = WifiLocal.crearClienteLocal(context, 1000, 1000)

        return withContext(Dispatchers.IO) {
            if (probar(cliente, guardada)) guardada else null
        }
    }

    suspend fun buscarServidor(context: Context): String? {

        val prefs = context.getSharedPreferences("server", Context.MODE_PRIVATE)

        // Atado a la WiFi local: funciona aunque los datos móviles
        // sean la red principal del teléfono.
        val cliente = WifiLocal.crearClienteLocal(context, 1000, 1000)

        // 1. IP guardada
        val guardada = prefs.getString("server_ip", null)

        if (guardada != null) {
            val sigue = withContext(Dispatchers.IO) { probar(cliente, guardada) }
            if (sigue) {
                Log.d("SCAN", "IP guardada OK: $guardada")
                return guardada
            }
            Log.d("SCAN", "IP guardada $guardada ya no responde")
        }

        // 2. Escaneo de la subred
        val red = try {
            obtenerRed()
        } catch (e: Exception) {
            Log.d("SCAN", "Sin red local: ${e.message}")
            return null
        }

        Log.d("SCAN", "Escaneando $red.x")

        val ip = escanear(cliente, red)

        Log.d("SCAN", "Resultado=$ip")

        if (ip != null) {
            prefs.edit().putString("server_ip", ip).apply()
        }

        return ip
    }
}
