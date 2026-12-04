package com.crmandino.portal.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.crmandino.portal.data.local.BaseDatos
import com.crmandino.portal.data.local.CacheEntity
import com.crmandino.portal.data.local.EstadoOperacion
import com.crmandino.portal.data.local.OperacionEntity
import com.crmandino.portal.data.local.SesionLocal
import com.crmandino.portal.data.local.TipoOperacion
import com.crmandino.portal.data.local.UsuarioPortal
import com.crmandino.portal.data.remote.ApiService
import com.crmandino.portal.data.remote.CalificacionRequest
import com.crmandino.portal.data.remote.CotizacionDto
import com.crmandino.portal.data.remote.EstadoServicioRequest
import com.crmandino.portal.data.remote.ItemRequest
import com.crmandino.portal.data.remote.LoginRequest
import com.crmandino.portal.data.remote.MarcarLeidasRequest
import com.crmandino.portal.data.remote.NotificacionDto
import com.crmandino.portal.data.remote.OfertaDto
import com.crmandino.portal.data.remote.PerfilDto
import com.crmandino.portal.data.remote.PerfilRequest
import com.crmandino.portal.data.remote.ProductoDto
import com.crmandino.portal.data.remote.RegistroRequest
import com.crmandino.portal.data.remote.RespuestaCotizacionRequest
import com.crmandino.portal.data.remote.RespuestaOfertaRequest
import com.crmandino.portal.data.remote.ServicioRequest
import com.crmandino.portal.data.remote.SolicitudCotizacionDto
import com.crmandino.portal.data.remote.SolicitudCotizacionRequest
import com.crmandino.portal.data.remote.SolicitudServicioDto
import com.crmandino.portal.util.Notificador
import com.crmandino.portal.util.Resultado
import com.crmandino.portal.util.llamarApi
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import java.util.UUID

// Datos de una operación de la cola (solo se llenan los campos que usa cada tipo).
data class DatosOperacion(
    val uuid: String? = null,
    val productos: List<ItemRequest>? = null,
    val comentario: String? = null,
    val idRemoto: Int? = null,
    val decision: String? = null,
    val motivo: String? = null,
    val categoria: String? = null,
    val descripcion: String? = null,
    val fotoRuta: String? = null,
    val estado: String? = null,
    val nota: String? = null,
    val version: Int? = null,
    val calificacion: Int? = null,
    val telefono: String? = null,
    val aceptaOfertas: Boolean? = null
)

data class ResultadoEnvio(val enviadas: Int, val problema: String?, val reintentar: Boolean)

/**
 * Repositorio único del Portal del Cliente.
 * LECTURA: las pantallas observan la caché de Room (funciona sin conexión) y "refrescar" la actualiza desde la API.
 * ESCRITURA: cada acción del cliente se guarda primero en la COLA y luego se envía; si no hay internet,
 * queda pendiente y el SyncWorker la envía al volver la conexión (sin duplicados gracias al UUID).
 */
class PortalRepository(
    private val context: Context,
    private val db: BaseDatos,
    private val api: ApiService,
    private val sesion: SesionLocal,
    private val programarEnvio: () -> Unit
) {
    private val gson = Gson()
    private val cache = db.cacheDao()
    private val cola = db.operacionDao()
    private val mutex = Mutex()

    // ================================================================ sesión
    fun usuarioGuardado(): UsuarioPortal? = if (sesion.sesionActiva) sesion.usuario() else null

    var servidor: String
        get() = sesion.baseUrl
        set(valor) { sesion.baseUrl = valor }

    suspend fun login(correo: String, clave: String): Resultado<UsuarioPortal> {
        val limpio = correo.trim().lowercase()
        return when (val r = llamarApi { api.login(LoginRequest(limpio, clave)) }) {
            is Resultado.Ok -> abrirSesion(r.dato.token, r.dato.usuario, clave)
            is Resultado.Error -> {
                // Sin conexión (o servidor caído): puede entrar quien ya inició sesión antes en este celular
                if (r.sinConexion || (r.codigo ?: 0) >= 500) {
                    sesion.validarIngresoOffline(limpio, clave)?.let { return Resultado.Ok(it) }
                    Resultado.Error(r.mensaje + " Sin conexión solo puede entrar una cuenta que ya ingresó antes en este celular.")
                } else r
            }
        }
    }

    // Inicio de sesión con Google (API externa). 404 SIN_CUENTA = la cuenta de Google aún no está registrada.
    suspend fun loginGoogle(idToken: String): Resultado<UsuarioPortal> =
        when (val r = llamarApi { api.loginGoogle(com.crmandino.portal.data.remote.GoogleLoginRequest(idToken)) }) {
            is Resultado.Ok -> abrirSesion(r.dato.token, r.dato.usuario, "")
            is Resultado.Error -> r
        }

    suspend fun registrar(datos: RegistroRequest): Resultado<Pair<UsuarioPortal, Boolean>> =
        when (val r = llamarApi { api.registrar(datos) }) {
            is Resultado.Ok -> when (val s = abrirSesion(r.dato.token, r.dato.usuario, datos.clave)) {
                is Resultado.Ok -> Resultado.Ok(s.dato to (r.dato.vinculadoAClienteExistente == true))
                is Resultado.Error -> s
            }
            is Resultado.Error -> r
        }

    private suspend fun abrirSesion(token: String?, u: com.crmandino.portal.data.remote.UsuarioDto?, clave: String): Resultado<UsuarioPortal> {
        if (token == null || u == null || u.clienteId == null) return Resultado.Error("Respuesta incompleta del servidor.")
        val usuario = UsuarioPortal(u.id, u.nombre ?: "", u.correo ?: "", u.clienteId, u.empresa ?: "")
        if (usuario.id != sesion.ultimoUsuarioId) {
            // Otro usuario en este celular: se borran los datos del anterior
            db.withTransaction { cache.borrarTodo(); cola.borrarTodo() }
        }
        sesion.guardarSesion(token, usuario, clave)
        return Resultado.Ok(usuario)
    }

    fun cerrarSesion() = sesion.cerrarSesion()

    // ================================================================ caché (lectura)
    private inline fun <reified T> observar(clave: String): Flow<T?> {
        val tipo = object : TypeToken<T>() {}.type
        return cache.observar(clave).map { fila -> fila?.let { runCatching { gson.fromJson<T>(it.json, tipo) }.getOrNull() } }
    }

    private suspend fun guardar(clave: String, dato: Any) = cache.guardar(CacheEntity(clave, gson.toJson(dato)))

    val productos: Flow<List<ProductoDto>> = observar<List<ProductoDto>>(C_PRODUCTOS).map { it.orEmpty() }
    val solicitudes: Flow<List<SolicitudCotizacionDto>> = observar<List<SolicitudCotizacionDto>>(C_SOLICITUDES).map { it.orEmpty() }
    val cotizaciones: Flow<List<CotizacionDto>> = observar<List<CotizacionDto>>(C_COTIZACIONES).map { it.orEmpty() }
    val servicios: Flow<List<SolicitudServicioDto>> = observar<List<SolicitudServicioDto>>(C_SERVICIOS).map { it.orEmpty() }
    val ofertas: Flow<List<OfertaDto>> = observar<List<OfertaDto>>(C_OFERTAS).map { it.orEmpty() }
    val notificaciones: Flow<List<NotificacionDto>> = observar<List<NotificacionDto>>(C_NOTIFICACIONES).map { it.orEmpty() }
    val perfil: Flow<PerfilDto?> = observar<PerfilDto>(C_PERFIL)
    val operaciones: Flow<List<OperacionEntity>> = cola.observarTodas()

    fun detalleServicio(id: Int): Flow<SolicitudServicioDto?> = observar<SolicitudServicioDto>("servicio_$id")

    // ================================================================ refrescar desde la API
    // Devuelve null si todo salió bien, o el mensaje del primer error.
    suspend fun refrescarTodo(): String? {
        val errores = listOf(
            refrescarPerfil(), refrescarProductos(), refrescarCotizaciones(),
            refrescarSolicitudes(), refrescarServicios(), refrescarOfertas(), refrescarNotificaciones()
        )
        return errores.firstOrNull { it != null }
    }

    suspend fun refrescarPerfil(): String? = refrescar({ api.perfil() }) { it.dato?.let { p -> guardar(C_PERFIL, p) } }
    suspend fun refrescarProductos(): String? = refrescar({ api.productos() }) { guardar(C_PRODUCTOS, it.datos.orEmpty()) }
    suspend fun refrescarCotizaciones(): String? = refrescar({ api.cotizaciones() }) { guardar(C_COTIZACIONES, it.datos.orEmpty()) }
    suspend fun refrescarSolicitudes(): String? = refrescar({ api.solicitudesCotizacion() }) { guardar(C_SOLICITUDES, it.datos.orEmpty()) }
    suspend fun refrescarServicios(): String? = refrescar({ api.solicitudesServicio() }) { guardar(C_SERVICIOS, it.datos.orEmpty()) }
    suspend fun refrescarOfertas(): String? = refrescar({ api.ofertas() }) { guardar(C_OFERTAS, it.datos.orEmpty()) }

    suspend fun refrescarDetalleServicio(id: Int): String? =
        refrescar({ api.solicitudServicio(id) }) { r -> r.dato?.let { guardar("servicio_$id", it) } }

    private suspend fun <T> refrescar(llamada: suspend () -> retrofit2.Response<T>, alGuardar: suspend (T) -> Unit): String? =
        when (val r = llamarApi(llamada)) {
            is Resultado.Ok -> { alGuardar(r.dato); null }
            is Resultado.Error -> r.mensaje
        }

    // Foto del ticket (se descarga con el token de la sesión)
    suspend fun foto(id: Int): ByteArray? = try {
        val r = api.foto(id)
        if (r.isSuccessful) r.body()?.bytes() else null
    } catch (e: IOException) {
        null
    }

    // ================================================================ notificaciones
    // Descarga las notificaciones y muestra en el sistema las nuevas (las que aún no se mostraron).
    suspend fun refrescarNotificaciones(): String? = when (val r = llamarApi { api.notificaciones() }) {
        is Resultado.Ok -> {
            val lista = r.dato.datos.orEmpty()
            guardar(C_NOTIFICACIONES, lista)
            val maximo = lista.maxOfOrNull { it.id } ?: 0L
            val ultima = sesion.ultimaNotificacion
            if (ultima < 0) {
                sesion.ultimaNotificacion = maximo   // primera vez: no se inunda al usuario con avisos antiguos
            } else {
                lista.filter { it.id > ultima && it.leida != true }.sortedBy { it.id }.takeLast(5).forEach {
                    Notificador.mostrar(context, it.id.toInt(), it.titulo ?: "CRM Andino", it.cuerpo ?: "")
                }
                if (maximo > ultima) sesion.ultimaNotificacion = maximo
            }
            null
        }
        is Resultado.Error -> r.mensaje
    }

    suspend fun marcarNotificacionesLeidas() {
        if (llamarApi { api.marcarLeidas(MarcarLeidasRequest(null)) } is Resultado.Ok) refrescarNotificaciones()
    }

    // ================================================================ escrituras (cola)
    private suspend fun encolar(tipo: String, datos: DatosOperacion, descripcion: String) {
        cola.insertar(OperacionEntity(uuidOperacion = UUID.randomUUID().toString(), tipo = tipo, payload = gson.toJson(datos), descripcion = descripcion))
        programarEnvio()
    }

    suspend fun solicitarCotizacion(items: Map<ProductoDto, Int>, comentario: String) {
        val productos = items.filter { it.value > 0 }.map { ItemRequest(it.key.id, it.value) }
        val resumen = items.filter { it.value > 0 }.entries.joinToString { "${it.value} × ${it.key.nombre}" }
        encolar(
            TipoOperacion.SOLICITAR_COTIZACION,
            DatosOperacion(uuid = UUID.randomUUID().toString(), productos = productos, comentario = comentario.ifBlank { null }),
            "Solicitud de cotización: $resumen"
        )
    }

    suspend fun responderCotizacion(c: CotizacionDto, aceptar: Boolean, motivo: String?, comentario: String?) {
        encolar(
            TipoOperacion.RESPONDER_COTIZACION,
            DatosOperacion(idRemoto = c.id, decision = if (aceptar) "ACEPTAR" else "RECHAZAR", motivo = motivo, comentario = comentario),
            "${if (aceptar) "Aceptar" else "Rechazar"} cotización ${c.numero}"
        )
    }

    // Semana 16: pago con QR (Yape / Plin) de la cotización aceptada. Necesita conexión.
    // Devuelve null si salió bien o el mensaje de error.
    suspend fun pagarCotizacion(c: CotizacionDto, metodo: String): String? =
        when (val r = llamarApi { api.pagarCotizacion(UUID.randomUUID().toString(), c.id, com.crmandino.portal.data.remote.PagoRequest(metodo)) }) {
            is com.crmandino.portal.util.Resultado.Ok -> { refrescarCotizaciones(); null }
            is com.crmandino.portal.util.Resultado.Error -> r.mensaje
        }

    suspend fun reportarProblema(categoria: String, descripcion: String, foto: File?) {
        encolar(
            TipoOperacion.CREAR_SERVICIO,
            DatosOperacion(uuid = UUID.randomUUID().toString(), categoria = categoria, descripcion = descripcion, fotoRuta = foto?.absolutePath),
            "Solicitud de servicio (${categoria.lowercase()})${if (foto != null) " con foto" else ""}"
        )
    }

    suspend fun cambiarEstadoServicio(s: SolicitudServicioDto, estado: String, nota: String?) {
        encolar(
            TipoOperacion.ESTADO_SERVICIO,
            DatosOperacion(idRemoto = s.id, estado = estado, nota = nota, version = s.version),
            if (estado == "CERRADA") "Confirmar solución de ${s.numero}" else "Reabrir ${s.numero}"
        )
    }

    suspend fun calificar(s: SolicitudServicioDto, estrellas: Int, comentario: String?) {
        encolar(TipoOperacion.CALIFICAR, DatosOperacion(idRemoto = s.id, calificacion = estrellas, comentario = comentario), "Calificar ${s.numero} con $estrellas ★")
    }

    suspend fun meInteresa(o: OfertaDto) {
        encolar(TipoOperacion.ME_INTERESA, DatosOperacion(idRemoto = o.campanaId), "Me interesa: ${o.titulo}")
    }

    suspend fun actualizarPerfil(telefono: String?, aceptaOfertas: Boolean?) {
        encolar(TipoOperacion.PERFIL, DatosOperacion(telefono = telefono, aceptaOfertas = aceptaOfertas), "Actualizar mi perfil")
    }

    suspend fun descartarOperacion(id: Int) = cola.eliminar(id)

    suspend fun reintentarOperacion(id: Int) {
        val op = cola.porId(id) ?: return
        // Nuevo UUID: el reintento es una operación nueva para el servidor
        cola.actualizar(op.copy(uuidOperacion = UUID.randomUUID().toString(), estado = EstadoOperacion.PENDIENTE, intentos = 0, mensajeError = null))
        programarEnvio()
    }

    // ================================================================ envío de la cola
    suspend fun enviarPendientes(): ResultadoEnvio = mutex.withLock {
        if (sesion.token == null) return ResultadoEnvio(0, "Inicia sesión para enviar tus operaciones.", false)
        cola.reiniciarEnviando()
        var enviadas = 0
        for (op in cola.paraEnviar()) {
            cola.actualizar(op.copy(estado = EstadoOperacion.ENVIANDO))
            val r = try {
                enviar(op)
            } catch (e: IOException) {
                Resultado.Error("Sin conexión con el servidor")
            }
            when {
                r is Resultado.Ok -> { cola.eliminar(op.id); enviadas++ }
                r is Resultado.Error && (r.sinConexion || (r.codigo ?: 0) >= 500 || r.codigo == 401) -> {
                    cola.actualizar(op.copy(estado = EstadoOperacion.PENDIENTE, intentos = op.intentos + 1, mensajeError = r.mensaje))
                    return ResultadoEnvio(enviadas, r.mensaje, reintentar = r.codigo != 401)
                }
                r is Resultado.Error -> {
                    // El servidor la rechazó (validación, ya respondida, vencida...): el cliente decide qué hacer
                    cola.actualizar(op.copy(estado = EstadoOperacion.ERROR, intentos = op.intentos + 1, mensajeError = r.mensaje))
                }
            }
        }
        if (enviadas > 0) refrescarTodo()
        ResultadoEnvio(enviadas, null, false)
    }

    private suspend fun enviar(op: OperacionEntity): Resultado<Any> {
        val d = gson.fromJson(op.payload, DatosOperacion::class.java)
        val uuid = op.uuidOperacion
        return when (op.tipo) {
            TipoOperacion.SOLICITAR_COTIZACION ->
                llamarApi { api.solicitarCotizacion(uuid, SolicitudCotizacionRequest(d.uuid!!, d.productos.orEmpty(), d.comentario)) }
            TipoOperacion.RESPONDER_COTIZACION ->
                llamarApi { api.responderCotizacion(uuid, d.idRemoto!!, RespuestaCotizacionRequest(d.decision!!, d.motivo, d.comentario)) }
            TipoOperacion.CREAR_SERVICIO -> {
                val r = llamarApi { api.crearSolicitudServicio(uuid, ServicioRequest(d.uuid!!, d.categoria!!, d.descripcion!!)) }
                if (r is Resultado.Ok) {
                    val id = r.dato.dato?.id
                    val archivo = d.fotoRuta?.let { File(it) }
                    if (id != null && archivo != null && archivo.exists()) {
                        // La foto se sube después de crear el ticket (POST binario image/jpeg)
                        llamarApi { api.subirFoto(id, archivo.asRequestBody("image/jpeg".toMediaType())) }
                        archivo.delete()
                    }
                }
                r
            }
            TipoOperacion.ESTADO_SERVICIO ->
                llamarApi { api.cambiarEstadoServicio(uuid, d.idRemoto!!, EstadoServicioRequest(d.estado!!, d.nota, d.version)) }
            TipoOperacion.CALIFICAR ->
                llamarApi { api.calificar(uuid, d.idRemoto!!, CalificacionRequest(d.calificacion!!, d.comentario)) }
            TipoOperacion.ME_INTERESA ->
                llamarApi { api.meInteresa(uuid, d.idRemoto!!, RespuestaOfertaRequest()) }
            TipoOperacion.PERFIL ->
                llamarApi { api.actualizarPerfil(uuid, PerfilRequest(d.telefono, d.aceptaOfertas)) }
            else -> Resultado.Error("Operación desconocida", 0)
        }
    }

    companion object {
        private const val C_PRODUCTOS = "productos"
        private const val C_SOLICITUDES = "solicitudes"
        private const val C_COTIZACIONES = "cotizaciones"
        private const val C_SERVICIOS = "servicios"
        private const val C_OFERTAS = "ofertas"
        private const val C_NOTIFICACIONES = "notificaciones"
        private const val C_PERFIL = "perfil"
    }
}
