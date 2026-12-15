package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LuminaDarkColorScheme =
  darkColorScheme(
    primary = CyanAurora,
    onPrimary = MidnightVoid,
    primaryContainer = MidnightCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = AmberHorizon,
    onSecondary = MidnightVoid,
    secondaryContainer = MidnightCard,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldGlow,
    onTertiary = MidnightVoid,
    error = RoseAlert,
    onError = TextPrimary,
    background = MidnightVoid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = TextSecondary,
    outline = MidnightOutline,
  )

@Composable
fun LuminaDiaTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LuminaDarkColorScheme,
    typography = LuminaTypography,
    content = content,
  )
}
