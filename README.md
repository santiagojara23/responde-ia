# Responde IA

App de Android que responde automáticamente los mensajes de chat con inteligencia artificial,
con el estilo y las reglas que elija el usuario.

## Funciones
- **Motor de IA a elección**
  - **IA integrada**: modelo abierto que corre dentro del teléfono, gratis y sin internet.
  - **Nube con clave propia**: ChatGPT (OpenAI), Claude (Anthropic), Gemini (Google), Grok (xAI), DeepSeek
    o cualquier servicio compatible con la API de OpenAI (OpenRouter, Mistral, Groq, Ollama…).
- **Estilos personalizables**: tono, largo, emojis, idioma, firma e instrucciones propias.
- **Reglas por contacto**: un estilo por persona o grupo, o no responder nunca.
- **Dos modos**: sugerir (enviar / editar / descartar desde la notificación) o automático con demora.
- **Horario**, respuestas en grupos opcionales, historial de actividad y simulador para probar.

## Cómo funciona
Usa el acceso a notificaciones de Android: lee el mensaje entrante y responde con la acción
"Responder" de la propia notificación (la misma que usan los relojes inteligentes).
No modifica ni accede por dentro a la app de mensajería.

## Compilar
GitHub Actions compila en cada cambio a `main` y publica el APK en **Releases**.
Localmente: `gradle assembleRelease` (requiere Android SDK y JDK 17).

## Estructura
- `data/` modelos y almacenamiento local
- `ia/` motores de IA (nube e integrada) y armado de instrucciones
- `servicio/` lectura de notificaciones y acciones de respuesta
- `ui/` interfaz en Jetpack Compose (Material 3)

Responde IA es una app independiente, sin afiliación con WhatsApp, Meta, OpenAI, Anthropic, Google, xAI ni DeepSeek.
