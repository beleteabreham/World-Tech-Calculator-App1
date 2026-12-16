package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class NovaExtendedColors(
    val panelInner: Color,
    val sidebarSurface: Color,
    val mutedText: Color,
    val operatorBg: Color,
    val mintAccent: Color,
    val mintTintBg: Color,
    val accentTintBg: Color
)

val LocalNovaColors = staticCompositionLocalOf {
    NovaExtendedColors(
        panelInner = NovaDarkPanelInner,
        sidebarSurface = NovaDarkSurfaceLow,
        mutedText = NovaDarkMuted,
        operatorBg = Color(0x168BA6FF),
        mintAccent = NovaDarkSecondary,
        mintTintBg = Color(0x147CE6C0),
        accentTintBg = Color(0x188BA6FF)
    )
}

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaDarkPrimary,
    onPrimary = NovaDarkOnPrimary,
    primaryContainer = NovaDarkSurfaceHigh,
    onPrimaryContainer = NovaDarkText,
    secondary = NovaDarkSecondary,
    onSecondary = NovaDarkOnSecondary,
    secondaryContainer = NovaDarkSurfaceHigh,
    onSecondaryContainer = NovaDarkSecondary,
    tertiary = NovaDarkTertiary,
    onTertiary = NovaDarkOnPrimary,
    background = NovaDarkBackground,
    onBackground = NovaDarkText,
    surface = NovaDarkSurface,
    onSurface = NovaDarkText,
    surfaceVariant = NovaDarkSurfaceHigh,
    onSurfaceVariant = NovaDarkMuted,
    surfaceContainerLowest = NovaDarkBackground,
    surfaceContainerLow = NovaDarkSurfaceLow,
    surfaceContainer = NovaDarkSurface,
    surfaceContainerHigh = NovaDarkSurfaceHigh,
    surfaceContainerHighest = NovaDarkSurfaceHighest,
    outline = NovaDarkOutline,
    outlineVariant = NovaDarkOutline,
    error = NovaDarkError,
    onError = Color(0xFF330606)
)

private val NovaLightColorScheme = lightColorScheme(
    primary = NovaLightPrimary,
    onPrimary = NovaLightOnPrimary,
    primaryContainer = NovaLightSurfaceHigh,
    onPrimaryContainer = NovaLightPrimary,
    secondary = NovaLightSecondary,
    onSecondary = NovaLightOnSecondary,
    secondaryContainer = NovaLightSurfaceHigh,
    onSecondaryContainer = NovaLightSecondary,
    tertiary = NovaLightTertiary,
    onTertiary = NovaLightOnPrimary,
    background = NovaLightBackground,
    onBackground = NovaLightText,
    surface = NovaLightSurface,
    onSurface = NovaLightText,
    surfaceVariant = NovaLightSurfaceHigh,
    onSurfaceVariant = NovaLightMuted,
    surfaceContainerLowest = NovaLightSurface,
    surfaceContainerLow = NovaLightSurfaceLow,
    surfaceContainer = NovaLightSurface,
    surfaceContainerHigh = NovaLightSurfaceHigh,
    surfaceContainerHighest = NovaLightSurfaceHighest,
    outline = NovaLightOutline,
    outlineVariant = NovaLightOutline,
    error = NovaLightError,
    onError = Color.White
)

private val NovaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NovaCalcTheme(
    appearanceMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val isDark = when (appearanceMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }

    val colorScheme = if (isDark) NovaDarkColorScheme else NovaLightColorScheme
    val extendedColors = if (isDark) {
        NovaExtendedColors(
            panelInner = NovaDarkPanelInner,
            sidebarSurface = NovaDarkSurfaceLow,
            mutedText = NovaDarkMuted,
            operatorBg = Color(0x1A8BA6FF),
            mintAccent = NovaDarkSecondary,
            mintTintBg = Color(0x147CE6C0),
            accentTintBg = Color(0x1A8BA6FF)
        )
    } else {
        NovaExtendedColors(
            panelInner = NovaLightPanelInner,
            sidebarSurface = NovaLightSurfaceLow,
            mutedText = NovaLightMuted,
            operatorBg = Color(0x144361EE),
            mintAccent = NovaLightSecondary,
            mintTintBg = Color(0x140F9D75),
            accentTintBg = Color(0x144361EE)
        )
    }

    CompositionLocalProvider(LocalNovaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = NovaShapes,
            content = content
        )
    }
}
