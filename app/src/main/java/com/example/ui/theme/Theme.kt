package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class ThemeMode(val id: String, val labelFa: String) {
    SYSTEM("system", "هماهنگ با سیستم"),
    LIGHT("light", "حالت روشن"),
    DARK("dark", "حالت تاریک");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

data class RasaExtendedColors(
    val outgoingBubble: Color,
    val onOutgoingBubble: Color,
    val incomingBubble: Color,
    val onIncomingBubble: Color,
    val isDark: Boolean
)

val LocalRasaColors = staticCompositionLocalOf {
    RasaExtendedColors(
        outgoingBubble = AccentPreset.TURQUOISE.bubbleOutgoingLight,
        onOutgoingBubble = Color.White,
        incomingBubble = Color.White,
        onIncomingBubble = Color(0xFF141C1E),
        isDark = false
    )
}

val RasaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RasaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.TURQUOISE,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (useDark) buildDarkColorScheme(accentPreset) else buildLightColorScheme(accentPreset)
    val extended = RasaExtendedColors(
        outgoingBubble = if (useDark) accentPreset.bubbleOutgoingDark else accentPreset.bubbleOutgoingLight,
        onOutgoingBubble = Color.White,
        incomingBubble = if (useDark) Color(0xFF1A2529) else Color.White,
        onIncomingBubble = if (useDark) Color(0xFFE5EFF1) else Color(0xFF141C1E),
        isDark = useDark
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalRasaColors provides extended
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RasaTypography,
            shapes = RasaShapes,
            content = content
        )
    }
}
