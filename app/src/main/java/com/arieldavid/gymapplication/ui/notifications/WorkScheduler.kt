package com.arieldavid.gymapplication.ui.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.arieldavid.gymapplication.workers.NotificacionWorker
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object WorkScheduler {

    /**
     * Deja programado UN aviso para las próximas 9:00.
     *
     * El propio worker se vuelve a programar para el día siguiente al
     * terminar, así el aviso cae siempre a la misma hora. Un trabajo
     * periódico sin flex, en cambio, puede terminar ejecutándose a
     * cualquier hora del día.
     *
     * El nombre único lleva la fecha objetivo y la política es KEEP:
     * si ya existe un aviso pendiente para ese día, no se cancela ni
     * se duplica aunque la app se abra varias veces.
     */
    fun schedule(context: Context) {

        val ahora = LocalDateTime.now()

        var proxima = ahora.withHour(9)
            .withMinute(0)
            .withSecond(0)
            .withNano(0)

        if (!ahora.isBefore(proxima)) {
            proxima = proxima.plusDays(1)
        }

        val nombre = "altapinta_notif_" + proxima.toLocalDate()

        val delay =
            Duration.between(ahora, proxima).toMinutes()

        val request =
            OneTimeWorkRequestBuilder<NotificacionWorker>()
                .setInitialDelay(
                    delay.coerceAtLeast(1),
                    TimeUnit.MINUTES
                )
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                nombre,
                ExistingWorkPolicy.KEEP,
                request
            )
    }
}
