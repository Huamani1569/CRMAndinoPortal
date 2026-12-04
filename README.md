 · **9.** Pago con QR · **10.** Pagado y seguimiento# CRM Andino Perú · App Portal del Cliente 🛒

App Android para los **clientes** de CRM Andino: registro, catálogo, pedido (cotización), **pago con QR** y seguimiento.

**Proyecto Final · Caso 07 "CRM Andino Perú"** — Desarrollo de Aplicaciones Móviles · Universidad Continental · 2026-II
**Integrantes:** Jean Piero Huamani Rodriguez · Anghelina Porras Torres  ·  **Docente:** Ing. Guillermo Eduardo Peña García

> CRM Andino Perú es una empresa de software que vende su CRM y módulos (facturación, inventario, planillas, chatbot, página web…) a bodegas, ferreterías y restaurantes, y les da soporte.

## Qué hace (rúbrica · App Cliente)
| Requisito | Dónde en la app | Código |
|---|---|---|
| **Registro** (RUC + consentimiento Ley 29733) y login con **Google** (API externa) | Crear cuenta · Continuar con Google | `ui/screens/AccesoScreens.kt`, `util/GoogleLogin.kt` |
| **Catálogo** de módulos y licencias | Cotizaciones → Pedir | `ui/screens/CotizacionScreens.kt` |
| **Carrito / pedido**: elige módulos y cantidades y envía la solicitud | Pedir cotización | `viewmodel/PortalViewModel.kt` → `solicitarCotizacion` |
| Recibe la cotización y la **acepta o rechaza** | Detalle de cotización | `CotizacionScreens.kt` |
| **Pago con QR** (Yape / Plin, simulado) | Detalle → *Pagar con QR* | `ui/screens/PagoQr.kt` (QR con ZXing) |
| **Seguimiento** del pedido (solicitud → cotización → aceptada → pagada → listo) | Detalle de cotización | `PagoQr.kt` → `SeguimientoPedido` |
| Servicio: reportar problema con **foto (cámara)**, calificar | Servicio | `ServicioScreens.kt`, `util/Fotos.kt` |
| **Acelerómetro**: agitar el celular para reportar un problema | Cualquier pantalla | `util/Agitar.kt` |
| Tema **claro / oscuro** (Material 3) | Perfil → Tema | `ui/theme/Theme.kt`, `Color.kt` |

## Arquitectura de la app (MVVM)
```
ui/screens (Compose)  →  viewmodel (StateFlow)  →  data/repository  →  Room (caché + cola offline) / Retrofit (API REST)
                                                                     ↑ worker/SyncWorker reenvía la cola al volver la red
```

## Arquitectura del sistema
```mermaid
flowchart LR
    subgraph Celular["📱 Apps Android (Kotlin · Compose · Material 3 · MVVM)"]
        P["Portal del Cliente"]
        V["App Vendedor<br/>(empleado)"]
        S["App Supervisor<br/>(administrador / agente)"]
    end
    subgraph Local["En cada app"]
        R[("Room / SQLite<br/>caché + cola offline")]
        W["WorkManager<br/>SyncWorker"]
    end
    API["🌐 API REST Node + Express<br/>JWT · roles · reglas de estado<br/>Render: crm-andino-api.onrender.com"]
    DB[("🐘 PostgreSQL en Neon")]
    ML["🤖 ML (JS): lead scoring, churn,<br/>valor RFM, Apriori · reentrena 1 vez al día"]
    G["Google Identity<br/>(login externo)"]
    P & V & S <--> R
    R <--> W
    W -- "HTTPS + JWT + X-Operacion-UUID" --> API
    P & V & S -- "HTTPS + JWT" --> API
    API <--> DB
    API --> ML --> DB
    P -. "ID token" .-> G -. "verificación" .-> API
```

**Flujo de un pedido (el que se muestra en la demo):**
1. **Portal (cliente)** → pide una cotización eligiendo módulos del catálogo (lead canal PORTAL).
2. **API** → crea el lead y lo asigna al vendedor de la cuenta o del territorio con menos carga.
3. **Vendedor** → sincroniza, contacta, registra la visita con GPS y envía la cotización (si el descuento > 10 % pasa por el supervisor).
4. **Supervisor** → aprueba el descuento; ve el embudo, los clientes en riesgo y el catálogo (CRUD de productos con foto).
5. **Portal** → el cliente acepta la cotización y **paga con QR** (Yape / Plin, simulado) → el lead queda **GANADO** y el pedido **listo**.
6. **Vendedor y supervisor** reciben la notificación "Pago recibido".

## Los 4 repositorios
| Repositorio | Contenido |
|---|---|
| [CRMAndinoPortal](https://github.com/Huamani1569/CRMAndinoPortal) | App del cliente |
| [CRMAndinoVendedorS8](https://github.com/Huamani1569/CRMAndinoVendedorS8) | App del vendedor (empleado) |
| [CRMAndinoSupervisorS8](https://github.com/Huamani1569/CRMAndinoSupervisorS8) | App del supervisor (administrador) y agente |
| [CRMAndinoAPI](https://github.com/Huamani1569/CRMAndinoAPI) | API REST Node + Neon, publicada en Render |

## Cuentas de prueba
| Rol | Correo | Clave | App |
|---|---|---|---|
| Cliente | rosa@ferreteriaeltambo.pe | cliente123 | Portal |
| Vendedor | carlos@crmandino.pe | vendedor123 | Vendedor |
| Supervisor (administrador) | supervisor@crmandino.pe | super123 | Supervisor |
| Agente de servicio | sofia@crmandino.pe | agente123 | Supervisor |

*Son cuentas de prueba de la base de demostración, no claves reales.*

## Seguridad
- Sin `.env` ni claves en el repositorio (`.gitignore`). La API lee `DATABASE_URL`, `JWT_SECRET` y `GOOGLE_CLIENT_IDS` de las variables de entorno de Render.
- La firma del APK (`keystore`) se guarda fuera del repositorio (`../_firma/keystore.properties`).
- Token JWT en `EncryptedSharedPreferences`; nunca se guarda la contraseña.

## Cómo ejecutarlo
1. Abrir la carpeta en **Android Studio** (JDK 17) y esperar el *Gradle Sync*.
2. Ejecutar en un celular Android 8+ o emulador. La app ya apunta a la API en Render: `https://crm-andino-api.onrender.com/`.
   *La primera petición puede tardar ~50 s: el plan gratis de Render "duerme" el servidor.*
3. Ingresar con `rosa@ferreteriaeltambo.pe` / `cliente123` o con una cuenta de Google.
4. APK firmado: `Build → Generate Signed App Bundle / APK` (o `gradlew assembleRelease`).

## Capturas
<p>
<img src="docs/capturas/p01_login.jpg" width="200" alt="Login" title="Login">
<img src="docs/capturas/p02_registro.jpg" width="200" alt="Registro" title="Registro">
<img src="docs/capturas/p09_pedir_cotizacion.jpg" width="200" alt="Catálogo / pedido" title="Catálogo / pedido">
<img src="docs/capturas/p05_cotizaciones.jpg" width="200" alt="Cotizaciones" title="Cotizaciones">
<img src="docs/capturas/p24_confirmar_aceptacion.jpg" width="200" alt="Aceptar cotización" title="Aceptar cotización">
<img src="docs/capturas/p13_reporte_con_foto.jpg" width="200" alt="Reporte con foto" title="Reporte con foto">
<img src="docs/capturas/p17_inicio_oscuro.jpg" width="200" alt="Modo oscuro" title="Modo oscuro">
<img src="docs/capturas/p03_google.jpg" width="200" alt="Login con Google" title="Login con Google">
<img src="docs/capturas/p32_pago_qr.jpg" width="200" alt="Pago con QR" title="Pago con QR">
<img src="docs/capturas/p33_pago_confirmado.jpg" width="200" alt="Pagado y seguimiento" title="Pagado y seguimiento">
</p>

**1.** Login · **2.** Registro · **3.** Catálogo / pedido · **4.** Cotizaciones · **5.** Aceptar cotización · **6.** Reporte con foto · **7.** Modo oscuro · **8.** Login con Google · **9.** Pago con QR · **10.** Pagado y seguimiento
