package com.crmandino.portal.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crmandino.portal.data.local.EstadoOperacion
import com.crmandino.portal.data.local.OperacionEntity
import com.crmandino.portal.data.remote.CotizacionDto
import com.crmandino.portal.data.remote.NotificacionDto
import com.crmandino.portal.data.remote.OfertaDto
import com.crmandino.portal.data.remote.PerfilDto
import com.crmandino.portal.data.remote.ProductoDto
import com.crmandino.portal.data.remote.SolicitudCotizacionDto
import com.crmandino.portal.data.remote.SolicitudServicioDto
import com.crmandino.portal.data.repository.PortalRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

// Categorías de servicio que acepta la API y su texto para el cliente.
val CATEGORIAS_SERVICIO = linkedMapOf(
    "FACTURACION" to "Facturación",
    "ACCESO" to "Acceso",
    "ERROR_SISTEMA" to "Error del sistema",
    "CAPACITACION" to "Capacitación",
    "OTRO" to "Otro"
)

// Motivos de rechazo de una cotización (RF-P05).
val MOTIVOS_RECHAZO = linkedMapOf(
    "PRECIO" to "Precio",
    "PLAZO" to "Plazo",
    "OTRA_EMPRESA" to "Otra empresa",
    "OTRO" to "Otro"
)

/**
 * ViewModel del Portal: expone los datos de la caché (Room) como StateFlow y recibe las acciones del cliente.
 * Mientras la app está abierta revisa cada 30 s si hay notificaciones nuevas.
 */
class PortalViewModel(private val repo: PortalRepository, val conectado: StateFlow<Boolean>) : ViewModel() {

    private fun <T> Flow<T>.estado(inicial: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)

    val productos = repo.productos.estado(emptyList())
    val solicitudes = repo.solicitudes.estado(emptyList())
    val cotizaciones = repo.cotizaciones.estado(emptyList())
    val servicios = repo.servicios.estado(emptyList())
    val ofertas = repo.ofertas.estado(emptyList())
    val notificaciones = repo.notificaciones.estado(emptyList())
    val perfil: StateFlow<PerfilDto?> = repo.perfil.estado(null)
    val operaciones: StateFlow<List<OperacionEntity>> = repo.operaciones.estado(emptyList())
    val pendientes: StateFlow<Int> = repo.operaciones.map { l -> l.count { it.estado != EstadoOperacion.ERROR } }.estado(0)
    val noLeidas: StateFlow<Int> = repo.notificaciones.map { l -> l.count { it.leida != true } }.estado(0)

    var actualizando by mutableStateOf(false)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    private var sondeo: Job? = null

    fun detalleServicio(id: Int): Flow<SolicitudServicioDto?> = repo.detalleServicio(id)

    fun refrescar() {
        if (actualizando) return
        viewModelScope.launch {
            actualizando = true
            repo.enviarPendientes()
            val error = repo.refrescarTodo()
            if (error != null) avisar(if (conectado.value) error else "Sin conexión: estás viendo los últimos datos guardados.", true)
            actualizando = false
        }
    }

    fun refrescarDetalleServicio(id: Int) = viewModelScope.launch { repo.refrescarDetalleServicio(id) }

    suspend fun foto(id: Int): ByteArray? = repo.foto(id)

    // Revisión periódica de notificaciones mientras la app está abierta
    fun iniciarSondeo() {
        if (sondeo?.isActive == true) return
        sondeo = viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                if (conectado.value) {
                    repo.enviarPendientes()
                    repo.refrescarNotificaciones()
                    repo.refrescarCotizaciones()
                    repo.refrescarServicios()
                }
            }
        }
    }

    fun marcarLeidas() = viewModelScope.launch { repo.marcarNotificacionesLeidas() }

    // ---------- acciones del cliente (se guardan en la cola y se envían) ----------
    private fun accion(textoOk: String, bloque: suspend () -> Unit) = viewModelScope.launch {
        bloque()
        val envio = repo.enviarPendientes()
        when {
            envio.problema == null -> avisar(textoOk)
            !conectado.value || envio.reintentar -> avisar("$textoOk Se enviará cuando haya conexión (queda pendiente).")
            else -> avisar(envio.problema, true)
        }
    }

    fun solicitarCotizacion(items: Map<ProductoDto, Int>, comentario: String, alTerminar: () -> Unit) {
        if (items.values.none { it > 0 }) { avisar("Elige al menos un producto.", true); return }
        accion("Solicitud registrada. Te avisaremos cuando tengas tu cotización.") { repo.solicitarCotizacion(items, comentario.trim()) }
        alTerminar()
    }

    fun aceptarCotizacion(c: CotizacionDto) =
        accion("¡Cotización ${c.numero} aceptada! Tu asesor coordinará la entrega.") { repo.responderCotizacion(c, true, null, null) }

    fun pagarCotizacion(c: CotizacionDto, metodo: String, alTerminar: () -> Unit) = viewModelScope.launch {
        if (!conectado.value) { avisar("Necesitas conexión a internet para pagar.", true); return@launch }
        val error = repo.pagarCotizacion(c, metodo)
        if (error == null) { avisar("¡Pago registrado! Tu asesor ya fue notificado."); alTerminar() } else avisar(error, true)
    }

    fun rechazarCotizacion(c: CotizacionDto, motivo: String, comentario: String) =
        accion("Registramos tu respuesta. Gracias por contarnos el motivo.") { repo.responderCotizacion(c, false, motivo, comentario.trim().ifBlank { null }) }

    fun reportarProblema(categoria: String?, descripcion: String, foto: File?, alTerminar: () -> Unit): String? {
        val error = when {
            categoria == null -> "Elige una categoría"
            descripcion.trim().length < 20 -> "Describe el problema con al menos 20 caracteres"
            else -> null
        }
        if (error != null) return error
        accion("Solicitud registrada. Un agente la atenderá pronto.") { repo.reportarProblema(categoria!!, descripcion.trim(), foto) }
        alTerminar()
        return null
    }

    fun confirmarSolucion(s: SolicitudServicioDto) = accion("Gracias por confirmar. Califica la atención ★") { repo.cambiarEstadoServicio(s, "CERRADA", null) }

    fun reabrir(s: SolicitudServicioDto, motivo: String) = accion("Reabrimos tu solicitud; el agente la revisará.") { repo.cambiarEstadoServicio(s, "EN_ATENCION", motivo.trim().ifBlank { null }) }

    fun calificar(s: SolicitudServicioDto, estrellas: Int, comentario: String) =
        accion("¡Gracias por tu calificación!") { repo.calificar(s, estrellas, comentario.trim().ifBlank { null }) }

    fun meInteresa(o: OfertaDto) = accion("¡Listo! Tu asesor te contactará pronto.") { repo.meInteresa(o) }

    fun guardarPerfil(telefono: String?, aceptaOfertas: Boolean?) {
        if (telefono != null && !Regex("^9\\d{8}$").matches(telefono)) { avisar("El celular debe tener 9 dígitos y empezar en 9.", true); return }
        accion("Perfil actualizado.") { repo.actualizarPerfil(telefono, aceptaOfertas) }
    }

    fun descartarOperacion(op: OperacionEntity) = viewModelScope.launch { repo.descartarOperacion(op.id) }
    fun reintentarOperacion(op: OperacionEntity) = viewModelScope.launch { repo.reintentarOperacion(op.id); repo.enviarPendientes() }

    fun avisar(texto: String, error: Boolean = false) {
        mensaje = texto
        mensajeEsError = error
        viewModelScope.launch {
            delay(5_000)
            if (mensaje == texto) mensaje = null
        }
    }

    fun cerrarMensaje() { mensaje = null }

    // Para las tarjetas del inicio
    fun cotizacionesPorResponder(lista: List<CotizacionDto>) = lista.filter { it.estado == "ENVIADA" }
    fun ticketsAbiertos(lista: List<SolicitudServicioDto>) = lista.filter { it.estado != "CERRADA" }
    fun ultimas(lista: List<NotificacionDto>, n: Int = 3) = lista.take(n)
    fun solicitudesEnCurso(lista: List<SolicitudCotizacionDto>) = lista.filter { it.estado != "CERRADA" }
}
