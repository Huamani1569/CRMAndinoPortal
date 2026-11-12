package com.crmandino.portal.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crmandino.portal.data.local.SesionLocal
import com.crmandino.portal.data.local.UsuarioPortal
import com.crmandino.portal.data.remote.RegistroRequest
import com.crmandino.portal.data.repository.PortalRepository
import com.crmandino.portal.util.GoogleLogin
import com.crmandino.portal.util.Resultado
import com.crmandino.portal.util.codigoDeError
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

// Errores del formulario de registro, por campo.
data class ErroresRegistro(
    val ruc: String? = null,
    val razonSocial: String? = null,
    val contacto: String? = null,
    val telefono: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val consentimiento: String? = null
) {
    val hayErrores get() = listOf(ruc, razonSocial, contacto, telefono, correo, clave, consentimiento).any { it != null }
}

// Cuenta de Google verificada que todavía no tiene usuario en CRM Andino (se completa el registro).
data class DatosGoogle(val idToken: String, val correo: String, val nombre: String)

// Login y registro del cliente (RF-P01, RF-P02). Las reglas se validan aquí y otra vez en la API.
class AuthViewModel(private val repo: PortalRepository) : ViewModel() {

    var usuario by mutableStateOf(repo.usuarioGuardado())
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensajeError by mutableStateOf<String?>(null)
        private set
    var errorCorreo by mutableStateOf<String?>(null)
        private set
    var errorClave by mutableStateOf<String?>(null)
        private set
    var erroresRegistro by mutableStateOf(ErroresRegistro())
        private set
    var bienvenida by mutableStateOf<String?>(null)
        private set
    var servidor by mutableStateOf(repo.servidor)
        private set
    var pendienteGoogle by mutableStateOf<DatosGoogle?>(null)
        private set

    // "Continuar con Google" (API externa): si la cuenta no existe, se pasa al registro con sus datos.
    fun conGoogle(context: Context, alNecesitarRegistro: () -> Unit) {
        limpiar()
        viewModelScope.launch {
            cargando = true
            GoogleLogin.obtenerIdToken(context).fold(
                onSuccess = { token ->
                    when (val r = repo.loginGoogle(token)) {
                        is Resultado.Ok -> { repo.refrescarTodo(); usuario = r.dato }
                        is Resultado.Error -> {
                            if (codigoDeError(r.cuerpo) == "SIN_CUENTA") {
                                val j = runCatching { Gson().fromJson(r.cuerpo, JsonObject::class.java) }.getOrNull()
                                pendienteGoogle = DatosGoogle(
                                    token,
                                    j?.get("correo")?.asString ?: "",
                                    j?.get("nombre")?.asString ?: ""
                                )
                                alNecesitarRegistro()
                            } else mensajeError = r.mensaje
                        }
                    }
                },
                onFailure = { mensajeError = it.message }
            )
            cargando = false
        }
    }

    fun olvidarGoogle() { pendienteGoogle = null }

    private val formatoCorreo = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")

    fun iniciarSesion(correo: String, clave: String) {
        limpiar()
        errorCorreo = when {
            correo.isBlank() -> "Ingresa tu correo"
            !formatoCorreo.matches(correo.trim()) -> "Formato de correo no válido"
            else -> null
        }
        errorClave = if (clave.isBlank()) "Ingresa tu contraseña" else null
        if (errorCorreo != null || errorClave != null) return
        viewModelScope.launch {
            cargando = true
            when (val r = repo.login(correo, clave)) {
                is Resultado.Ok -> {
                    repo.refrescarTodo()
                    usuario = r.dato
                }
                is Resultado.Error -> mensajeError = r.mensaje
            }
            cargando = false
        }
    }

    fun registrar(
        ruc: String, razonSocial: String, contacto: String, telefono: String,
        correo: String, clave: String, confirmacion: String, consentimiento: Boolean, aceptaOfertas: Boolean
    ) {
        limpiar()
        val rucLimpio = ruc.filter { it.isDigit() }
        val tel = telefono.filter { it.isDigit() }
        val google = pendienteGoogle
        val e = ErroresRegistro(
            ruc = if (!Regex("^(10|15|17|20)\\d{9}$").matches(rucLimpio)) "El RUC tiene 11 dígitos y empieza en 10, 15, 17 o 20" else null,
            razonSocial = if (razonSocial.isBlank()) "Escribe la razón social" else null,
            contacto = if (contacto.isBlank()) "Escribe tu nombre" else null,
            telefono = if (!Regex("^9\\d{8}$").matches(tel)) "Celular de 9 dígitos que empiece en 9" else null,
            correo = if (google == null && !formatoCorreo.matches(correo.trim())) "Correo no válido" else null,
            clave = when {
                google != null -> null      // con Google no hace falta contraseña
                clave.length < 8 -> "Mínimo 8 caracteres"
                clave != confirmacion -> "Las contraseñas no coinciden"
                else -> null
            },
            consentimiento = if (!consentimiento) "Debes aceptar el tratamiento de tus datos (Ley 29733)" else null
        )
        erroresRegistro = e
        if (e.hayErrores) return
        viewModelScope.launch {
            cargando = true
            val datos = RegistroRequest(
                rucLimpio, razonSocial.trim(), contacto.trim(), tel,
                google?.correo ?: correo.trim().lowercase(), if (google != null) "" else clave, true, aceptaOfertas, google?.idToken
            )
            when (val r = repo.registrar(datos)) {
                is Resultado.Ok -> {
                    val (u, vinculado) = r.dato
                    bienvenida = if (vinculado) "Tu cuenta quedó vinculada a ${u.empresa}, que ya era cliente de CRM Andino."
                    else "¡Bienvenido! Tu empresa quedó registrada."
                    repo.refrescarTodo()
                    pendienteGoogle = null
                    usuario = u
                }
                is Resultado.Error -> mensajeError = if (r.sinConexion) "Necesitas conexión a internet para registrarte." else r.mensaje
            }
            cargando = false
        }
    }

    fun guardarServidor(url: String) {
        if (url.isBlank()) return
        repo.servidor = url
        servidor = repo.servidor
    }

    fun restablecerServidor() = guardarServidor(SesionLocal.URL_POR_DEFECTO)

    fun cerrarSesion() {
        repo.cerrarSesion()
        usuario = null
        bienvenida = null
    }

    fun descartarBienvenida() { bienvenida = null }

    fun limpiar() {
        mensajeError = null
        errorCorreo = null
        errorClave = null
        erroresRegistro = ErroresRegistro()
    }

    fun usuarioActual(): UsuarioPortal? = usuario
}
