package com.solwhalelabs.passgen.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PassGenColors {
    val Canvas = Color(0xFF000000)
    val SurfaceLow = Color(0xFF0A0A0A)
    val SurfaceCard = Color(0xFF111111)
    val SurfaceElevated = Color(0xFF141416)
    val Hairline = Color(0xFF1F1F1F)
    val HairlineStrong = Color(0xFF2E2E32)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFD0D0D6)
    val TextMuted = Color(0xFF8E8E96)
    val ButtonPrimaryBg = Color(0xFFFFFFFF)
    val ButtonPrimaryFg = Color(0xFF000000)
}

val MonochromeColorScheme = darkColorScheme(
    primary = PassGenColors.ButtonPrimaryBg,
    onPrimary = PassGenColors.ButtonPrimaryFg,
    background = PassGenColors.Canvas,
    onBackground = PassGenColors.TextPrimary,
    surface = PassGenColors.SurfaceLow,
    onSurface = PassGenColors.TextPrimary,
    surfaceVariant = PassGenColors.SurfaceElevated,
    onSurfaceVariant = PassGenColors.TextMuted,
    outline = PassGenColors.Hairline,
)

@Composable
fun PassGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        content = content,
    )
}
