package com.respondeia.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Colores de marca
val Violeta = Color(0xFF5B4CF0)
val Turquesa = Color(0xFF16B9B3)
val DegradadoMarca = Brush.linearGradient(listOf(Color(0xFF6A5AF9), Color(0xFF8B5CF6), Color(0xFF22B8CF)))

private val Claro = lightColorScheme(
    primary = Violeta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E4FF),
    onPrimaryContainer = Color(0xFF1C1366),
    secondary = Turquesa,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F5F3),
    onSecondaryContainer = Color(0xFF003735),
    tertiary = Color(0xFFF59E0B),
    background = Color(0xFFF6F6FB),
    onBackground = Color(0xFF16161D),
    surface = Color(0xFFF6F6FB),
    onSurface = Color(0xFF16161D),
    surfaceVariant = Color(0xFFECEBF5),
    onSurfaceVariant = Color(0xFF5F5E6E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0EFF8),
    surfaceContainerHigh = Color(0xFFEAE9F4),
    outline = Color(0xFFC9C7D8),
    outlineVariant = Color(0xFFE3E2EE),
    error = Color(0xFFDC2626),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFA99FFF),
    onPrimary = Color(0xFF1C1366),
    primaryContainer = Color(0xFF3A2FB0),
    onPrimaryContainer = Color(0xFFE7E4FF),
    secondary = Color(0xFF5EDCD5),
    onSecondary = Color(0xFF003735),
    secondaryContainer = Color(0xFF0E4F4C),
    onSecondaryContainer = Color(0xFFD3F5F3),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF101017),
    onBackground = Color(0xFFE8E7F0),
    surface = Color(0xFF101017),
    onSurface = Color(0xFFE8E7F0),
    surfaceVariant = Color(0xFF26252F),
    onSurfaceVariant = Color(0xFFB4B2C4),
    // En oscuro las tarjetas van un poco más claras que el fondo para que se distingan
    surfaceContainerLowest = Color(0xFF1B1A24),
    surfaceContainerLow = Color(0xFF201F2A),
    surfaceContainer = Color(0xFF24232E),
    surfaceContainerHigh = Color(0xFF2B2A36),
    outline = Color(0xFF4A4858),
    outlineVariant = Color(0xFF33323E),
    error = Color(0xFFF87171),
)

private val base = Typography()
private val Tipografia = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp),
)

private val Formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun TemaApp(contenido: @Composable () -> Unit) {
    val esquema = if (isSystemInDarkTheme()) Oscuro else Claro
    MaterialTheme(colorScheme = esquema, typography = Tipografia, shapes = Formas) {
        // Sin esto, el texto que no está dentro de una superficie sale negro también en modo oscuro
        CompositionLocalProvider(LocalContentColor provides esquema.onBackground, content = contenido)
    }
}

/** true si la app se está mostrando con el tema oscuro. */
val esOscuro: Boolean @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

val TextStyle.suave: TextStyle @Composable get() = copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
