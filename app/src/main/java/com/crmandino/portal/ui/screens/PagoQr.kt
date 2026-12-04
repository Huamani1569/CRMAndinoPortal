package com.crmandino.portal.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crmandino.portal.data.remote.CotizacionDto
import com.crmandino.portal.ui.components.SegmentadoVidrio
import com.crmandino.portal.ui.components.TarjetaVidrio
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.GrisNeutro
import com.crmandino.portal.ui.theme.TextoPrincipal
import com.crmandino.portal.ui.theme.TextoSecundario
import com.crmandino.portal.ui.theme.VerdeExito
import com.crmandino.portal.util.Formato
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

// Semana 16 · Pago con QR (simulado tipo Yape / Plin) de la cotización aceptada.
// El QR lleva la empresa receptora, la cotización y el monto; al confirmar se llama a
// POST /api/cotizaciones/{id}/pago y el vendedor y el supervisor reciben la notificación.
private val METODOS = listOf("YAPE" to "Yape", "PLIN" to "Plin")

fun generarQr(texto: String, tamano: Int = 600): Bitmap {
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamano, tamano, mapOf(EncodeHintType.MARGIN to 1))
    val pixeles = IntArray(tamano * tamano) { i -> if (matriz[i % tamano, i / tamano]) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
    return Bitmap.createBitmap(pixeles, tamano, tamano, Bitmap.Config.ARGB_8888)
}

@Composable
fun PagoQrDialog(c: CotizacionDto, onPagar: (String) -> Unit, onCerrar: () -> Unit) {
    var metodo by remember { mutableStateOf(0) }
    val texto = "CRMANDINO|PAGO|${METODOS[metodo].first}|RUC 20601234567|${c.numero}|PEN|" + String.format(Locale.US, "%.2f", c.total ?: 0.0)
    val qr = remember(texto) { generarQr(texto).asImageBitmap() }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Pagar ${c.numero}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                SegmentadoVidrio(METODOS.map { it.second }, metodo, { metodo = it })
                Spacer(Modifier.height(12.dp))
                Box(Modifier.size(220.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp)) {
                    Image(qr, "Código QR de pago", Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(10.dp))
                Text(Formato.soles(c.total), style = MaterialTheme.typography.headlineMedium, color = AzulAndino, fontWeight = FontWeight.Bold)
                Text("CRM Andino Perú S.A.C. · escanea con ${METODOS[metodo].second}", style = MaterialTheme.typography.labelMedium,
                    color = TextoSecundario, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text("Demo académica: el pago es simulado, no se cobra dinero real.", style = MaterialTheme.typography.labelSmall,
                    color = GrisNeutro, textAlign = TextAlign.Center)
            }
        },
        confirmButton = { TextButton(onClick = { onPagar(METODOS[metodo].first) }) { Text("Ya pagué", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

// Seguimiento del pedido: solicitud → cotización → aceptada → pagada → implementación
@Composable
fun SeguimientoPedido(c: CotizacionDto) {
    val pasos = listOf(
        "Solicitud enviada desde el Portal" to true,
        "Cotización recibida de ${c.vendedorNombre ?: "tu asesor"}" to (c.enviadaEn != null),
        "Cotización aceptada" to (c.estado == "ACEPTADA"),
        "Pago confirmado" + (c.pagoCodigo?.let { " · $it" } ?: "") to (c.pagadaEn != null),
        "Listo: tu asesor coordina la implementación" to (c.pagadaEn != null)
    )
    TarjetaVidrio {
        Text("Seguimiento del pedido", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        pasos.forEach { (texto, hecho) ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (hecho) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null,
                    tint = if (hecho) VerdeExito else GrisNeutro, modifier = Modifier.size(22.dp).clip(CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(texto, style = MaterialTheme.typography.bodyMedium, color = if (hecho) TextoPrincipal else TextoSecundario)
            }
        }
    }
}
