package com.respondeia.app.ia

/** Motores de IA disponibles. Los modelos sugeridos se pueden cambiar a mano en la app. */
enum class Proveedor(
    val nombre: String,
    val empresa: String,
    val descripcion: String,
    val urlBase: String,
    val modeloDefecto: String,
    val modelosSugeridos: List<String>,
    val urlClave: String,
    val necesitaClave: Boolean = true,
) {
    INTEGRADA(
        "IA integrada", "En tu teléfono",
        "Funciona sin internet y gratis. Más simple que las IA en la nube.",
        "", "", emptyList(), "", necesitaClave = false,
    ),
    OPENAI(
        "ChatGPT", "OpenAI", "Respuestas muy naturales. Requiere clave de API de OpenAI.",
        "https://api.openai.com/v1", "gpt-4o-mini",
        listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini"),
        "https://platform.openai.com/api-keys",
    ),
    CLAUDE(
        "Claude", "Anthropic", "Excelente redacción y tono. Requiere clave de API de Anthropic.",
        "https://api.anthropic.com/v1", "claude-opus-5-5",
        listOf("claude-opus-5-5", "claude-sonnet-5-5", "claude-haiku-5-5"),
        "https://console.anthropic.com/settings/keys",
    ),
    GEMINI(
        "Gemini", "Google", "Rápido y con plan gratuito. Requiere clave de Google AI Studio.",
        "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash",
        listOf("gemini-2.5-flash", "gemini-2.5-pro"),
        "https://aistudio.google.com/apikey",
    ),
    GROK(
        "Grok", "xAI", "Directo y con personalidad. Requiere clave de API de xAI.",
        "https://api.x.ai/v1", "grok-3-mini",
        listOf("grok-3-mini", "grok-3"),
        "https://console.x.ai",
    ),
    DEEPSEEK(
        "DeepSeek", "DeepSeek", "Muy económico. Requiere clave de API de DeepSeek.",
        "https://api.deepseek.com", "deepseek-chat",
        listOf("deepseek-chat"),
        "https://platform.deepseek.com/api_keys",
    ),
    PERSONALIZADO(
        "Otra IA", "Compatible con OpenAI",
        "Cualquier servicio compatible: OpenRouter, Mistral, Groq, Ollama, etc.",
        "", "", emptyList(), "",
    ),
}
