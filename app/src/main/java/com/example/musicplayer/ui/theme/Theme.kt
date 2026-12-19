package com.example.musicplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.musicplayer.data.ThemeMode

val NavyBackground = Color(0xFF0E1320)
val NavyCard = Color(0xFF182033)
val NavyElevated = Color(0xFF212B45)
val DefaultAccent = Color(0xFF4DA3FF)

val AccentColorOptions = listOf(
    Color(0xFF4DA3FF),
    Color(0xFF8B5CF6),
    Color(0xFF10B981),
    Color(0xFFF43F5E),
    Color(0xFFF59E0B),
    Color(0xFF06B6D4)
)

@Composable
fun MusicPlayerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = DefaultAccent,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            background = NavyBackground,
            onBackground = Color(0xFFEAF0FF),
            surface = NavyBackground,
            onSurface = Color(0xFFEAF0FF),
            surfaceVariant = NavyCard,
            onSurfaceVariant = Color(0xFFA0ACC6)
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            background = Color(0xFFF4F6FB),
            onBackground = Color(0xFF0E1320),
            surface = Color(0xFFF4F6FB),
            onSurface = Color(0xFF0E1320),
            surfaceVariant = Color.White,
            onSurfaceVariant = Color(0xFF5A657E)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
