package com.arieldavid.gymapplication.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Paleta de la marca. El verde es el acento principal (antes "EstadoPagado")
// y el dorado se usa para destacar el plan Premium.
val VerdeMarca = Color(0xFF22C55E)
val DoradoPremium = Color(0xFFFFD700)

val DarkColors = darkColorScheme(
    primary = VerdeMarca,
    onPrimary = Color(0xFF05230F),
    primaryContainer = Color(0xFF10351E),
    onPrimaryContainer = Color(0xFF9CE8B5),
    secondary = Color(0xFF9E9E9E),
    onSecondary = Color(0xFF111111),
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFE6E6E6),
    background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB3B3B3),
    outline = Color(0xFF5C5C5C),
    error = Color(0xFFE5484D),
    onError = Color.White
)

val LightColors = lightColorScheme(
    primary = Color(0xFF16A34A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBEF0CF),
    onPrimaryContainer = Color(0xFF0A2E18),
    secondary = Color(0xFF5F5F5F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E8E8),
    onSecondaryContainer = Color(0xFF2E2E2E),
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF141414),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141414),
    surfaceVariant = Color(0xFFECECEC),
    onSurfaceVariant = Color(0xFF5F5F5F),
    outline = Color(0xFFBDBDBD),
    error = Color(0xFFC62828),
    onError = Color.White
)
