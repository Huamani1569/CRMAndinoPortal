package com.crmandino.portal.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.crmandino.portal.data.remote.SolicitudServicioDto
import com.crmandino.portal.ui.components.BarraVidrio
import com.crmandino.portal.ui.components.BotonCapsula
import com.crmandino.portal.ui.components.BotonCapsulaSecundario
import com.crmandino.portal.ui.components.CampoVidrio
import com.crmandino.portal.ui.components.Capsula
import com.crmandino.portal.ui.components.ChipsVidrio
import com.crmandino.portal.ui.components.FilaDato
import com.crmandino.portal.ui.components.FondoAndino
import com.crmandino.portal.ui.components.IconoCirculo
import com.crmandino.portal.ui.components.MensajeVidrio
import com.crmandino.portal.ui.components.TarjetaVidrio
import com.crmandino.portal.ui.components.VacioVidrio
import com.crmandino.portal.ui.components.colorEstadoServicio
import com.crmandino.portal.ui.components.textoEstadoServicio
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.DoradoInca
import com.crmandino.portal.ui.theme.RojoError
import com.crmandino.portal.ui.theme.TextoSecundario
import com.crmandino.portal.ui.theme.TurquesaLago
import com.crmandino.portal.ui.theme.VerdeExito
import com.crmandino.portal.util.Formato
import com.crmandino.portal.util.Fotos
import com.crmandino.portal.viewmodel.CATEGORIAS_SERVICIO
import com.crmandino.portal.viewmodel.PortalViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// RF-P06/P07: el cliente reporta un problema con categoría, descripción y (opcional) una foto
// tomada con la CÁMARA del celular o elegida de la galería.
@Composable
fun NuevoTicketScreen(vm: PortalViewModel, onAtras: () -> Unit) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<File?>(null) }
    var archivoCamara by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    // Convierte la imagen elegida a JPEG reducido (en segundo plano)
    fun usar(uri: Uri) {
        procesando = true
        alcance.launch {
            val listo = withContext(Dispatchers.IO) { Fotos.prepararJpeg(context, uri) }
            foto = listo
            if (listo == null) error = "No se pudo leer la imagen."
            procesando = false
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val archivo = archivoCamara
        if (ok && archivo != null) usar(Uri.fromFile(archivo))
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) usar(uri)
    }

    FondoAndino {
        Column(Modifier.fillMaxSize().imePadding()) {
            BarraVidrio("Reportar un problema", "Un agente lo atenderá según tu nivel de servicio", onAtras = onAtras)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaVidrio {
                    Text("¿De qué se trata?", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    ChipsVidrio(CATEGORIAS_SERVICIO.values.toList(), categoria?.let { CATEGORIAS_SERVICIO[it] }, { texto ->
                        categoria = CATEGORIAS_SERVICIO.entries.first { it.value == texto }.key
                        error = null
                    })
                }
                TarjetaVidrio {
                    CampoVidrio(
                        descripcion, { descripcion = it.take(1000); error = null }, "Describe el problema", lineas = 5,
                        ayuda = "${descripcion.trim().length}/20 caracteres mínimo · qué pasó, desde cuándo, qué intentaste"
                    )
                }
                TarjetaVidrio {
                    Text("Foto (opcional)", style = MaterialTheme.typography.titleMedium)
                    Text("Una foto del error, la factura o el equipo ayuda a resolver más rápido.", color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    val actual = foto
                    when {
                        procesando -> CircularProgressIndicator(color = TurquesaLago)
                        actual != null -> {
                            val imagen = remember(actual) { BitmapFactory.decodeFile(actual.absolutePath)?.asImageBitmap() }
                            Box {
                                if (imagen != null) {
                                    Image(
                                        imagen, contentDescription = "Foto adjunta",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp))
                                    )
                                }
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(8.dp)
                                        .clip(RoundedCornerShape(50)).clickable { foto = null }
                                ) { IconoCirculo(Icons.Filled.Close, RojoError, 34.dp) }
                            }
                        }
                        else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotonCapsulaSecundario("Cámara", {
                                val archivo = Fotos.nuevoArchivo(context)
                                archivoCamara = archivo
                                camara.launch(Fotos.uriPara(context, archivo))
                            }, Modifier.weight(1f), icono = Icons.Filled.CameraAlt)
                            BotonCapsulaSecundario("Galería", {
                                galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }, Modifier.weight(1f), icono = Icons.Filled.Image)
                        }
                    }
                }
                error?.let { MensajeVidrio(it, esError = true) }
            }
            Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                BotonCapsula("Enviar solicitud", {
                    error = vm.reportarProblema(categoria, descripcion, foto, onAtras)
                }, Modifier.fillMaxWidth(), icono = Icons.Filled.Send, habilitado = !procesando)
            }
        }
    }
}

// RF-P08/P09/P12: seguimiento del ticket, confirmación de la solución y calificación.
@Composable
fun TicketDetalleScreen(vm: PortalViewModel, id: Int, onAtras: () -> Unit) {
    val lista by vm.servicios.collectAsState()
    val detalle by remember(id) { vm.detalleServicio(id) }.collectAsState(initial = null)
    val s: SolicitudServicioDto? = detalle ?: lista.firstOrNull { it.id == id }
    var reabrir by remember { mutableStateOf(false) }
    LaunchedEffect(id, lista) { vm.refrescarDetalleServicio(id) }

    FondoAndino {
        Column(Modifier.fillMaxSize()) {
            BarraVidrio(s?.numero ?: "Solicitud", s?.let { CATEGORIAS_SERVICIO[it.categoria] }, onAtras = onAtras)
            if (s == null) {
                Box(Modifier.padding(16.dp)) { VacioVidrio(Icons.Filled.SupportAgent, "Cargando la solicitud…", null) }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { EstadoTicketCard(s) }
                    item {
                        TarjetaVidrio {
                            Text("Tu reporte", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(s.descripcion ?: "", style = MaterialTheme.typography.bodyLarge)
                            if (s.tieneFoto == true) {
                                Spacer(Modifier.height(10.dp))
                                FotoRemota(vm, s.id)
                            }
                        }
                    }
                    if (s.solucion != null) {
                        item {
                            TarjetaVidrio(tinte = TurquesaLago) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconoCirculo(Icons.Filled.Lightbulb, TurquesaLago)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Solución del agente", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(s.solucion, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    if ((s.estado == "RESUELTA" || s.estado == "CERRADA") && s.calificacion == null) {
                        item(key = "calificar-${s.id}") { CalificarCard { estrellas, comentario -> vm.calificar(s, estrellas, comentario) } }
                    }
                    if (s.calificacion != null) {
                        item {
                            TarjetaVidrio {
                                Text("Tu calificación", style = MaterialTheme.typography.titleMedium)
                                Estrellas(s.calificacion, null)
                                s.comentarioCalificacion?.let { Text("“$it”", color = TextoSecundario) }
                            }
                        }
                    }
                    val historial = s.historial.orEmpty()
                    if (historial.isNotEmpty()) {
                        item {
                            TarjetaVidrio {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconoCirculo(Icons.Filled.History, AzulAndino, 34.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Historial", style = MaterialTheme.typography.titleMedium)
                                }
                                historial.forEach { e ->
                                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                                        Capsula(textoEstadoServicio(e.estado), colorEstadoServicio(e.estado))
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(Formato.fechaHora(e.fecha) + (e.usuarioNombre?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                                            e.nota?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (s.estado == "RESUELTA") {
                    Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                        Text("¿Se resolvió tu problema?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotonCapsulaSecundario("No, reabrir", { reabrir = true }, Modifier.weight(1f), icono = Icons.Filled.Replay, color = RojoError)
                            BotonCapsula("Sí, confirmar", { vm.confirmarSolucion(s) }, Modifier.weight(1f), icono = Icons.Filled.CheckCircle, color = VerdeExito)
                        }
                    }
                }
            }
        }
    }

    if (s != null && reabrir) {
        var motivo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reabrir = false },
            title = { Text("Reabrir la solicitud") },
            text = { CampoVidrio(motivo, { motivo = it.take(300) }, "¿Qué sigue fallando?", lineas = 3) },
            confirmButton = { TextButton(onClick = { reabrir = false; vm.reabrir(s, motivo) }) { Text("Reabrir", color = RojoError, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { reabrir = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun EstadoTicketCard(s: SolicitudServicioDto) {
    val color = colorEstadoServicio(s.estado)
    TarjetaVidrio(tinte = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoCirculo(Icons.Filled.SupportAgent, color, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(textoEstadoServicio(s.estado), style = MaterialTheme.typography.titleLarge, color = AzulAndino)
                Text("Creada ${Formato.fechaHora(s.creadoEn)}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
        }
        Spacer(Modifier.height(10.dp))
        FilaDato("Agente", s.agenteNombre ?: "En cola general")
        if (s.prioridad == "ALTA") {
            Spacer(Modifier.height(4.dp))
            Capsula("Atención preferente · respuesta en 4 h", DoradoInca, icono = Icons.Filled.Verified)
        } else if (s.estado == "ABIERTA" || s.estado == "EN_ATENCION") {
            FilaDato("Tiempo de respuesta", "hasta ${Formato.fechaHora(s.slaHasta)}")
        }
        if (s.resueltaEn != null) FilaDato("Resuelta", Formato.fechaHora(s.resueltaEn))
    }
}

@Composable
private fun FotoRemota(vm: PortalViewModel, id: Int) {
    val bytes by produceState<ByteArray?>(initialValue = null, id) { value = vm.foto(id) }
    val imagen = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (imagen == null) {
        Text("Cargando foto…", color = TextoSecundario, style = MaterialTheme.typography.labelMedium)
    } else {
        Image(imagen, contentDescription = "Foto del problema", contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp)))
    }
}

@Composable
private fun CalificarCard(onEnviar: (Int, String) -> Unit) {
    var estrellas by rememberSaveable { mutableIntStateOf(0) }
    var comentario by rememberSaveable { mutableStateOf("") }
    TarjetaVidrio(tinte = DoradoInca) {
        Text("Califica la atención", style = MaterialTheme.typography.titleMedium)
        Text("Solo puedes calificar una vez.", color = TextoSecundario, style = MaterialTheme.typography.labelMedium)
        Estrellas(estrellas, { estrellas = it })
        CampoVidrio(comentario, { comentario = it.take(300) }, "Comentario (opcional)", lineas = 2)
        Spacer(Modifier.height(10.dp))
        BotonCapsula("Enviar calificación", { onEnviar(estrellas, comentario) }, Modifier.fillMaxWidth(), icono = Icons.Filled.Star,
            color = DoradoInca, habilitado = estrellas > 0)
    }
}

@Composable
private fun Estrellas(valor: Int, onCambio: ((Int) -> Unit)?) {
    // zIndex: el campo de comentario (hermano siguiente) cubría el área táctil de las estrellas
    Row(Modifier.zIndex(1f).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        (1..5).forEach { i ->
            val icono = if (i <= valor) Icons.Filled.Star else Icons.Filled.StarBorder
            if (onCambio != null) {
                // IconButton: área táctil de 48 dp y manejo de clic de Material 3
                IconButton(onClick = { onCambio(i) }) {
                    Icon(icono, contentDescription = "$i estrellas", tint = DoradoInca, modifier = Modifier.size(34.dp))
                }
            } else {
                Icon(icono, contentDescription = "$i estrellas", tint = DoradoInca, modifier = Modifier.size(34.dp).padding(2.dp))
            }
        }
    }
}
