package com.arieldavid.gymapplication.ui.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Vuelve a programar el aviso de pago tras un reinicio del teléfono.
 * Usa KEEP, así que si WorkManager ya tenía el aviso de hoy pendiente,
 * no se cancela ni se retrasa.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {

            WorkScheduler.schedule(context)
        }
    }
}
