package com.crmandino.portal.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.crmandino.portal.CrmPortalApplication
import java.util.concurrent.TimeUnit

/**
 * Trabajo en SEGUNDO PLANO (WorkManager): envía la cola de operaciones pendientes y revisa si hay
 * notificaciones nuevas (cotización recibida, ticket resuelto, ofertas). Solo corre CON RED.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as CrmPortalApplication).contenedor.repositorio
        if (repo.usuarioGuardado() == null) return Result.success()
        val envio = repo.enviarPendientes()
        repo.refrescarNotificaciones()
        return if (envio.reintentar && runAttemptCount < 5) Result.retry() else Result.success()
    }

    companion object {
        private const val INMEDIATO = "portal_envio_inmediato"
        private const val PERIODICO = "portal_revision_periodica"
        private val conRed = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun enviarPronto(context: Context) {
            val pedido = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(conRed)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(INMEDIATO, ExistingWorkPolicy.REPLACE, pedido)
        }

        fun programarPeriodico(context: Context) {
            val pedido = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(conRed).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODICO, ExistingPeriodicWorkPolicy.KEEP, pedido)
        }
    }
}
