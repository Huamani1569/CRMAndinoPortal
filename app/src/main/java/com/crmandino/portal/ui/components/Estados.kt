package com.crmandino.portal.ui.components

import androidx.compose.ui.graphics.Color
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.DoradoInca
import com.crmandino.portal.ui.theme.EtapaContactado
import com.crmandino.portal.ui.theme.GrisNeutro
import com.crmandino.portal.ui.theme.RojoError
import com.crmandino.portal.ui.theme.TurquesaLago
import com.crmandino.portal.ui.theme.VerdeExito

// Texto y color de cada estado, tal como los ve el CLIENTE.

fun textoEstadoCotizacion(estado: String?): String = when (estado) {
    "ENVIADA" -> "Por responder"
    "ACEPTADA" -> "Aceptada"
    "RECHAZADA" -> "Rechazada"
    "VENCIDA" -> "Vencida"
    else -> estado ?: "—"
}

fun colorEstadoCotizacion(estado: String?): Color = when (estado) {
    "ENVIADA" -> DoradoInca
    "ACEPTADA" -> VerdeExito
    "RECHAZADA" -> RojoError
    else -> GrisNeutro
}

val PASOS_SOLICITUD = listOf("RECIBIDA", "EN_PREPARACION", "COTIZADA", "CERRADA")

fun textoEstadoSolicitud(estado: String?): String = when (estado) {
    "RECIBIDA" -> "Recibida"
    "EN_PREPARACION" -> "En preparación"
    "COTIZADA" -> "Cotizada"
    "CERRADA" -> "Cerrada"
    else -> estado ?: "—"
}

fun colorEstadoSolicitud(estado: String?): Color = when (estado) {
    "RECIBIDA" -> EtapaContactado
    "EN_PREPARACION" -> DoradoInca
    "COTIZADA" -> TurquesaLago
    else -> GrisNeutro
}

fun textoEstadoServicio(estado: String?): String = when (estado) {
    "ABIERTA" -> "Abierta"
    "EN_ATENCION" -> "En atención"
    "RESUELTA" -> "Resuelta · confirma"
    "CERRADA" -> "Cerrada"
    else -> estado ?: "—"
}

fun colorEstadoServicio(estado: String?): Color = when (estado) {
    "ABIERTA" -> EtapaContactado
    "EN_ATENCION" -> DoradoInca
    "RESUELTA" -> TurquesaLago
    "CERRADA" -> VerdeExito
    else -> AzulAndino
}
