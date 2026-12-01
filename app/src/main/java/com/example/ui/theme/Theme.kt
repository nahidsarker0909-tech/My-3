package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = SoftTealContainer,
    onPrimaryContainer = OnSoftTeal,
    secondary = BrassGold,
    onSecondary = Color.White,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = OnSoftGold,
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = SoftCoralContainer,
    onTertiaryContainer = OnSoftCoral,
    background = WarmIvoryBg,
    onBackground = InkSlate,
    surface = WarmCardSurface,
    onSurface = InkSlate,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = OutlineWarm,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = Color(0xFF003542),
    primaryContainer = Color(0xFF0A3A47),
    onPrimaryContainer = Color(0xFFBDEAF5),
    secondary = DarkGoldSecondary,
    onSecondary = Color(0xFF3E2800),
    secondaryContainer = Color(0xFF563A00),
    onSecondaryContainer = Color(0xFFFFE08D),
    tertiary = DarkCoralTertiary,
    onTertiary = Color(0xFF4A1800),
    tertiaryContainer = Color(0xFF6B2606),
    onTertiaryContainer = Color(0xFFFFDBC9),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = Color(0xFF354A54),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NahidArBariTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
