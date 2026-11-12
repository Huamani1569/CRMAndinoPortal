package com.crmandino.portal.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.crmandino.portal.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * "Continuar con Google" (API externa): Credential Manager muestra las cuentas de Google del celular
 * y entrega un ID TOKEN firmado por Google. La app lo envía a nuestra API, que lo valida con Google
 * (tokeninfo) antes de abrir la sesión. La app nunca ve la contraseña de Google.
 */
object GoogleLogin {

    suspend fun obtenerIdToken(context: Context): Result<String> = try {
        val opcion = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)   // muestra todas las cuentas del celular
            .setServerClientId(context.getString(R.string.google_web_client_id))
            .build()
        val pedido = GetCredentialRequest.Builder().addCredentialOption(opcion).build()
        val credencial = CredentialManager.create(context).getCredential(context, pedido).credential
        if (credencial is CustomCredential && credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            Result.success(GoogleIdTokenCredential.createFrom(credencial.data).idToken)
        } else {
            Result.failure(IllegalStateException("La credencial recibida no es de Google."))
        }
    } catch (e: GetCredentialCancellationException) {
        Result.failure(Exception("Cancelaste el inicio de sesión con Google."))
    } catch (e: NoCredentialException) {
        Result.failure(Exception("No hay una cuenta de Google en este celular. Agrégala en Ajustes → Cuentas."))
    } catch (e: GetCredentialException) {
        Result.failure(Exception("Google no respondió: ${e.message ?: e.type}"))
    }
}
