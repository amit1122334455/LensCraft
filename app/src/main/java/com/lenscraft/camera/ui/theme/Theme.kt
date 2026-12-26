package com.lenscraft.camera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Refined Faded Matte Editorial Camera Palette (calm, timeless, zero neon)
val LensBlack = Color(0xFF0B0C0E)           // Soft matte charcoal black
val LensSurface = Color(0xFF14161A)         // Muted frosted slate surface
val LensSurfaceVariant = Color(0xFF1E2127)  // Quiet elevated matte pill
val LensGlassBorder = Color(0x17FFFFFF)     // Ultra-subtle mist hairline
val LensAccent = Color(0xFFE6E3DC)          // Soft faded bone / alabaster
val LensTechCyan = Color(0xFFB8B1A6)        // Warm faded stone / taupe
val LensRecordRed = Color(0xFFD65C56)       // Muted dusty cinema red
val LensTextPrimary = Color(0xFFECEAE4)     // Warm off-white platinum
val LensTextSecondary = Color(0xFF838892)   // Faded cool slate gray
val LensDivider = Color(0xFF282C34)

private val LensColorScheme = darkColorScheme(
    primary = LensAccent,
    onPrimary = Color(0xFF111214),
    secondary = LensTechCyan,
    onSecondary = LensBlack,
    background = LensBlack,
    onBackground = LensTextPrimary,
    surface = LensSurface,
    onSurface = LensTextPrimary,
    surfaceVariant = LensSurfaceVariant,
    onSurfaceVariant = LensTextSecondary,
    outline = LensDivider,
    error = LensRecordRed
)

@Composable
fun LensCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LensColorScheme,
        content = content
    )
}
