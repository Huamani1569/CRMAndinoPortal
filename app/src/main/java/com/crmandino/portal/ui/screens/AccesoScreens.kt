package com.crmandino.portal.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crmandino.portal.ui.components.AppLogo
import com.crmandino.portal.ui.components.BarraVidrio
import com.crmandino.portal.ui.components.BotonCapsula
import com.crmandino.portal.ui.components.BotonCapsulaSecundario
import com.crmandino.portal.ui.components.CampoVidrio
import com.crmandino.portal.ui.components.Capsula
import com.crmandino.portal.ui.components.FondoAndino
import com.crmandino.portal.ui.components.MensajeVidrio
import com.crmandino.portal.ui.components.TarjetaVidrio
import com.crmandino.portal.ui.theme.AzulAndino
import com.crmandino.portal.ui.theme.TextoSecundario
import com.crmandino.portal.ui.theme.TurquesaLago
import com.crmandino.portal.viewmodel.AuthViewModel

// Ingreso al Portal del Cliente (POST /api/auth/login con app = PORTAL).
@Composable
fun LoginScreen(vm: AuthViewModel, onRegistrarse: () -> Unit) {
    val contexto = LocalContext.current
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var verClave by remember { mutableStateOf(false) }
    var verServidor by rememberSaveable { mutableStateOf(false) }
    var servidor by rememberSaveable { mutableStateOf(vm.servidor) }

    FondoAndino {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(36.dp))
            AppLogo(size = 92.dp)
            Spacer(Modifier.height(14.dp))
            Text("CRM Andino Perú", style = MaterialTheme.typography.headlineLarge, color = AzulAndino)
            Text("Portal del Cliente", style = MaterialTheme.typography.titleMedium, color = TurquesaLago)
            Text(
                "Pide cotizaciones, sigue tus pedidos y reporta problemas desde tu celular.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 22.dp)
            )

            TarjetaVidrio(relleno = 20.dp) {
                Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                CampoVidrio(
                    correo, { correo = it; vm.limpiar() }, "Correo electrónico",
                    error = vm.errorCorreo, icono = Icons.Filled.Email, habilitado = !vm.cargando,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                )
                Spacer(Modifier.height(8.dp))
                CampoVidrio(
                    clave, { clave = it; vm.limpiar() }, "Contraseña",
                    error = vm.errorClave, icono = Icons.Filled.Lock, habilitado = !vm.cargando,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    transformacion = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                    finalIcono = {
                        IconButton(onClick = { verClave = !verClave }) {
                            Icon(if (verClave) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Mostrar u ocultar contraseña")
                        }
                    }
                )
                vm.mensajeError?.let {
                    Spacer(Modifier.height(8.dp))
                    MensajeVidrio(it, esError = true)
                }
                Spacer(Modifier.height(16.dp))
                BotonCapsula(
                    "Ingresar", { vm.iniciarSesion(correo, clave) },
                    Modifier.fillMaxWidth(), icono = Icons.AutoMirrored.Filled.Login, cargando = vm.cargando
                )
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f), color = TextoSecundario.copy(alpha = 0.3f))
                    Text("  o  ", color = TextoSecundario, style = MaterialTheme.typography.labelMedium)
                    HorizontalDivider(Modifier.weight(1f), color = TextoSecundario.copy(alpha = 0.3f))
                }
                // Inicio de sesión con una API EXTERNA: Google Identity (Credential Manager)
                BotonCapsulaSecundario(
                    "Continuar con Google", { vm.conGoogle(contexto, onRegistrarse) }, Modifier.fillMaxWidth(),
                    icono = Icons.Filled.AccountCircle, color = AzulAndino, habilitado = !vm.cargando
                )
                Spacer(Modifier.height(10.dp))
                BotonCapsulaSecundario(
                    "Crear cuenta de empresa", { vm.olvidarGoogle(); onRegistrarse() }, Modifier.fillMaxWidth(),
                    icono = Icons.Filled.PersonAdd, color = TurquesaLago
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.clickable { verServidor = !verServidor }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Dns, contentDescription = null, tint = TextoSecundario)
                Text("  Servidor: ${vm.servidor}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
            }
            if (verServidor) {
                TarjetaVidrio {
                    CampoVidrio(
                        servidor, { servidor = it }, "URL de la API",
                        ayuda = "Render: https://crm-andino-api.onrender.com/ · Laptop (emulador): http://10.0.2.2:3000/",
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { vm.restablecerServidor(); servidor = vm.servidor }) { Text("Por defecto") }
                        TextButton(onClick = { vm.guardarServidor(servidor); servidor = vm.servidor; verServidor = false }) {
                            Text("Guardar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// Registro de la empresa con RUC y consentimiento (RF-P01). Si el RUC ya es cliente, la cuenta se vincula (RF-P02).
@Composable
fun RegistroScreen(vm: AuthViewModel, onAtras: () -> Unit) {
    val google = vm.pendienteGoogle
    var ruc by rememberSaveable { mutableStateOf("") }
    var razon by rememberSaveable { mutableStateOf("") }
    var contacto by rememberSaveable { mutableStateOf(google?.nombre ?: "") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var consentimiento by rememberSaveable { mutableStateOf(false) }
    var ofertas by rememberSaveable { mutableStateOf(true) }
    val e = vm.erroresRegistro

    FondoAndino {
        Column(Modifier.fillMaxSize().imePadding()) {
            BarraVidrio("Crear cuenta", "Registra a tu empresa con su RUC", onAtras = { vm.olvidarGoogle(); onAtras() })
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaVidrio {
                    Text("Tu empresa", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    CampoVidrio(ruc, { ruc = it.filter { c -> c.isDigit() }.take(11) }, "RUC (11 dígitos)", error = e.ruc,
                        icono = Icons.Filled.Badge, teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Spacer(Modifier.height(8.dp))
                    CampoVidrio(razon, { razon = it }, "Razón social", error = e.razonSocial, icono = Icons.Filled.Business)
                }
                TarjetaVidrio {
                    Text("Tus datos de contacto", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    CampoVidrio(contacto, { contacto = it }, "Nombre y apellido", error = e.contacto, icono = Icons.Filled.Person)
                    Spacer(Modifier.height(8.dp))
                    CampoVidrio(telefono, { telefono = it.filter { c -> c.isDigit() }.take(9) }, "Celular", error = e.telefono,
                        icono = Icons.Filled.PhoneAndroid, teclado = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    Spacer(Modifier.height(8.dp))
                    if (google != null) {
                        // Con Google: el correo ya está verificado y no hace falta contraseña
                        Capsula("Cuenta de Google: ${google.correo}", TurquesaLago, icono = Icons.Filled.AccountCircle)
                    } else {
                        CampoVidrio(correo, { correo = it }, "Correo", error = e.correo, icono = Icons.Filled.Email,
                            teclado = KeyboardOptions(keyboardType = KeyboardType.Email))
                        Spacer(Modifier.height(8.dp))
                        CampoVidrio(clave, { clave = it }, "Contraseña (mín. 8)", error = e.clave, icono = Icons.Filled.Lock,
                            transformacion = PasswordVisualTransformation(), teclado = KeyboardOptions(keyboardType = KeyboardType.Password))
                        Spacer(Modifier.height(8.dp))
                        CampoVidrio(confirmacion, { confirmacion = it }, "Repite la contraseña", icono = Icons.Filled.Lock,
                            transformacion = PasswordVisualTransformation(), teclado = KeyboardOptions(keyboardType = KeyboardType.Password))
                    }
                }
                TarjetaVidrio {
                    FilaCheck(
                        consentimiento, { consentimiento = it },
                        "Acepto que CRM Andino use mis datos para atender mis pedidos y solicitudes (Ley 29733 de Protección de Datos Personales). Obligatorio."
                    )
                    e.consentimiento?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                    FilaCheck(ofertas, { ofertas = it }, "Quiero recibir ofertas y promociones (puedo desactivarlo en mi perfil).")
                }
                vm.mensajeError?.let { MensajeVidrio(it, esError = true) }
                BotonCapsula(
                    "Crear mi cuenta",
                    { vm.registrar(ruc, razon, contacto, telefono, correo, clave, confirmacion, consentimiento, ofertas) },
                    Modifier.fillMaxWidth(), icono = Icons.Filled.PersonAdd, cargando = vm.cargando, color = TurquesaLago
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FilaCheck(marcado: Boolean, onCambio: (Boolean) -> Unit, texto: String) {
    Row(Modifier.fillMaxWidth().clickable { onCambio(!marcado) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = marcado, onCheckedChange = onCambio, colors = CheckboxDefaults.colors(checkedColor = TurquesaLago))
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
