package com.crmandino.portal.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.util.UUID

// Usuario del Portal que tiene la sesión abierta.
data class UsuarioPortal(val id: Int, val nombre: String, val correo: String, val clienteId: Int, val empresa: String)

/**
 * Sesión guardada de forma SEGURA (EncryptedSharedPreferences, cifrada con el Android Keystore):
 * token JWT, datos del usuario y de su empresa, dirección del servidor y un HASH de la clave
 * (permite volver a entrar sin conexión). La contraseña original nunca se guarda.
 */
class SesionLocal(context: Context) {

    private val prefs: SharedPreferences = try {
        val llave = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context, "sesion_portal", llave,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences("sesion_portal_respaldo", Context.MODE_PRIVATE)
    }

    var baseUrl: String
        get() = prefs.getString(K_URL, null) ?: URL_POR_DEFECTO
        set(valor) = prefs.edit { putString(K_URL, normalizarUrl(valor)) }

    val token: String? get() = prefs.getString(K_TOKEN, null)

    val sesionActiva: Boolean get() = prefs.getBoolean(K_ACTIVA, false) && usuario() != null

    val ultimoUsuarioId: Int get() = prefs.getInt(K_ID, -1)

    // Última notificación del servidor que ya se mostró en el celular
    var ultimaNotificacion: Long
        get() = prefs.getLong(K_NOTIF, -1L)
        set(valor) = prefs.edit { putLong(K_NOTIF, valor) }

    fun usuario(): UsuarioPortal? {
        val id = prefs.getInt(K_ID, -1)
        val nombre = prefs.getString(K_NOMBRE, null) ?: return null
        if (id < 0) return null
        return UsuarioPortal(
            id, nombre, prefs.getString(K_CORREO, "") ?: "",
            prefs.getInt(K_CLIENTE, -1), prefs.getString(K_EMPRESA, "") ?: ""
        )
    }

    fun guardarSesion(token: String, u: UsuarioPortal, clave: String) {
        val sal = UUID.randomUUID().toString()
        val cambioDeUsuario = u.id != ultimoUsuarioId
        prefs.edit {
            putString(K_TOKEN, token)
            putInt(K_ID, u.id)
            putString(K_NOMBRE, u.nombre)
            putString(K_CORREO, u.correo.lowercase())
            putInt(K_CLIENTE, u.clienteId)
            putString(K_EMPRESA, u.empresa)
            putString(K_SAL, sal)
            putString(K_HASH, hash(sal, u.correo.lowercase(), clave))
            putBoolean(K_ACTIVA, true)
            if (cambioDeUsuario) putLong(K_NOTIF, -1L)
        }
    }

    fun validarIngresoOffline(correo: String, clave: String): UsuarioPortal? {
        val u = usuario() ?: return null
        val sal = prefs.getString(K_SAL, null) ?: return null
        val guardado = prefs.getString(K_HASH, null) ?: return null
        val limpio = correo.trim().lowercase()
        if (limpio != u.correo || hash(sal, limpio, clave) != guardado) return null
        prefs.edit { putBoolean(K_ACTIVA, true) }
        return u
    }

    fun cerrarSesion() = prefs.edit { putBoolean(K_ACTIVA, false) }

    private fun hash(sal: String, correo: String, clave: String): String =
        MessageDigest.getInstance("SHA-256").digest("$sal|$correo|$clave".toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        // API publicada en Render (Semana 16). Para la laptop: http://10.0.2.2:3000/ (emulador)
        const val URL_POR_DEFECTO = "https://crm-andino-api.onrender.com/"
        private const val K_URL = "base_url"
        private const val K_TOKEN = "token"
        private const val K_ID = "usuario_id"
        private const val K_NOMBRE = "usuario_nombre"
        private const val K_CORREO = "usuario_correo"
        private const val K_CLIENTE = "cliente_id"
        private const val K_EMPRESA = "empresa"
        private const val K_SAL = "clave_sal"
        private const val K_HASH = "clave_hash"
        private const val K_ACTIVA = "sesion_activa"
        private const val K_NOTIF = "ultima_notificacion"

        fun normalizarUrl(url: String): String {
            var limpia = url.trim()
            if (!limpia.startsWith("http://") && !limpia.startsWith("https://")) limpia = "http://$limpia"
            if (!limpia.endsWith("/")) limpia = "$limpia/"
            return limpia
        }
    }
}
