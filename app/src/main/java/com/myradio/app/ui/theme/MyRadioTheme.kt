package com.myradio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBackground = Color(0xFF0D0F12)
val ObsidianSurface = Color(0xFF161A20)
val ObsidianSurfaceVariant = Color(0xFF212731)
val AmberDialGlow = Color(0xFFFFB300)
val AmberSoft = Color(0xFFFFD54F)
val EmeraldSignal = Color(0xFF10B981)
val LiveCrimson = Color(0xFFEF4444)

private val StudioDarkColorScheme = darkColorScheme(
    primary = AmberDialGlow,
    onPrimary = Color(0xFF14110A),
    primaryContainer = Color(0xFF3D2C00),
    onPrimaryContainer = AmberSoft,
    secondary = EmeraldSignal,
    onSecondary = Color(0xFF062118),
    secondaryContainer = Color(0xFF0B3B2B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF60A5FA),
    background = ObsidianBackground,
    onBackground = Color(0xFFF3F4F6),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = Color(0xFF9CA3AF),
    error = LiveCrimson
)

private val StudioLightColorScheme = lightColorScheme(
    primary = Color(0xFFD97706),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    background = Color(0xFFF5F4F0),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE7E5DF),
    onSurfaceVariant = Color(0xFF4B5563),
    error = Color(0xFFDC2626)
)

@Composable
fun MyRadioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme,
        content = content
    )
}
