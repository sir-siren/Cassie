package com.cashcounter.ledger.widget

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.material3.ColorProviders

/**
 * Material 3 Glance color palette aligned with Caisse's botanical lime/mint light theme
 * and obsidian dark theme.
 */
object CaisseWidgetTheme {
    private val LightScheme = lightColorScheme(
        primary = Color(0xFF141711),
        onPrimary = Color(0xFFFDFEF9),
        primaryContainer = Color(0xFFC5F467),
        onPrimaryContainer = Color(0xFF11150D),
        secondary = Color(0xFF3E5220),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEEF5DF),
        onSecondaryContainer = Color(0xFF171C12),
        tertiary = Color(0xFF1C2317),
        onTertiary = Color(0xFFD5F98B),
        background = Color(0xFFF8FAF3),
        onBackground = Color(0xFF141711),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF141711),
        surfaceVariant = Color(0xFFEDF2E3),
        onSurfaceVariant = Color(0xFF47503E),
        outline = Color(0xFFD2DAC5),
    )

    private val DarkScheme = darkColorScheme(
        primary = Color(0xFFC5F467),
        onPrimary = Color(0xFF12160D),
        primaryContainer = Color(0xFF283518),
        onPrimaryContainer = Color(0xFFDDFB9E),
        secondary = Color(0xFFA9D95C),
        onSecondary = Color(0xFF151C0E),
        secondaryContainer = Color(0xFF1E241A),
        onSecondaryContainer = Color(0xFFE7EFE0),
        tertiary = Color(0xFFC5F467),
        onTertiary = Color(0xFF11150D),
        background = Color(0xFF10130E),
        onBackground = Color(0xFFF1F5EC),
        surface = Color(0xFF171B14),
        onSurface = Color(0xFFF1F5EC),
        surfaceVariant = Color(0xFF22281D),
        onSurfaceVariant = Color(0xFFB3BEA8),
        outline = Color(0xFF343D2D),
    )

    val colors = ColorProviders(
        light = LightScheme,
        dark = DarkScheme,
    )
}
