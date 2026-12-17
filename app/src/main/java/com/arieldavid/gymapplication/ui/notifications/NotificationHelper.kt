package com.arieldavid.gymapplication.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.arieldavid.gymapplication.R

object NotificationHelper {

    const val CHANNEL_ID = "pagos"

    fun createChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de Pago",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos sobre el vencimiento de tu membresía"
            }

            val manager =
                context.getSystemService(
                    NotificationManager::class.java
                )

            manager.createNotificationChannel(channel)
        }
    }

    fun mostrarNotificacion(
        context: Context,
        titulo: String,
        mensaje: String
    ) {
        Log.d("NOTIFICATION", "Intentando mostrar notificación")

        // Por si el worker corre sin que la app se haya abierto todavía
        // (ej. tras un reinicio): sin canal, Android 8+ descarta la notificación.
        createChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        // Al tocar la notificación se abre la app
        val abrirApp =
            context.packageManager.getLaunchIntentForPackage(context.packageName)

        val pending = abrirApp?.let {

            PendingIntent.getActivity(
                context,
                0,
                it,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setColor(ContextCompat.getColor(context, R.color.verde_marca))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply {
                if (pending != null) setContentIntent(pending)
            }
            .build()

        NotificationManagerCompat.from(context)
            .notify(
                System.currentTimeMillis().toInt(),
                notification
            )
    }
}