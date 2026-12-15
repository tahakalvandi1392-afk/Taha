package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val id: String,
    val labelFa: String,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val secondaryLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val secondaryDark: Color,
    val bubbleOutgoingLight: Color,
    val bubbleOutgoingDark: Color
) {
    TURQUOISE(
        id = "turquoise",
        labelFa = "فیروزه‌ای اصیل",
        primaryLight = Color(0xFF0C5A63),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFC2ECEF),
        onPrimaryContainerLight = Color(0xFF002024),
        secondaryLight = Color(0xFFD9644A),
        primaryDark = Color(0xFF66D7E2),
        onPrimaryDark = Color(0xFF00363C),
        primaryContainerDark = Color(0xFF004F57),
        onPrimaryContainerDark = Color(0xFFC2ECEF),
        secondaryDark = Color(0xFFFFB4A3),
        bubbleOutgoingLight = Color(0xFF0C5A63),
        bubbleOutgoingDark = Color(0xFF134E56)
    ),
    EMERALD(
        id = "emerald",
        labelFa = "زمردی آرام",
        primaryLight = Color(0xFF0F6B52),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFBDF2DF),
        onPrimaryContainerLight = Color(0xFF002117),
        secondaryLight = Color(0xFF2B6CB0),
        primaryDark = Color(0xFF6ADBB9),
        onPrimaryDark = Color(0xFF003829),
        primaryContainerDark = Color(0xFF00513D),
        onPrimaryContainerDark = Color(0xFFBDF2DF),
        secondaryDark = Color(0xFF9BC8FF),
        bubbleOutgoingLight = Color(0xFF0F6B52),
        bubbleOutgoingDark = Color(0xFF145240)
    ),
    INDIGO(
        id = "indigo",
        labelFa = "لاجوردی مدرن",
        primaryLight = Color(0xFF2C4BA0),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFDCE1FF),
        onPrimaryContainerLight = Color(0xFF001453),
        secondaryLight = Color(0xFF0E7C7B),
        primaryDark = Color(0xFFB6C4FF),
        onPrimaryDark = Color(0xFF082775),
        primaryContainerDark = Color(0xFF1B3988),
        onPrimaryContainerDark = Color(0xFFDCE1FF),
        secondaryDark = Color(0xFF6EE0DE),
        bubbleOutgoingLight = Color(0xFF2C4BA0),
        bubbleOutgoingDark = Color(0xFF213878)
    ),
    CORAL(
        id = "coral",
        labelFa = "مرجانی گرم",
        primaryLight = Color(0xFFB84735),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFDAD3),
        onPrimaryContainerLight = Color(0xFF3E0500),
        secondaryLight = Color(0xFF0C5A63),
        primaryDark = Color(0xFFFFB4A6),
        onPrimaryDark = Color(0xFF641509),
        primaryContainerDark = Color(0xFF932E1F),
        onPrimaryContainerDark = Color(0xFFFFDAD3),
        secondaryDark = Color(0xFF66D7E2),
        bubbleOutgoingLight = Color(0xFFB84735),
        bubbleOutgoingDark = Color(0xFF7B2B1F)
    ),
    AMBER(
        id = "amber",
        labelFa = "کهربایی طلایی",
        primaryLight = Color(0xFF8F5400),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFDDB7),
        onPrimaryContainerLight = Color(0xFF2E1500),
        secondaryLight = Color(0xFF0F6B52),
        primaryDark = Color(0xFFFFB963),
        onPrimaryDark = Color(0xFF4C2700),
        primaryContainerDark = Color(0xFF6D3E00),
        onPrimaryContainerDark = Color(0xFFFFDDB7),
        secondaryDark = Color(0xFF6ADBB9),
        bubbleOutgoingLight = Color(0xFF8F5400),
        bubbleOutgoingDark = Color(0xFF633900)
    ),
    VIOLET(
        id = "violet",
        labelFa = "ارغوانی مینیمال",
        primaryLight = Color(0xFF623AB7),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFE7DEFF),
        onPrimaryContainerLight = Color(0xFF1F005E),
        secondaryLight = Color(0xFF0C5A63),
        primaryDark = Color(0xFFCCBEFF),
        onPrimaryDark = Color(0xFF340B87),
        primaryContainerDark = Color(0xFF4A239E),
        onPrimaryContainerDark = Color(0xFFE7DEFF),
        secondaryDark = Color(0xFF66D7E2),
        bubbleOutgoingLight = Color(0xFF623AB7),
        bubbleOutgoingDark = Color(0xFF442685)
    );

    companion object {
        fun fromId(id: String?): AccentPreset =
            entries.firstOrNull { it.id == id } ?: TURQUOISE
    }
}

fun buildLightColorScheme(preset: AccentPreset): ColorScheme = lightColorScheme(
    primary = preset.primaryLight,
    onPrimary = preset.onPrimaryLight,
    primaryContainer = preset.primaryContainerLight,
    onPrimaryContainer = preset.onPrimaryContainerLight,
    secondary = preset.secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE6DF),
    onSecondaryContainer = Color(0xFF381007),
    tertiary = Color(0xFF28666E),
    background = Color(0xFFF6F8F8),
    onBackground = Color(0xFF141C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141C1E),
    surfaceVariant = Color(0xFFEAF0F1),
    onSurfaceVariant = Color(0xFF4A595C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F5F6),
    surfaceContainer = Color(0xFFECEFF0),
    surfaceContainerHigh = Color(0xFFE4E9EA),
    outline = Color(0xFFBFCACC),
    outlineVariant = Color(0xFFDCE3E5),
    error = Color(0xFFBA1A1A)
)

fun buildDarkColorScheme(preset: AccentPreset): ColorScheme = darkColorScheme(
    primary = preset.primaryDark,
    onPrimary = preset.onPrimaryDark,
    primaryContainer = preset.primaryContainerDark,
    onPrimaryContainer = preset.onPrimaryContainerDark,
    secondary = preset.secondaryDark,
    onSecondary = Color(0xFF381007),
    secondaryContainer = Color(0xFF5A251B),
    onSecondaryContainer = Color(0xFFFFDAD3),
    tertiary = Color(0xFF8CD3DC),
    background = Color(0xFF0C1214),
    onBackground = Color(0xFFE3ECEE),
    surface = Color(0xFF11191C),
    onSurface = Color(0xFFE3ECEE),
    surfaceVariant = Color(0xFF1C272B),
    onSurfaceVariant = Color(0xFFA7B7BA),
    surfaceContainerLowest = Color(0xFF090E10),
    surfaceContainerLow = Color(0xFF141E21),
    surfaceContainer = Color(0xFF192428),
    surfaceContainerHigh = Color(0xFF212E33),
    outline = Color(0xFF3E4E52),
    outlineVariant = Color(0xFF263337),
    error = Color(0xFFFFB4AB)
)

val OnlineGreen = Color(0xFF22C55E)
val ReadTickBlue = Color(0xFF38BDF8)
val WarningAmber = Color(0xFFF59E0B)
