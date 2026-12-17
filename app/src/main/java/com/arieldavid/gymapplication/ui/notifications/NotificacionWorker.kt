package com.arieldavid.gymapplication.workers

import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import android.content.Context
import com.arieldavid.gymapplication.local.database.DatabaseProvider
import com.arieldavid.gymapplication.ui.notifications.NotificationHelper
import com.arieldavid.gymapplication.ui.notifications.WorkScheduler
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class NotificacionWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {

        return try {

            val db = DatabaseProvider.getDatabase(applicationContext)

            // Solo el usuario que inició sesión
            val cliente = db.clientDAO().getProfile()

            if (cliente == null)
                return Result.success()

            if (cliente.fechaSigPago.isNullOrBlank())
                return Result.success()

            val fechaPago = LocalDate.parse(cliente.fechaSigPago)

            val hoy = LocalDate.now()

            val dias =
                ChronoUnit.DAYS.between(hoy, fechaPago)

            when {

                dias <= 0 -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía vencida",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía está vencida. Regulariza tu pago."
                    )

                }

                dias == 1L -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía próxima a vencer",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía vence mañana."
                    )

                }

                dias == 5L -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía próxima a vencer",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía vence en 5 días."
                    )

                }

                dias == 4L -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía próxima a vencer",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía vence en 4 días."
                    )

                }

                dias == 3L -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía próxima a vencer",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía vence en 3 días."
                    )

                }

                dias == 2L -> {

                    NotificationHelper.mostrarNotificacion(
                        applicationContext,
                        "Membresía próxima a vencer",
                        "Hola ${cliente.nombre ?: "usuario"}, tu membresía vence en 2 días."
                    )

                }
            }

            Result.success()

        } catch (e: Exception) {

            e.printStackTrace()

            Result.failure()

        } finally {

            // Programa el aviso de mañana pase lo que pase,
            // para que la cadena diaria no se corte nunca.
            WorkScheduler.schedule(applicationContext)
        }
    }
}