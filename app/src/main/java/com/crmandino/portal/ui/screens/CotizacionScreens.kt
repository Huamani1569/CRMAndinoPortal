package com.crmandino.portal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crmandino.portal.data.remote.CotizacionDto
import com.crmandino.portal.data.remote.ProductoDto
import com.crmandino.portal.ui.components.BarraVidrio
import com.crmandino.portal.ui.components.BotonCapsula
import com.crmandino.portal.ui.components.BotonCapsulaSecundario
import com.crmandino.portal.ui.components.CampoVidrio
import com.crmandino.portal.ui.components.Capsula
import com.crmandino.portal.ui.components.ChipsVidrio
import com.crmandino.portal.ui.components.FilaDato
import com.crmandino.portal.ui.components.FondoAndino
import com.crmandino.portal.ui.components.MensajeVidrio
import com.crmandino.portal.ui.components.Seccion
import com.crmandino.portal.ui.components.TarjetaVidrio
import com.crmandino.portal.ui.components.VacioVidrio
import com.crmandino.portal.ui.components.colorEstadoCotizacion
import com.crmandino.portal.ui.components.textoEstadoCotizacion
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.DoradoInca
import com.crmandino.portal.ui.theme.RojoError
import com.crmandino.portal.ui.theme.TextoSecundario
import com.crmandino.portal.ui.theme.TurquesaLago
import com.crmandino.portal.ui.theme.VerdeExito
import com.crmandino.portal.util.Formato
import com.crmandino.portal.viewmodel.MOTIVOS_RECHAZO
import com.crmandino.portal.viewmodel.PortalViewModel

// RF-P03: el cliente arma su pedido con el catálogo y lo envía como solicitud de cotización.
// Funciona sin conexión: queda en la cola y se envía al volver la red.
@Composable
fun SolicitarCotizacionScreen(vm: PortalViewModel, onAtras: () -> Unit) {
    val productos by vm.productos.collectAsState()
    val cantidades = remember { mutableStateMapOf<Int, Int>() }
    var comentario by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("Todas") }
    val categorias = listOf("Todas") + productos.mapNotNull { it.categoria }.distinct()
    val visibles = productos.filter { categoria == "Todas" || it.categoria == categoria }
    val elegidos = productos.filter { (cantidades[it.id] ?: 0) > 0 }
    val estimado = elegidos.sumOf { (it.precio ?: 0.0) * (cantidades[it.id] ?: 0) }

    FondoAndino {
        Column(Modifier.fillMaxSize().imePadding()) {
            BarraVidrio("Pedir cotización", "Elige productos y cantidades", onAtras = onAtras)
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { ChipsVidrio(categorias, categoria, { categoria = it }) }
                if (productos.isEmpty()) {
                    item { VacioVidrio(Icons.Filled.Inventory2, "El catálogo aún no se descargó", "Conéctate y pulsa actualizar en el inicio.") }
                }
                items(visibles, key = { it.id }) { p ->
                    ProductoFila(p, cantidades[p.id] ?: 0) { nueva -> cantidades[p.id] = nueva.coerceIn(0, 999) }
                }
                item {
                    CampoVidrio(comentario, { comentario = it.take(500) }, "Comentario para tu asesor (opcional)", lineas = 3,
                        ayuda = "Ej.: entrega en Huancayo, necesito factura, plazo de pago…")
                }
            }
            // Resumen fijo abajo
            Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                TarjetaVidrio {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${elegidos.size} producto(s)", style = MaterialTheme.typography.titleMedium)
                            Text("Referencial: ${Formato.soles(estimado)}", color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
                        }
                        BotonCapsula(
                            "Enviar", {
                                vm.solicitarCotizacion(elegidos.associateWith { cantidades[it.id] ?: 0 }, comentario) {
                                    if (elegidos.isNotEmpty()) onAtras()
                                }
                            },
                            icono = Icons.Filled.Send, color = TurquesaLago, habilitado = elegidos.isNotEmpty()
                        )
                    }
                    Text(
                        "El precio final y los descuentos los define tu asesor en la cotización.",
                        style = MaterialTheme.typography.labelMedium, color = TextoSecundario
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductoFila(p: ProductoDto, cantidad: Int, onCantidad: (Int) -> Unit) {
    TarjetaVidrio(relleno = 12.dp, tinte = if (cantidad > 0) TurquesaLago else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.nombre ?: "", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${p.categoria ?: ""} · ${Formato.soles(p.precio)}", style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
            }
            IconButton(onClick = { onCantidad(cantidad - 1) }, enabled = cantidad > 0) {
                Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Quitar uno", tint = if (cantidad > 0) AzulAndino else TextoSecundario)
            }
            Text("$cantidad", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 28.dp))
            IconButton(onClick = { onCantidad(cantidad + 1) }) {
                Icon(Icons.Filled.AddCircle, contentDescription = "Agregar uno", tint = TurquesaLago)
            }
        }
    }
}

// RF-P04/P05: detalle de la cotización recibida; el cliente la acepta o la rechaza con motivo.
@Composable
fun CotizacionDetalleScreen(vm: PortalViewModel, id: Int, onAtras: () -> Unit) {
    val cotizaciones by vm.cotizaciones.collectAsState()
    val c = cotizaciones.firstOrNull { it.id == id }
    var confirmarAceptar by remember { mutableStateOf(false) }
    var rechazar by remember { mutableStateOf(false) }
    var pagar by remember { mutableStateOf(false) }

    FondoAndino {
        Column(Modifier.fillMaxSize()) {
            BarraVidrio(c?.numero ?: "Cotización", c?.let { "Asesor: ${it.vendedorNombre ?: "—"}" }, onAtras = onAtras)
            if (c == null) {
                Box(Modifier.padding(16.dp)) { VacioVidrio(Icons.Filled.Inventory2, "No encontramos esta cotización", "Actualiza la lista de cotizaciones.") }
            } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { EstadoCotizacionCard(c) }
                vm.mensaje?.let { m -> item { MensajeVidrio(m, vm.mensajeEsError, vm::cerrarMensaje) } }
                if (c.estado == "ACEPTADA") item { SeguimientoPedido(c) }
                item {
                    TarjetaVidrio {
                        Text("Detalle", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        c.items.orEmpty().forEach { i ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(i.nombre ?: "", style = MaterialTheme.typography.bodyLarge)
                                    Text("${i.cantidad} × ${Formato.soles(i.precioUnit)}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                                }
                                Text(Formato.soles(i.subtotal), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = AzulAndino.copy(alpha = 0.12f))
                        FilaDato("Subtotal", Formato.soles(c.subtotal))
                        if ((c.descuentoPct ?: 0.0) > 0) {
                            FilaDato("Descuento ${c.descuentoPct} %", "− " + Formato.soles((c.subtotal ?: 0.0) - (c.total ?: 0.0)))
                        }
                        FilaDato("Total", Formato.soles(c.total), destacado = true)
                    }
                }
            }
            if (c.estado == "ENVIADA") {
                Row(
                    Modifier.navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BotonCapsulaSecundario("Rechazar", { rechazar = true }, Modifier.weight(1f), icono = Icons.Filled.Cancel, color = RojoError)
                    BotonCapsula("Aceptar", { confirmarAceptar = true }, Modifier.weight(1f), icono = Icons.Filled.CheckCircle, color = VerdeExito)
                }
            }
            if (c.estado == "ACEPTADA" && c.pagadaEn == null) {
                BotonCapsula("Pagar con QR (Yape / Plin)", { pagar = true }, Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth(),
                    icono = Icons.Filled.QrCode2, color = VerdeExito)
            }
            }
        }
    }

    if (c != null && confirmarAceptar) {
        AlertDialog(
            onDismissRequest = { confirmarAceptar = false },
            title = { Text("¿Aceptar la cotización?") },
            text = { Text("Aceptas ${c.numero} por ${Formato.soles(c.total)}. Tu asesor coordinará la entrega y la facturación.") },
            confirmButton = { TextButton(onClick = { confirmarAceptar = false; vm.aceptarCotizacion(c); onAtras() }) { Text("Aceptar", fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirmarAceptar = false }) { Text("Cancelar") } }
        )
    }
    if (c != null && pagar) {
        PagoQrDialog(c, onPagar = { metodo -> pagar = false; vm.pagarCotizacion(c, metodo) {} }, onCerrar = { pagar = false })
    }
    if (c != null && rechazar) {
        RechazoDialog(
            onConfirmar = { motivo, comentario -> rechazar = false; vm.rechazarCotizacion(c, motivo, comentario); onAtras() },
            onCancelar = { rechazar = false }
        )
    }
}

@Composable
private fun EstadoCotizacionCard(c: CotizacionDto) {
    val color = colorEstadoCotizacion(c.estado)
    TarjetaVidrio(tinte = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Formato.soles(c.total), style = MaterialTheme.typography.headlineLarge, color = AzulAndino)
                Text("Enviada ${Formato.fechaHora(c.enviadaEn)}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
            Capsula(textoEstadoCotizacion(c.estado), color)
        }
        Spacer(Modifier.height(8.dp))
        when (c.estado) {
            "ENVIADA" -> Capsula(
                "Válida hasta ${Formato.fecha(c.vigenciaHasta)}" + (c.diasParaVencer?.let { " · faltan $it día(s)" } ?: ""),
                if ((c.diasParaVencer ?: 99) <= 3) RojoError else DoradoInca, icono = Icons.Filled.Schedule
            )
            "ACEPTADA" -> if (c.pagadaEn != null) {
                Capsula("Pagada con ${c.pagoMetodo?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "QR"} · ${Formato.fechaHora(c.pagadaEn)}", VerdeExito, icono = Icons.Filled.CheckCircle)
            } else {
                Text("La aceptaste el ${Formato.fechaHora(c.respondidaEn)}. Falta el pago.", color = VerdeExito)
            }
            "RECHAZADA" -> Text(
                "Rechazada por ${MOTIVOS_RECHAZO[c.motivoRechazo]?.lowercase() ?: "otro motivo"}" + (c.comentarioRechazo?.let { ": $it" } ?: "."),
                color = RojoError
            )
            "VENCIDA" -> Text("Venció el ${Formato.fecha(c.vigenciaHasta)}. Puedes pedir una nueva cotización.", color = TextoSecundario)
        }
    }
}

@Composable
private fun RechazoDialog(onConfirmar: (String, String) -> Unit, onCancelar: () -> Unit) {
    var motivo by remember { mutableStateOf<String?>(null) }
    var comentario by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("¿Por qué la rechazas?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tu respuesta ayuda a tu asesor a mejorar la propuesta.", color = TextoSecundario)
                ChipsVidrio(MOTIVOS_RECHAZO.values.toList(), motivo?.let { MOTIVOS_RECHAZO[it] }, { texto ->
                    motivo = MOTIVOS_RECHAZO.entries.first { it.value == texto }.key
                })
                CampoVidrio(comentario, { comentario = it.take(300) }, "Comentario (opcional)", lineas = 2)
            }
        },
        confirmButton = {
            TextButton(onClick = { motivo?.let { onConfirmar(it, comentario) } }, enabled = motivo != null) {
                Text("Rechazar", color = if (motivo != null) RojoError else TextoSecundario, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

// Lista de notificaciones (se marcan como leídas al abrir).
@Composable
fun NotificacionesScreen(vm: PortalViewModel, onAtras: () -> Unit) {
    val lista by vm.notificaciones.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.marcarLeidas() }
    FondoAndino {
        Column(Modifier.fillMaxSize()) {
            BarraVidrio("Notificaciones", "${lista.size} aviso(s)", onAtras = onAtras)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (lista.isEmpty()) item { VacioVidrio(Icons.Filled.CheckCircle, "No tienes notificaciones", null) }
                items(lista, key = { it.id }) { AvisoCard(it) }
                item { Spacer(Modifier.width(1.dp).navigationBarsPadding()) }
            }
        }
    }
}
