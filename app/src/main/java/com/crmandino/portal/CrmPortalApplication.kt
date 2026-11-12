package com.crmandino.portal

import android.app.Application
import com.crmandino.portal.di.AppContainer
import com.crmandino.portal.util.Notificador
import com.crmandino.portal.worker.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class CrmPortalApplication : Application() {

    lateinit var contenedor: AppContainer
        private set

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        contenedor = AppContainer(this)
        Notificador.crearCanal(this)
        SyncWorker.programarPeriodico(this)
        // Al RECUPERAR la conexión se envía la cola de inmediato
        alcance.launch {
            contenedor.conectado.drop(1).filter { it }.collect { SyncWorker.enviarPronto(this@CrmPortalApplication) }
        }
    }
}
