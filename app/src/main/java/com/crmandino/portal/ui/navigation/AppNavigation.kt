package com.crmandino.portal.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.crmandino.portal.ui.components.ConexionUi
import com.crmandino.portal.ui.components.LocalConexion
import com.crmandino.portal.ui.screens.CotizacionDetalleScreen
import com.crmandino.portal.ui.screens.LoginScreen
import com.crmandino.portal.ui.screens.NotificacionesScreen
import com.crmandino.portal.ui.screens.NuevoTicketScreen
import com.crmandino.portal.ui.screens.PrincipalScreen
import com.crmandino.portal.ui.screens.RegistroScreen
import com.crmandino.portal.ui.screens.SolicitarCotizacionScreen
import com.crmandino.portal.ui.screens.TicketDetalleScreen
import com.crmandino.portal.viewmodel.AuthViewModel
import com.crmandino.portal.viewmodel.PortalViewModel

enum class Pantalla { LOGIN, REGISTRO, PRINCIPAL, SOLICITAR, COTIZACION, NUEVO_TICKET, TICKET, NOTIFICACIONES }

// Navegación por estado (sin librería): pantalla actual + pestaña + id del elemento abierto.
@Composable
fun AppNavigation(auth: AuthViewModel, portal: PortalViewModel, abrirNotificaciones: Int) {
    val usuario = auth.usuario
    var pantalla by rememberSaveable { mutableStateOf(if (usuario != null) Pantalla.PRINCIPAL else Pantalla.LOGIN) }
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var idAbierto by rememberSaveable { mutableIntStateOf(0) }
    val conectado by portal.conectado.collectAsState()
    val pendientes by portal.pendientes.collectAsState()

    // Al tocar una notificación del sistema se abre la bandeja
    LaunchedEffect(abrirNotificaciones) {
        if (abrirNotificaciones > 0 && auth.usuario != null) pantalla = Pantalla.NOTIFICACIONES
    }
    // Sesión iniciada o cerrada
    LaunchedEffect(usuario) {
        pantalla = if (usuario == null) Pantalla.LOGIN else if (pantalla in listOf(Pantalla.LOGIN, Pantalla.REGISTRO)) Pantalla.PRINCIPAL else pantalla
    }

    BackHandler(enabled = pantalla != Pantalla.LOGIN && !(pantalla == Pantalla.PRINCIPAL && pestana == 0)) {
        pantalla = when (pantalla) {
            Pantalla.REGISTRO -> Pantalla.LOGIN
            Pantalla.PRINCIPAL -> { pestana = 0; Pantalla.PRINCIPAL }
            else -> Pantalla.PRINCIPAL
        }
    }

    CompositionLocalProvider(LocalConexion provides ConexionUi(conectado, pendientes)) {
        val u = auth.usuario
        when {
            u == null && pantalla == Pantalla.REGISTRO -> RegistroScreen(auth, onAtras = { pantalla = Pantalla.LOGIN })
            u == null -> LoginScreen(auth, onRegistrarse = { auth.limpiar(); pantalla = Pantalla.REGISTRO })
            else -> when (pantalla) {
                Pantalla.SOLICITAR -> SolicitarCotizacionScreen(portal, onAtras = { pantalla = Pantalla.PRINCIPAL })
                Pantalla.COTIZACION -> CotizacionDetalleScreen(portal, idAbierto, onAtras = { pantalla = Pantalla.PRINCIPAL })
                Pantalla.NUEVO_TICKET -> NuevoTicketScreen(portal, onAtras = { pantalla = Pantalla.PRINCIPAL })
                Pantalla.TICKET -> TicketDetalleScreen(portal, idAbierto, onAtras = { pantalla = Pantalla.PRINCIPAL })
                Pantalla.NOTIFICACIONES -> NotificacionesScreen(portal, onAtras = { pantalla = Pantalla.PRINCIPAL })
                else -> PrincipalScreen(
                    vm = portal,
                    usuario = u,
                    pestana = pestana,
                    onPestana = { pestana = it },
                    onSolicitar = { pantalla = Pantalla.SOLICITAR },
                    onAbrirCotizacion = { idAbierto = it; pantalla = Pantalla.COTIZACION },
                    onNuevoTicket = { pantalla = Pantalla.NUEVO_TICKET },
                    onAbrirTicket = { idAbierto = it; pantalla = Pantalla.TICKET },
                    onNotificaciones = { pantalla = Pantalla.NOTIFICACIONES },
                    onCerrarSesion = { auth.cerrarSesion(); pestana = 0 }
                )
            }
        }
    }
}
