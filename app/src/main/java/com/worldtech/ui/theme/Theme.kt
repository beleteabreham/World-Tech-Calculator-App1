package com.worldtech.ui.theme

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

data class WorldtechExtendedColors(
    val panelInner: Color,
    val sidebarSurface: Color,
    val mutedText: Color,
    val operatorBg: Color,
    val mintAccent: Color,
    val mintTintBg: Color,
    val accentTintBg: Color
)

val LocalWorldtechColors = staticCompositionLocalOf {
    WorldtechExtendedColors(
        panelInner = WorldtechDarkPanelInner,
        sidebarSurface = WorldtechDarkSurfaceLow,
        mutedText = WorldtechDarkMuted,
        operatorBg = Color(0x22F3C64F),
        mintAccent = WorldtechDarkSecondary,
        mintTintBg = Color(0x1EE8A435),
        accentTintBg = Color(0x1FF3C64F)
    )
}

private val WorldtechDarkColorScheme = darkColorScheme(
    primary = WorldtechDarkPrimary,
    onPrimary = WorldtechDarkOnPrimary,
    primaryContainer = WorldtechDarkSurfaceHigh,
    onPrimaryContainer = WorldtechDarkText,
    secondary = WorldtechDarkSecondary,
    onSecondary = WorldtechDarkOnSecondary,
    secondaryContainer = WorldtechDarkSurfaceHigh,
    onSecondaryContainer = WorldtechDarkSecondary,
    tertiary = WorldtechDarkTertiary,
    onTertiary = WorldtechDarkOnPrimary,
    background = WorldtechDarkBackground,
    onBackground = WorldtechDarkText,
    surface = WorldtechDarkSurface,
    onSurface = WorldtechDarkText,
    surfaceVariant = WorldtechDarkSurfaceHigh,
    onSurfaceVariant = WorldtechDarkMuted,
    surfaceContainerLowest = WorldtechDarkBackground,
    surfaceContainerLow = WorldtechDarkSurfaceLow,
    surfaceContainer = WorldtechDarkSurface,
    surfaceContainerHigh = WorldtechDarkSurfaceHigh,
    surfaceContainerHighest = WorldtechDarkSurfaceHighest,
    outline = WorldtechDarkOutline,
    outlineVariant = WorldtechDarkOutline,
    error = WorldtechDarkError,
    onError = Color(0xFF330606)
)

private val WorldtechLightColorScheme = lightColorScheme(
    primary = WorldtechLightPrimary,
    onPrimary = WorldtechLightOnPrimary,
    primaryContainer = WorldtechLightSurfaceHigh,
    onPrimaryContainer = WorldtechLightPrimary,
    secondary = WorldtechLightSecondary,
    onSecondary = WorldtechLightOnSecondary,
    secondaryContainer = WorldtechLightSurfaceHigh,
    onSecondaryContainer = WorldtechLightSecondary,
    tertiary = WorldtechLightTertiary,
    onTertiary = WorldtechLightOnPrimary,
    background = WorldtechLightBackground,
    onBackground = WorldtechLightText,
    surface = WorldtechLightSurface,
    onSurface = WorldtechLightText,
    surfaceVariant = WorldtechLightSurfaceHigh,
    onSurfaceVariant = WorldtechLightMuted,
    surfaceContainerLowest = WorldtechLightSurface,
    surfaceContainerLow = WorldtechLightSurfaceLow,
    surfaceContainer = WorldtechLightSurface,
    surfaceContainerHigh = WorldtechLightSurfaceHigh,
    surfaceContainerHighest = WorldtechLightSurfaceHighest,
    outline = WorldtechLightOutline,
    outlineVariant = WorldtechLightOutline,
    error = WorldtechLightError,
    onError = Color.White
)

private val WorldtechShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WorldtechCalcTheme(
    appearanceMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val isDark = when (appearanceMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }

    val colorScheme = if (isDark) WorldtechDarkColorScheme else WorldtechLightColorScheme
    val extendedColors = if (isDark) {
        WorldtechExtendedColors(
            panelInner = WorldtechDarkPanelInner,
            sidebarSurface = WorldtechDarkSurfaceLow,
            mutedText = WorldtechDarkMuted,
            operatorBg = Color(0x24F3C64F),
            mintAccent = WorldtechDarkSecondary,
            mintTintBg = Color(0x1EE8A435),
            accentTintBg = Color(0x1FF3C64F)
        )
    } else {
        WorldtechExtendedColors(
            panelInner = WorldtechLightPanelInner,
            sidebarSurface = WorldtechLightSurfaceLow,
            mutedText = WorldtechLightMuted,
            operatorBg = Color(0x1CB37A00),
            mintAccent = WorldtechLightSecondary,
            mintTintBg = Color(0x188C5D00),
            accentTintBg = Color(0x18B37A00)
        )
    }

    CompositionLocalProvider(LocalWorldtechColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = WorldtechShapes,
            content = content
        )
    }
}
