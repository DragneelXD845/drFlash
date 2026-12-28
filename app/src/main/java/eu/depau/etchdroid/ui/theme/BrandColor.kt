package eu.depau.etchdroid.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

// Tema Terminal (tambahan fork)

private val Background = Color(0xFF0A0D0B)
private val Foreground = Color(0xFFE6EDE8)
private val Muted = Color(0xFF8A9A8F)
private val Green = Color(0xFF5CFF8F)
private val Amber = Color(0xFFFFC857)
private val Red = Color(0xFFFF7A70)
private val Ink = Color(0xFF07100A)
private val Panel = Color(0xFF0F1411)
private val PanelHigh = Color(0xFF151C18)
private val GreenDim = Color(0xFF17301F)
private val Line = Color(0xFF2F4036)

val TerminalColorScheme = darkColorScheme(
    primary = Green,
    onPrimary = Ink,
    primaryContainer = GreenDim,
    onPrimaryContainer = Green,
    inversePrimary = GreenDim,
    secondary = Muted,
    onSecondary = Ink,
    secondaryContainer = GreenDim,
    onSecondaryContainer = Foreground,
    tertiary = Amber,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF33290F),
    onTertiaryContainer = Amber,
    error = Red,
    onError = Ink,
    errorContainer = Color(0xFF2A1210),
    onErrorContainer = Red,
    background = Background,
    onBackground = Foreground,
    surface = Background,
    onSurface = Foreground,
    surfaceVariant = PanelHigh,
    onSurfaceVariant = Muted,
    surfaceTint = Green,
    inverseSurface = Foreground,
    inverseOnSurface = Background,
    outline = Line,
    outlineVariant = Line,
    surfaceDim = Background,
    surfaceBright = PanelHigh,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Panel,
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelHigh,
    surfaceContainerHighest = PanelHigh,
)

private val Mono = FontFamily.Monospace

val TerminalTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Mono),
        displayMedium = displayMedium.copy(fontFamily = Mono),
        displaySmall = displaySmall.copy(fontFamily = Mono),
        headlineLarge = headlineLarge.copy(fontFamily = Mono),
        headlineMedium = headlineMedium.copy(fontFamily = Mono),
        headlineSmall = headlineSmall.copy(fontFamily = Mono),
        titleLarge = titleLarge.copy(fontFamily = Mono),
        titleMedium = titleMedium.copy(fontFamily = Mono),
        titleSmall = titleSmall.copy(fontFamily = Mono),
        bodyLarge = bodyLarge.copy(fontFamily = Mono),
        bodyMedium = bodyMedium.copy(fontFamily = Mono),
        bodySmall = bodySmall.copy(fontFamily = Mono),
        labelLarge = labelLarge.copy(fontFamily = Mono),
        labelMedium = labelMedium.copy(fontFamily = Mono),
        labelSmall = labelSmall.copy(fontFamily = Mono),
    )
}

private val Corner = RoundedCornerShape(4.dp)

val TerminalShapes = Shapes(
    extraSmall = Corner,
    small = Corner,
    medium = Corner,
    large = Corner,
    extraLarge = Corner,
)
