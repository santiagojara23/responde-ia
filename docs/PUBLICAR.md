# Guía para publicar y monetizar Responde IA

Esta guía tiene los pasos que hay que hacer **a mano** (cuentas, formularios y configuración en Google).
La parte técnica de la app ya está hecha.

## 0. Lo que ya está listo en la app

| Requisito | Estado |
|---|---|
| Apunta a Android 16 (API 36), lo que Google Play exige desde agosto de 2026 | ✅ |
| Librería de IA integrada compatible con páginas de memoria de 16 KB (MediaPipe 0.10.35) | ✅ |
| Paquete `.aab` para Play Store (se genera en cada versión, en Releases) | ✅ |
| Anuncios: banner de AdMob con **IDs de prueba** | ✅ (faltan tus IDs reales) |
| Consentimiento de privacidad para Europa/Reino Unido (UMP) | ✅ (falta crear el mensaje en AdMob) |
| Compra única "Quitar anuncios" (Google Play Billing 9.2.1) | ✅ (falta crear el producto en Play Console) |
| Botón para reportar respuestas de la IA (obligatorio para apps con IA generativa) | ✅ (falta poner un correo) |
| Aviso de privacidad dentro de la app y política de privacidad en `docs/privacidad.html` | ✅ (faltan tus datos) |

---

## 1. Cuenta de desarrollador de Google Play

1. Entra a https://play.google.com/console y crea la cuenta (pago **único de 25 USD**).
2. Elige **cuenta personal** (o de organización si tienes empresa con número D-U-N-S).
3. Completa la **verificación de identidad** (documento con foto; el nombre debe coincidir con el de la tarjeta).
4. **Importante para cuentas personales nuevas**: antes de publicar en producción, Google exige una
   **prueba cerrada con al menos 12 testers que estén inscritos 14 días seguidos**. Consigue 12 personas
   (amigos, familia) con cuenta de Google y Android. Si alguien se sale, el conteo se reinicia.
5. Para vender la compra "Quitar anuncios" necesitas un **perfil de pagos** (Play Console › Configuración › Perfil de pagos).

## 2. Clave de firma (una sola vez)

Play Store pide que la app esté firmada con tu propia **clave de subida**. Se crea una vez y **no se puede perder**:
guárdala en un lugar seguro (Google Drive, un pendrive) junto con su contraseña.

En una computadora con Java instalado:

```bash
keytool -genkeypair -v -keystore subida.jks -alias subida -keyalg RSA -keysize 2048 -validity 10000
```

Después, en GitHub › repositorio `responde-ia` › Settings › Secrets and variables › Actions › **New repository secret**, crea:

| Secreto | Valor |
|---|---|
| `FIRMA_KEYSTORE_B64` | el archivo convertido a texto: `base64 -w0 subida.jks` (en Mac: `base64 -i subida.jks`) |
| `FIRMA_CLAVE` | la contraseña que elegiste |
| `FIRMA_ALIAS` | `subida` |

Con eso, cada versión nueva en **Releases** trae un `RespondeIA.aab` firmado y listo para subir.
En Play Console activa **Firma de apps de Google Play** (viene activado por defecto).

## 3. AdMob (anuncios)

1. Crea la cuenta en https://admob.google.com con el mismo Google.
2. **Apps › Agregar app › Android**. Si todavía no está en Play, elige "No está publicada" (luego la vinculas).
3. Copia el **ID de la app** (`ca-app-pub-XXXX~YYYY`).
4. Crea una **unidad de anuncio de tipo Banner** y copia su ID (`ca-app-pub-XXXX/ZZZZ`).
5. En GitHub › Secrets, crea `ADMOB_APP_ID` y `ADMOB_BANNER_ID` con esos valores.
   Mientras no existan, la app usa los anuncios de prueba de Google (no pagan, pero no hay riesgo).
6. **Privacidad y mensajería › RGPD › Crear mensaje**: crea el mensaje de consentimiento para Europa
   y publícalo. Sin ese mensaje, AdMob limita los anuncios en esos países.
7. **app-ads.txt**: AdMob pide publicar un archivo `app-ads.txt` en el sitio web del desarrollador que pongas en Play.
   Puede ir en el mismo sitio de GitHub Pages del paso 6.

> ⚠️ Nunca toques tus propios anuncios reales ni pidas a otros que lo hagan: AdMob puede suspender la cuenta.
> Para probar, usa las versiones con anuncios de prueba.

## 4. Producto "Quitar anuncios"

En Play Console, después de subir la primera versión (aunque sea a prueba interna):

1. **Monetizar › Productos › Productos únicos › Crear producto**.
2. ID del producto: **`quitar_anuncios`** (exactamente así; la app lo busca con ese nombre).
3. Nombre: "Quitar anuncios". Descripción: "Pago único para usar Responde IA sin anuncios, para siempre".
4. Precio sugerido: entre 1,99 y 3,99 USD (Play convierte a cada moneda). **Actívalo**.
5. Para probar sin pagar: **Configuración › Pruebas de licencia**, agrega tu correo.

## 5. Datos que debes completar en la app

En `app/src/main/java/com/respondeia/app/Config.kt`:

- `URL_PRIVACIDAD`: la dirección de la política (paso 6).
- `EMAIL_SOPORTE`: un correo donde recibir los reportes de respuestas inapropiadas.

En `docs/privacidad.html`: reemplaza `[NOMBRE DEL DESARROLLADOR]` y `[CORREO DE CONTACTO]`.

## 6. Publicar la política de privacidad (gratis con GitHub Pages)

1. GitHub › `responde-ia` › Settings › Pages › Source: **Deploy from a branch**, rama `main`, carpeta `/docs`.
2. La política quedará en `https://<tu-usuario>.github.io/responde-ia/privacidad.html`.
   (GitHub Pages gratis requiere que el repositorio sea público.)

## 7. Ficha de la tienda

- **Nombre**: "Responde IA: respuestas automáticas". **No pongas "WhatsApp" en el nombre ni en el ícono**:
  Google lo rechaza por uso de marca. En la descripción sí puedes decir "compatible con WhatsApp" con el aviso de no afiliación.
- **Descripción breve** (80 caracteres): "Responde tus chats con IA: tu estilo, tus reglas, sin internet o con tu IA."
- **Descripción completa**: explica las funciones y termina con:
  "Responde IA es una app independiente, sin afiliación con WhatsApp, Meta, OpenAI, Anthropic, Google ni xAI."
- **Gráficos**: ícono 512×512, imagen destacada 1024×500 y al menos 2 capturas de teléfono (las del emulador sirven de base).
- **Categoría**: Comunicación o Productividad.

## 8. Formularios de "Contenido de la app" en Play Console

- **Política de privacidad**: la URL del paso 6.
- **Anuncios**: "Sí, mi app contiene anuncios".
- **Acceso a la app**: explica que funciona sin cuenta y que el revisor debe activar el acceso a notificaciones.
- **Clasificación de contenido**: completa el cuestionario (app de utilidad/comunicación con IA).
- **Público objetivo**: 18+ (evita requisitos extra de apps para menores).
- **Seguridad de los datos**, guía de respuestas (revísala antes de enviar):
  - *Mensajes › Otros mensajes en la app*: se recopilan y **se comparten** (con el servicio de IA en la nube que elige el usuario),
    para la funcionalidad de la app; procesamiento a pedido del usuario.
  - *Identificadores del dispositivo* (ID de publicidad): recopilados y compartidos por AdMob para publicidad.
  - *Actividad en la app / diagnóstico*: los que declare AdMob (consulta la guía de AdMob para el formulario de seguridad de datos).
  - Datos cifrados en tránsito: **sí**. El usuario puede borrar sus datos: **sí** (historial en la app, desinstalar).
- **Permisos**: la app usa acceso a notificaciones; explica en la ficha y en la revisión que es la función principal
  (leer el mensaje y responder con el botón "Responder" de la notificación) y que la app muestra un aviso antes de pedirlo.

## 9. Orden recomendado

1. Crear cuentas (Play Console, AdMob, perfil de pagos).
2. Crear la clave de firma y los secretos de GitHub.
3. Completar `Config.kt` y la política → se compila solo una versión nueva.
4. Subir el `.aab` a **Prueba interna**, crear el producto `quitar_anuncios`, probar la compra.
5. **Prueba cerrada** con 12 testers durante 14 días.
6. Solicitar acceso a **producción** y publicar.

## 10. Pendientes técnicos a futuro

- **IA integrada**: Google anunció que su librería actual (MediaPipe LLM Inference) deja de recibir versiones;
  conviene migrar a **LiteRT-LM** en una próxima versión. Los enlaces de descarga de los modelos deben probarse en un teléfono real.
- **Anuncios**: Google recomienda migrar al nuevo **GMA Next-Gen SDK**; la versión clásica (25.x) sigue funcionando.
- Probar en un teléfono real todo el flujo con WhatsApp (sugerencia, editar, envío automático).
