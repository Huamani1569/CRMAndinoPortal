# CRM Andino Perú · App Portal del Cliente (Proyecto Final)

App Android (Kotlin + Jetpack Compose + Material 3 con estilo *Liquid Glass*) para los **clientes** de CRM Andino Perú.
Desarrollo de Aplicaciones Móviles · Universidad Continental · Semanas 12–14.

**Integrantes:** Jean Piero Huamani Rodriguez · Anghelina Porras Torres

## Funciones
| Semana | Requisito | Pantalla |
|---|---|---|
| 12 | RF-P01/P02 Registro con RUC y consentimiento (Ley 29733); si el RUC ya es cliente, la cuenta se vincula | Crear cuenta |
| 12 | RF-P03/P04 Pedir cotización con el catálogo y seguir su estado (Recibida → En preparación → Cotizada → Cerrada) | Cotizaciones → Pedir |
| 12 | RF-P05 Aceptar o rechazar la cotización recibida (con motivo); se avisa al vendedor | Detalle de cotización |
| 13 | RF-P06/P07 Reportar un problema con **foto** (cámara o galería) | Servicio → Reportar |
| 13 | RF-P08/P09 Seguimiento del ticket, confirmar la solución o reabrir | Detalle del ticket |
| 13 | RF-P12 Calificar la atención (1–5 ★, una sola vez) | Detalle del ticket |
| 13 | RF-P10/P11 Ofertas de campañas ("Me interesa") y preferencia de recibir ofertas | Ofertas · Perfil |
| 12–14 | Notificaciones del sistema (cotización recibida, ticket resuelto, oferta) | Campana 🔔 |

## Arquitectura
- **MVVM**: `ui/screens` → `viewmodel` → `data/repository` → Room / Retrofit.
- **Sin conexión**: lo que el cliente hace se guarda primero en la cola `operaciones_pendientes` (Room) y se envía con
  `X-Operacion-UUID`; WorkManager la reenvía al volver la red y el servidor nunca la duplica.
- **Caché** (`cache_json`): catálogo, cotizaciones, tickets y ofertas se ven sin internet.
- **Sesión segura**: token JWT en EncryptedSharedPreferences; la contraseña nunca se guarda.

## Ejecutar
1. Encender la API (`CRMAndinoAPI`, `npm start`, puerto 3000).
2. Abrir este proyecto en Android Studio y ejecutar en el emulador (la app usa `http://10.0.2.2:3000/`).
3. Usuario de prueba: `rosa@ferreteriaeltambo.pe` / `cliente123` (Ferretería El Tambo, cliente preferente).
