package com.crmandino.portal

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.crmandino.portal.ui.navigation.AppNavigation
import com.crmandino.portal.ui.theme.CRMAndinoTheme
import com.crmandino.portal.viewmodel.AuthViewModel
import com.crmandino.portal.viewmodel.PortalViewModel

// Punto de entrada del Portal del Cliente.
class MainActivity : ComponentActivity() {

    private val contenedor get() = (application as CrmPortalApplication).contenedor

    private val authViewModel: AuthViewModel by viewModels {
        viewModelFactory { initializer { AuthViewModel(contenedor.repositorio) } }
    }
    private val portalViewModel: PortalViewModel by viewModels {
        viewModelFactory { initializer { PortalViewModel(contenedor.repositorio, contenedor.conectado) } }
    }

    private val abrirNotificaciones = mutableIntStateOf(0)   // se incrementa cada vez que se toca una notificación

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras del sistema claras (íconos oscuros) sobre el fondo de vidrio
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (intent?.getBooleanExtra("abrir_notificaciones", false) == true) abrirNotificaciones.intValue = 1
        setContent {
            CRMAndinoTheme {
                AppNavigation(authViewModel, portalViewModel, abrirNotificaciones.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("abrir_notificaciones", false)) {
            abrirNotificaciones.intValue += 1
        }
    }

    override fun onResume() {
        super.onResume()
        if (authViewModel.usuario != null) portalViewModel.refrescar()
    }
}
