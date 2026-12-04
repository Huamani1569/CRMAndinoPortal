package com.crmandino.portal.data.remote

// DTO: la forma EXACTA del JSON que envía y recibe la API REST (Portal del Cliente).
// Los campos son opcionales (?) para que la app no se caiga si el servidor omite alguno.

// ---------- Respuestas genéricas ----------
data class ListaResponse<T>(val servidorTiempo: String?, val total: Int?, val datos: List<T>?)
data class DatoResponse<T>(val dato: T?, val duplicada: Boolean?)

// ---------- Sesión y registro ----------
data class LoginRequest(val correo: String, val clave: String, val app: String = "PORTAL")

data class UsuarioDto(
    val id: Int,
    val nombre: String?,
    val correo: String?,
    val rol: String?,
    val clienteId: Int?,
    val empresa: String?
)

data class LoginResponse(val token: String?, val usuario: UsuarioDto?, val vinculadoAClienteExistente: Boolean?)

data class RegistroRequest(
    val ruc: String,
    val razonSocial: String,
    val contacto: String,
    val telefono: String,
    val correo: String,
    val clave: String,
    val aceptaTratamientoDatos: Boolean,
    val aceptaOfertas: Boolean,
    val googleIdToken: String? = null      // registro con Google: el correo lo confirma Google
)

data class GoogleLoginRequest(val idToken: String, val app: String = "PORTAL")

// ---------- Perfil ----------
data class EmpresaDto(val id: Int?, val ruc: String?, val razonSocial: String?, val clienteDesde: String?)

data class PerfilDto(
    val nombre: String?,
    val correo: String?,
    val telefono: String?,
    val empresa: EmpresaDto?,
    val aceptaOfertas: Boolean?,
    val vendedorAsignado: String?,
    val clientePreferente: Boolean?
)

data class PerfilRequest(val telefono: String?, val aceptaOfertas: Boolean?)

// ---------- Catálogo ----------
data class ProductoDto(val id: Int, val codigo: String?, val nombre: String?, val categoria: String?, val precio: Double?)

// ---------- Solicitudes de cotización (lead con canal PORTAL) ----------
data class ItemRequest(val productoId: Int, val cantidad: Int)

data class SolicitudCotizacionRequest(val uuid: String, val productos: List<ItemRequest>, val comentario: String?)

data class ProductoSolicitadoDto(val productoId: Int?, val nombre: String?, val cantidad: Int?)

data class SolicitudCotizacionDto(
    val id: Int,
    val uuid: String?,
    val codigo: String?,
    val estado: String?,          // RECIBIDA, EN_PREPARACION, COTIZADA, CERRADA
    val etapa: String?,
    val productos: List<ProductoSolicitadoDto>?,
    val comentario: String?,
    val vendedorNombre: String?,
    val cotizacionId: Int?,
    val creadoEn: String?
)

// ---------- Cotizaciones ----------
data class ItemCotizacionDto(val productoId: Int?, val nombre: String?, val cantidad: Int?, val precioUnit: Double?, val subtotal: Double?)

data class CotizacionDto(
    val id: Int,
    val uuid: String?,
    val numero: String?,
    val empresa: String?,
    val vendedorNombre: String?,
    val items: List<ItemCotizacionDto>?,
    val subtotal: Double?,
    val descuentoPct: Double?,
    val total: Double?,
    val estado: String?,          // ENVIADA, ACEPTADA, RECHAZADA, VENCIDA
    val vigenciaHasta: String?,
    val diasParaVencer: Int?,
    val motivoRechazo: String?,
    val comentarioRechazo: String?,
    val enviadaEn: String?,
    val respondidaEn: String?,
    val version: Int?,
    val pagadaEn: String? = null,   // Semana 16: pago con QR
    val pagoCodigo: String? = null,
    val pagoMetodo: String? = null
)

data class PagoRequest(val metodo: String)

data class RespuestaCotizacionRequest(val decision: String, val motivo: String?, val comentario: String?)

// ---------- Servicio al cliente ----------
data class ServicioRequest(val uuid: String, val categoria: String, val descripcion: String)

data class EventoDto(val estado: String?, val estadoAnterior: String?, val nota: String?, val usuarioNombre: String?, val fecha: String?)

data class SolicitudServicioDto(
    val id: Int,
    val uuid: String?,
    val numero: String?,
    val categoria: String?,
    val descripcion: String?,
    val tieneFoto: Boolean?,
    val prioridad: String?,
    val clientePreferente: Boolean?,
    val agenteNombre: String?,
    val estado: String?,          // ABIERTA, EN_ATENCION, RESUELTA, CERRADA
    val slaHasta: String?,
    val solucion: String?,
    val resueltaEn: String?,
    val cerradaEn: String?,
    val calificacion: Int?,
    val comentarioCalificacion: String?,
    val creadoEn: String?,
    val version: Int?,
    val historial: List<EventoDto>?
)

data class EstadoServicioRequest(val estado: String, val nota: String?, val version: Int?)
data class CalificacionRequest(val calificacion: Int, val comentario: String?)
data class FotoResponse(val fotoUrl: String?, val bytes: Int?)

// ---------- Ofertas (campañas) ----------
data class OfertaDto(
    val campanaId: Int,
    val titulo: String?,
    val descripcion: String?,
    val descuentoPct: Double?,
    val validaHasta: String?,
    val yaRespondio: Boolean?
)

data class RespuestaOfertaRequest(val canal: String = "PUSH")
data class RespuestaOfertaResponse(val leadId: Int?, val mensaje: String?, val duplicada: Boolean?)

// ---------- Notificaciones ----------
data class NotificacionDto(
    val id: Long,
    val tipo: String?,
    val titulo: String?,
    val cuerpo: String?,
    val refTipo: String?,
    val refId: Int?,
    val leida: Boolean?,
    val creadoEn: String?
)

data class NotificacionesResponse(val servidorTiempo: String?, val total: Int?, val noLeidas: Int?, val datos: List<NotificacionDto>?)
data class MarcarLeidasRequest(val hastaId: Long?)
data class MarcadasResponse(val marcadas: Int?)
