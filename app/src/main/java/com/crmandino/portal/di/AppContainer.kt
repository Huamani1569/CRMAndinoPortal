package com.crmandino.portal.di

import android.content.Context
import com.crmandino.portal.data.local.BaseDatos
import com.crmandino.portal.data.local.SesionLocal
import com.crmandino.portal.data.remote.RetrofitClient
import com.crmandino.portal.data.repository.PortalRepository
import com.crmandino.portal.util.ConnectivityObserver
import com.crmandino.portal.worker.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

// Inyección de dependencias manual: Room, Retrofit, sesión segura y el repositorio se crean una sola vez.
class AppContainer(private val context: Context) {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val sesion = SesionLocal(context)
    val db = BaseDatos.obtener(context)
    val api = RetrofitClient.crear(sesion)

    val conectividad = ConnectivityObserver(context)
    val conectado: StateFlow<Boolean> =
        conectividad.estaConectado.stateIn(alcance, SharingStarted.Eagerly, conectividad.hayConexion())

    val repositorio = PortalRepository(context, db, api, sesion) { SyncWorker.enviarPronto(context) }
}
