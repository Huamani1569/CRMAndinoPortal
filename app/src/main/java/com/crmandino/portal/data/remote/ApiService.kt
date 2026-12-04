package com.crmandino.portal.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Endpoints que usa la app PORTAL DEL CLIENTE (rol cliente).
// Toda escritura envía X-Operacion-UUID: si se reenvía (por ejemplo, al recuperar la conexión) el servidor no la duplica.
interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("api/auth/google")
    suspend fun loginGoogle(@Body body: GoogleLoginRequest): Response<LoginResponse>

    @POST("api/portal/registro")
    suspend fun registrar(@Body body: RegistroRequest): Response<LoginResponse>

    @GET("api/portal/perfil")
    suspend fun perfil(): Response<DatoResponse<PerfilDto>>

    @PUT("api/portal/perfil")
    suspend fun actualizarPerfil(@Header("X-Operacion-UUID") op: String, @Body body: PerfilRequest): Response<DatoResponse<PerfilRequest>>

    @GET("api/productos")
    suspend fun productos(): Response<ListaResponse<ProductoDto>>

    // ---------- Cotizaciones ----------
    @GET("api/portal/solicitudes-cotizacion")
    suspend fun solicitudesCotizacion(): Response<ListaResponse<SolicitudCotizacionDto>>

    @POST("api/portal/solicitudes-cotizacion")
    suspend fun solicitarCotizacion(@Header("X-Operacion-UUID") op: String, @Body body: SolicitudCotizacionRequest): Response<DatoResponse<SolicitudCotizacionDto>>

    @GET("api/cotizaciones")
    suspend fun cotizaciones(): Response<ListaResponse<CotizacionDto>>

    @POST("api/cotizaciones/{id}/pago")
    suspend fun pagarCotizacion(@Header("X-Operacion-UUID") op: String, @Path("id") id: Int, @Body body: PagoRequest): Response<DatoResponse<CotizacionDto>>

    @PUT("api/cotizaciones/{id}/respuesta")
    suspend fun responderCotizacion(@Header("X-Operacion-UUID") op: String, @Path("id") id: Int, @Body body: RespuestaCotizacionRequest): Response<DatoResponse<CotizacionDto>>

    // ---------- Servicio ----------
    @GET("api/servicio/solicitudes")
    suspend fun solicitudesServicio(): Response<ListaResponse<SolicitudServicioDto>>

    @GET("api/servicio/solicitudes/{id}")
    suspend fun solicitudServicio(@Path("id") id: Int): Response<DatoResponse<SolicitudServicioDto>>

    @POST("api/servicio/solicitudes")
    suspend fun crearSolicitudServicio(@Header("X-Operacion-UUID") op: String, @Body body: ServicioRequest): Response<DatoResponse<SolicitudServicioDto>>

    @POST("api/servicio/solicitudes/{id}/foto")
    suspend fun subirFoto(@Path("id") id: Int, @Body foto: RequestBody): Response<FotoResponse>

    @GET("api/servicio/solicitudes/{id}/foto")
    suspend fun foto(@Path("id") id: Int): Response<ResponseBody>

    @PUT("api/servicio/solicitudes/{id}/estado")
    suspend fun cambiarEstadoServicio(@Header("X-Operacion-UUID") op: String, @Path("id") id: Int, @Body body: EstadoServicioRequest): Response<DatoResponse<SolicitudServicioDto>>

    @POST("api/servicio/solicitudes/{id}/calificacion")
    suspend fun calificar(@Header("X-Operacion-UUID") op: String, @Path("id") id: Int, @Body body: CalificacionRequest): Response<DatoResponse<SolicitudServicioDto>>

    // ---------- Ofertas ----------
    @GET("api/portal/ofertas")
    suspend fun ofertas(): Response<ListaResponse<OfertaDto>>

    @POST("api/campanas/{id}/respuesta")
    suspend fun meInteresa(@Header("X-Operacion-UUID") op: String, @Path("id") campanaId: Int, @Body body: RespuestaOfertaRequest): Response<RespuestaOfertaResponse>

    // ---------- Notificaciones ----------
    @GET("api/notificaciones")
    suspend fun notificaciones(): Response<NotificacionesResponse>

    @PUT("api/notificaciones/leidas")
    suspend fun marcarLeidas(@Body body: MarcarLeidasRequest): Response<MarcadasResponse>
}
