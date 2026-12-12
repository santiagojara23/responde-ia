# Responde IA (app para papá)

App de Android que responde los mensajes de WhatsApp con ChatGPT.

## Cómo funciona
No toca WhatsApp por dentro. Lee la notificación del mensaje, le pide la respuesta a ChatGPT
y la manda con el botón **Responder** de la notificación, igual que un reloj inteligente.

- **Modo sugerencia** (viene así por defecto): aparece una notificación con la respuesta y los botones **Enviar** / **Descartar**.
- **Modo automático**: responde solo, unos segundos después.

## Instalar
1. Descargar el APK desde el teléfono: https://github.com/santiagojara23/responde-ia/releases/latest/download/RespondeIA.apk
2. En el teléfono, permitir "Instalar apps desconocidas" y abrir el APK.
3. En la app: botón 1 → activar **Responde IA**.
4. Pegar una clave de OpenAI (https://platform.openai.com/api-keys). La suscripción ChatGPT Plus **no** sirve; la API se paga aparte y cuesta centavos al mes.
5. Tocar **Probar ChatGPT**, luego encender y **Guardar**.

## Limitaciones
- Solo funciona en Android.
- Si papá abre el chat antes de responder, la notificación desaparece y ya no se puede enviar desde ahí.
- Si el teléfono cierra la app para ahorrar batería, conviene quitarle la optimización de batería.
