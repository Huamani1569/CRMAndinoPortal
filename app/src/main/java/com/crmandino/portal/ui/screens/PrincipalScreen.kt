package com.crmandino.portal.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crmandino.portal.data.local.EstadoOperacion
import com.crmandino.portal.data.local.OperacionEntity
import com.crmandino.portal.data.local.UsuarioPortal
import com.crmandino.portal.data.remote.CotizacionDto
import com.crmandino.portal.data.remote.NotificacionDto
import com.crmandino.portal.data.remote.OfertaDto
import com.crmandino.portal.data.remote.SolicitudCotizacionDto
import com.crmandino.portal.data.remote.SolicitudServicioDto
import com.crmandino.portal.ui.components.AccionIcono
import com.crmandino.portal.ui.components.BarraNavegacionVidrio
import com.crmandino.portal.ui.components.BarraVidrio
import com.crmandino.portal.ui.components.BotonCapsula
import com.crmandino.portal.ui.components.BotonCapsulaSecundario
import com.crmandino.portal.ui.components.BotonCircular
import com.crmandino.portal.ui.components.CampoVidrio
import com.crmandino.portal.ui.components.Capsula
import com.crmandino.portal.ui.components.FilaDato
import com.crmandino.portal.ui.components.FondoAndino
import com.crmandino.portal.ui.components.IconoCirculo
import com.crmandino.portal.ui.components.ItemNavegacion
import com.crmandino.portal.ui.components.KpiVidrio
import com.crmandino.portal.ui.components.MensajeVidrio
import com.crmandino.portal.ui.components.PASOS_SOLICITUD
import com.crmandino.portal.ui.components.Seccion
import com.crmandino.portal.ui.components.SegmentadoVidrio
import com.crmandino.portal.ui.components.TarjetaVidrio
import com.crmandino.portal.ui.components.VacioVidrio
import com.crmandino.portal.ui.components.colorEstadoCotizacion
import com.crmandino.portal.ui.components.colorEstadoServicio
import com.crmandino.portal.ui.components.colorEstadoSolicitud
import com.crmandino.portal.ui.components.textoEstadoCotizacion
import com.crmandino.portal.ui.components.textoEstadoServicio
import com.crmandino.portal.ui.components.textoEstadoSolicitud
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.DoradoInca
import com.crmandino.portal.ui.theme.GrisNeutro
import com.crmandino.portal.ui.theme.RojoError
import com.crmandino.portal.ui.theme.TextoSecundario
import com.crmandino.portal.ui.theme.TurquesaLago
import com.crmandino.portal.ui.theme.VerdeExito
import com.crmandino.portal.util.DetectorAgitar
import com.crmandino.portal.util.Formato
import com.crmandino.portal.viewmodel.CATEGORIAS_SERVICIO
import com.crmandino.portal.viewmodel.PortalViewModel

// Pantalla principal con la barra de navegación inferior de vidrio:
// Inicio · Cotizaciones · Servicio · Ofertas · Perfil
@Composable
fun PrincipalScreen(
    vm: PortalViewModel,
    usuario: UsuarioPortal,
    pestana: Int,
    onPestana: (Int) -> Unit,
    onSolicitar: () -> Unit,
    onAbrirCotizacion: (Int) -> Unit,
    onNuevoTicket: () -> Unit,
    onAbrirTicket: (Int) -> Unit,
    onNotificaciones: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val cotizaciones by vm.cotizaciones.collectAsState()
    val solicitudes by vm.solicitudes.collectAsState()
    val servicios by vm.servicios.collectAsState()
    val ofertas by vm.ofertas.collectAsState()
    val notificaciones by vm.notificaciones.collectAsState()
    val perfil by vm.perfil.collectAsState()
    val operaciones by vm.operaciones.collectAsState()
    val noLeidas by vm.noLeidas.collectAsState()

    // Android 13+: se pide el permiso para mostrar notificaciones
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        vm.refrescar()
        vm.iniciarSondeo()
    }

    // Sensor: agitar el celular = actualizar
    DetectorAgitar { vm.avisar("Agitaste el celular: actualizando…"); vm.refrescar() }

    val porResponder = vm.cotizacionesPorResponder(cotizaciones)
    val titulos = listOf("Hola, ${usuario.nombre.substringBefore(" ")}", "Cotizaciones", "Servicio", "Ofertas", "Mi perfil")

    FondoAndino {
        Column(Modifier.fillMaxSize()) {
            BarraVidrio(
                titulo = titulos[pestana],
                subtitulo = if (pestana == 0) usuario.empresa else null,
                acciones = {
                    if (vm.actualizando) {
                        CircularProgressIndicator(Modifier.padding(10.dp).size(22.dp), strokeWidth = 2.dp, color = TurquesaLago)
                    } else {
                        BotonCircular(Icons.Filled.Refresh, "Actualizar", vm::refrescar)
                    }
                    BotonCircular(Icons.Filled.Notifications, "Notificaciones", onNotificaciones, insignia = noLeidas)
                }
            )
            vm.mensaje?.let {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { MensajeVidrio(it, vm.mensajeEsError, onCerrar = vm::cerrarMensaje) }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (pestana) {
                    0 -> inicio(vm, perfil?.clientePreferente == true, perfil?.vendedorAsignado, porResponder,
                        vm.ticketsAbiertos(servicios), vm.solicitudesEnCurso(solicitudes), vm.ultimas(notificaciones), operaciones,
                        onSolicitar, onNuevoTicket, onAbrirCotizacion, onAbrirTicket, onNotificaciones, { onPestana(4) })
                    1 -> cotizacionesTab(cotizaciones, solicitudes, operaciones, onSolicitar, onAbrirCotizacion)
                    2 -> servicioTab(servicios, operaciones, onNuevoTicket, onAbrirTicket)
                    3 -> ofertasTab(vm, ofertas, perfil?.aceptaOfertas != false, operaciones)
                    else -> perfilTab(vm, usuario, perfil, operaciones, onCerrarSesion)
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            BarraNavegacionVidrio(
                items = listOf(
                    ItemNavegacion("Inicio", Icons.Filled.Home),
                    ItemNavegacion("Cotizaciones", Icons.Filled.RequestQuote, porResponder.size),
                    ItemNavegacion("Servicio", Icons.Filled.SupportAgent, servicios.count { it.estado == "RESUELTA" }),
                    ItemNavegacion("Ofertas", Icons.Filled.LocalOffer, ofertas.count { it.yaRespondio != true }),
                    ItemNavegacion("Perfil", Icons.Filled.AccountCircle, operaciones.count { it.estado == EstadoOperacion.ERROR })
                ),
                seleccionado = pestana,
                onSeleccionar = onPestana
            )
        }
    }
}

// ================================================================== INICIO
private fun LazyListScope.inicio(
    vm: PortalViewModel,
    preferente: Boolean,
    asesor: String?,
    porResponder: List<CotizacionDto>,
    tickets: List<SolicitudServicioDto>,
    solicitudes: List<SolicitudCotizacionDto>,
    avisos: List<NotificacionDto>,
    operaciones: List<OperacionEntity>,
    onSolicitar: () -> Unit,
    onNuevoTicket: () -> Unit,
    onAbrirCotizacion: (Int) -> Unit,
    onAbrirTicket: (Int) -> Unit,
    onNotificaciones: () -> Unit,
    onVerPendientes: () -> Unit
) {
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (preferente) Capsula("Cliente preferente", DoradoInca, icono = Icons.Filled.Verified)
            if (asesor != null) Capsula("Tu asesor: $asesor", AzulAndino)
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiVidrio(Icons.Filled.RequestQuote, "Pedir", "una cotización", TurquesaLago, Modifier.weight(1f), onClick = onSolicitar)
            KpiVidrio(Icons.Filled.SupportAgent, "Reportar", "un problema", AzulAndino, Modifier.weight(1f), onClick = onNuevoTicket)
        }
    }
    if (operaciones.isNotEmpty()) {
        item {
            val conError = operaciones.count { it.estado == EstadoOperacion.ERROR }
            TarjetaVidrio(tinte = if (conError > 0) RojoError else DoradoInca, onClick = onVerPendientes) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoCirculo(Icons.Filled.CloudUpload, if (conError > 0) RojoError else DoradoInca)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${operaciones.size} operación(es) por enviar", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (conError > 0) "$conError rechazada(s) por el servidor: toca para revisarlas"
                            else "Se enviarán solas cuando haya conexión",
                            style = MaterialTheme.typography.bodyMedium, color = TextoSecundario
                        )
                    }
                }
            }
        }
    }
    item { Seccion("Cotizaciones por responder") }
    if (porResponder.isEmpty()) {
        item { VacioVidrio(Icons.Filled.ReceiptLong, "No tienes cotizaciones pendientes", "Cuando tu asesor te envíe una, te avisaremos.") }
    } else {
        items(porResponder, key = { "c" + it.id }) { CotizacionCard(it) { onAbrirCotizacion(it.id) } }
    }
    if (solicitudes.isNotEmpty()) {
        item { Seccion("Mis pedidos de cotización") }
        items(solicitudes.take(3), key = { "s" + it.id }) { SolicitudCard(it) }
    }
    item { Seccion("Mis solicitudes de servicio") }
    if (tickets.isEmpty()) {
        item { VacioVidrio(Icons.Filled.CheckCircle, "Sin problemas abiertos", "Si algo falla, repórtalo con una foto.") }
    } else {
        items(tickets.take(3), key = { "t" + it.id }) { TicketCard(it) { onAbrirTicket(it.id) } }
    }
    if (avisos.isNotEmpty()) {
        item { Seccion("Avisos recientes", accion = { TextButton(onClick = onNotificaciones) { Text("Ver todos") } }) }
        items(avisos, key = { "n" + it.id }) { AvisoCard(it) }
    }
}

// ================================================================== COTIZACIONES
private fun LazyListScope.cotizacionesTab(
    cotizaciones: List<CotizacionDto>,
    solicitudes: List<SolicitudCotizacionDto>,
    operaciones: List<OperacionEntity>,
    onSolicitar: () -> Unit,
    onAbrir: (Int) -> Unit
) {
    item { BotonCapsula("Pedir una cotización", onSolicitar, Modifier.fillMaxWidth(), icono = Icons.Filled.RequestQuote, color = TurquesaLago) }
    item { SubpestanasCotizaciones(cotizaciones, solicitudes, operaciones, onAbrir) }
}

@Composable
private fun SubpestanasCotizaciones(
    cotizaciones: List<CotizacionDto>,
    solicitudes: List<SolicitudCotizacionDto>,
    operaciones: List<OperacionEntity>,
    onAbrir: (Int) -> Unit
) {
    var sub by rememberSaveable { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SegmentadoVidrio(listOf("Recibidas (${cotizaciones.size})", "Mis pedidos (${solicitudes.size})"), sub, { sub = it })
        if (sub == 0) {
            if (cotizaciones.isEmpty()) VacioVidrio(Icons.Filled.ReceiptLong, "Aún no recibes cotizaciones", "Pide una y tu asesor te la enviará.")
            cotizaciones.forEach { c -> CotizacionCard(c) { onAbrir(c.id) } }
        } else {
            operaciones.filter { it.tipo == "SOLICITAR_COTIZACION" }.forEach { OperacionCard(it) }
            if (solicitudes.isEmpty()) VacioVidrio(Icons.Filled.Inventory2, "No has pedido cotizaciones", null)
            solicitudes.forEach { SolicitudCard(it) }
        }
    }
}

@Composable
fun CotizacionCard(c: CotizacionDto, onClick: () -> Unit) {
    TarjetaVidrio(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Filled.ReceiptLong, colorEstadoCotizacion(c.estado))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.numero ?: "Cotización", style = MaterialTheme.typography.titleMedium)
                Text("${c.items?.size ?: 0} producto(s) · ${c.vendedorNombre ?: ""}", style = MaterialTheme.typography.bodyMedium, color = TextoSecundario, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Formato.soles(c.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AzulAndino)
                Capsula(textoEstadoCotizacion(c.estado), colorEstadoCotizacion(c.estado))
            }
        }
        if (c.estado == "ENVIADA" && c.diasParaVencer != null) {
            Spacer(Modifier.height(8.dp))
            val urgente = c.diasParaVencer <= 3
            Capsula(
                if (c.diasParaVencer <= 0) "Vence hoy" else "Vence en ${c.diasParaVencer} día(s) · ${Formato.fecha(c.vigenciaHasta)}",
                if (urgente) RojoError else DoradoInca, icono = Icons.Filled.Schedule
            )
        }
    }
}

@Composable
fun SolicitudCard(s: SolicitudCotizacionDto) {
    TarjetaVidrio {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.codigo ?: "Solicitud", style = MaterialTheme.typography.titleMedium)
                Text(Formato.fechaHora(s.creadoEn), style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
            Capsula(textoEstadoSolicitud(s.estado), colorEstadoSolicitud(s.estado))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            s.productos.orEmpty().joinToString { "${it.cantidad} × ${it.nombre}" },
            style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        // Seguimiento en 4 pasos
        val paso = PASOS_SOLICITUD.indexOf(s.estado).coerceAtLeast(0)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PASOS_SOLICITUD.forEachIndexed { i, _ ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (i <= paso) TurquesaLago else GrisNeutro.copy(alpha = 0.25f))
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            PASOS_SOLICITUD.forEach {
                Text(textoEstadoSolicitud(it), style = MaterialTheme.typography.labelMedium, color = TextoSecundario, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
        if (s.vendedorNombre != null) {
            Text("Asesor: ${s.vendedorNombre}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ================================================================== SERVICIO
private fun LazyListScope.servicioTab(
    servicios: List<SolicitudServicioDto>,
    operaciones: List<OperacionEntity>,
    onNuevo: () -> Unit,
    onAbrir: (Int) -> Unit
) {
    item { BotonCapsula("Reportar un problema", onNuevo, Modifier.fillMaxWidth(), icono = Icons.Filled.SupportAgent) }
    val enCola = operaciones.filter { it.tipo == "CREAR_SERVICIO" }
    items(enCola, key = { "op" + it.id }) { OperacionCard(it) }
    if (servicios.isEmpty() && enCola.isEmpty()) {
        item { VacioVidrio(Icons.Filled.SupportAgent, "No tienes solicitudes de servicio", "Cuéntanos tu problema y un agente te ayudará.") }
    }
    items(servicios, key = { "t" + it.id }) { TicketCard(it) { onAbrir(it.id) } }
}

@Composable
fun TicketCard(s: SolicitudServicioDto, onClick: () -> Unit) {
    TarjetaVidrio(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Filled.SupportAgent, colorEstadoServicio(s.estado))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.numero ?: "Solicitud", style = MaterialTheme.typography.titleMedium)
                Text(CATEGORIAS_SERVICIO[s.categoria] ?: s.categoria ?: "", style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
            }
            Capsula(textoEstadoServicio(s.estado), colorEstadoServicio(s.estado))
        }
        Spacer(Modifier.height(6.dp))
        Text(s.descripcion ?: "", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (s.prioridad == "ALTA") Capsula("Atención preferente", DoradoInca, icono = Icons.Filled.Verified)
            Text(
                (s.agenteNombre?.let { "Agente: $it · " } ?: "En cola · ") + Formato.haceCuanto(s.creadoEn),
                style = MaterialTheme.typography.labelMedium, color = TextoSecundario
            )
            if (s.calificacion != null) Capsula("${s.calificacion} ★", DoradoInca, icono = Icons.Filled.Star)
        }
    }
}

// ================================================================== OFERTAS
private fun LazyListScope.ofertasTab(vm: PortalViewModel, ofertas: List<OfertaDto>, aceptaOfertas: Boolean, operaciones: List<OperacionEntity>) {
    if (!aceptaOfertas) {
        item {
            TarjetaVidrio {
                Text("Tienes las ofertas desactivadas", style = MaterialTheme.typography.titleMedium)
                Text("Actívalas para recibir promociones según lo que compra tu empresa.", color = TextoSecundario)
                Spacer(Modifier.height(10.dp))
                BotonCapsula("Activar ofertas", { vm.guardarPerfil(null, true) }, Modifier.fillMaxWidth(), color = TurquesaLago)
            }
        }
        return
    }
    if (ofertas.isEmpty()) {
        item { VacioVidrio(Icons.Filled.LocalOffer, "No hay ofertas vigentes para ti", "Te avisaremos cuando haya una nueva.") }
    }
    val enviando = operaciones.filter { it.tipo == "ME_INTERESA" }.map { it.descripcion }.toSet()
    items(ofertas, key = { "o" + it.campanaId }) { o ->
        TarjetaVidrio(tinte = TurquesaLago) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoCirculo(Icons.Filled.LocalOffer, TurquesaLago, 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(o.titulo ?: "Oferta", style = MaterialTheme.typography.titleMedium)
                    Text("Válida hasta ${Formato.fecha(o.validaHasta)}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                }
                if ((o.descuentoPct ?: 0.0) > 0) Capsula("−${o.descuentoPct!!.toInt()} %", RojoError)
            }
            Spacer(Modifier.height(8.dp))
            Text(o.descripcion ?: "", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            when {
                o.yaRespondio == true -> Capsula("Ya registramos tu interés · tu asesor te contactará", VerdeExito, icono = Icons.Filled.CheckCircle)
                "Me interesa: ${o.titulo}" in enviando -> Capsula("Enviando tu respuesta…", DoradoInca, icono = Icons.Filled.CloudUpload)
                else -> BotonCapsula("Me interesa", { vm.meInteresa(o) }, Modifier.fillMaxWidth(), color = TurquesaLago)
            }
        }
    }
    item {
        TextButton(onClick = { vm.guardarPerfil(null, false) }, modifier = Modifier.fillMaxWidth()) {
            Text("No quiero recibir más ofertas", color = TextoSecundario)
        }
    }
}

// ================================================================== PERFIL
private fun LazyListScope.perfilTab(
    vm: PortalViewModel,
    usuario: UsuarioPortal,
    perfil: com.crmandino.portal.data.remote.PerfilDto?,
    operaciones: List<OperacionEntity>,
    onCerrarSesion: () -> Unit
) {
    item {
        TarjetaVidrio {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoCirculo(Icons.Filled.AccountCircle, AzulAndino, 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(perfil?.nombre ?: usuario.nombre, style = MaterialTheme.typography.titleLarge)
                    Text(perfil?.correo ?: usuario.correo, color = TextoSecundario)
                }
            }
            Spacer(Modifier.height(10.dp))
            FilaDato("Empresa", perfil?.empresa?.razonSocial ?: usuario.empresa)
            FilaDato("RUC", perfil?.empresa?.ruc ?: "—")
            FilaDato("Cliente desde", Formato.fecha(perfil?.empresa?.clienteDesde))
            FilaDato("Asesor comercial", perfil?.vendedorAsignado ?: "Por asignar")
            if (perfil?.clientePreferente == true) {
                Spacer(Modifier.height(6.dp))
                Capsula("Cliente preferente: atención prioritaria", DoradoInca, icono = Icons.Filled.Verified)
            }
        }
    }
    item { PreferenciasCard(vm, perfil?.telefono, perfil?.aceptaOfertas != false) }
    item { Seccion("Operaciones pendientes (${operaciones.size})") }
    if (operaciones.isEmpty()) {
        item { VacioVidrio(Icons.Filled.CheckCircle, "Todo está enviado", "Lo que hagas sin conexión aparecerá aquí hasta enviarse.") }
    } else {
        items(operaciones, key = { "p" + it.id }) { op ->
            OperacionCard(op, onReintentar = { vm.reintentarOperacion(op) }, onDescartar = { vm.descartarOperacion(op) })
        }
    }
    item {
        Spacer(Modifier.height(8.dp))
        BotonCapsulaSecundario("Cerrar sesión", onCerrarSesion, Modifier.fillMaxWidth(), icono = Icons.AutoMirrored.Filled.Logout, color = RojoError)
    }
}

@Composable
private fun PreferenciasCard(vm: PortalViewModel, telefonoActual: String?, aceptaOfertas: Boolean) {
    var telefono by remember(telefonoActual) { mutableStateOf(telefonoActual ?: "") }
    TarjetaVidrio {
        Text("Preferencias", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Recibir ofertas", style = MaterialTheme.typography.bodyLarge)
                Text("Promociones según lo que compra tu empresa", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
            Switch(
                checked = aceptaOfertas, onCheckedChange = { vm.guardarPerfil(null, it) },
                colors = SwitchDefaults.colors(checkedTrackColor = TurquesaLago)
            )
        }
        Spacer(Modifier.height(10.dp))
        CampoVidrio(telefono, { telefono = it.filter { c -> c.isDigit() }.take(9) }, "Celular", icono = Icons.Filled.PhoneAndroid,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Phone))
        if (telefono != (telefonoActual ?: "")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.guardarPerfil(telefono, null) }) { Text("Guardar celular", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// Operación de la cola (pendiente, enviando o rechazada).
@Composable
fun OperacionCard(op: OperacionEntity, onReintentar: (() -> Unit)? = null, onDescartar: (() -> Unit)? = null) {
    val color = when (op.estado) {
        EstadoOperacion.ERROR -> RojoError
        EstadoOperacion.ENVIANDO -> TurquesaLago
        else -> DoradoInca
    }
    TarjetaVidrio(tinte = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(if (op.estado == EstadoOperacion.ERROR) Icons.Filled.ErrorOutline else Icons.Filled.CloudUpload, color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(op.descripcion, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    when (op.estado) {
                        EstadoOperacion.ERROR -> "Rechazada: ${op.mensajeError ?: ""}"
                        EstadoOperacion.ENVIANDO -> "Enviando…"
                        else -> "Pendiente de envío" + (op.mensajeError?.let { " · $it" } ?: "")
                    },
                    style = MaterialTheme.typography.bodyMedium, color = if (op.estado == EstadoOperacion.ERROR) RojoError else TextoSecundario
                )
                Text("ID de operación: ${op.uuidOperacion.take(8)}…", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
            if (onReintentar != null && op.estado == EstadoOperacion.ERROR) AccionIcono(Icons.Filled.Refresh, "Reintentar", onReintentar)
            if (onDescartar != null) AccionIcono(Icons.Filled.Delete, "Descartar", onDescartar, RojoError)
        }
    }
}

@Composable
fun AvisoCard(n: NotificacionDto) {
    TarjetaVidrio(relleno = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Filled.Notifications, if (n.leida == true) GrisNeutro else TurquesaLago, 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(n.titulo ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = if (n.leida == true) FontWeight.Normal else FontWeight.Bold)
                Text(n.cuerpo ?: "", style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
                Text(Formato.haceCuanto(n.creadoEn), style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
        }
    }
}
