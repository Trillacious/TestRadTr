package com.trillai.trillestradio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeId(val label: String, val isLight: Boolean = false) {
    TRILL_DARK("Trill Dark"),
    DAYLIGHT("Daylight", isLight = true),
    MIDNIGHT("Midnight"),
    FOREST("Forest"),
    AMBER("Amber"),
    OCEAN("Ocean"),
    MONO("Mono");

    companion object {
        fun fromKey(key: String): AppThemeId =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: TRILL_DARK
    }
}

enum class TranscriptTextSize(val label: String, val scaleSp: Float) {
    SMALL("Small", 13f),
    MEDIUM("Medium", 15f),
    LARGE("Large", 18f),
    XL("XL", 21f),
    XXL("2XL", 24f),
    XXXL("3XL", 28f);

    companion object {
        fun fromKey(key: String): TranscriptTextSize =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TranscriptDensity(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact");

    companion object {
        fun fromKey(key: String): TranscriptDensity =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: COMFORTABLE
    }
}

@Immutable
data class TrillPalette(
    val id: AppThemeId,
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val card2: Color,
    val txt: Color,
    val dim: Color,
    val dim2: Color,
    val line: Color,
    val line2: Color,
    val accent: Color,
    val accent2: Color,
    val violet: Color,
    val warning: Color,
    val danger: Color,
    val onAccent: Color,
)

private val TrillDarkPalette = TrillPalette(
    id = AppThemeId.TRILL_DARK,
    bg = Color(0xFF050505),
    bg2 = Color(0xFF0A0A0A),
    card = Color(0xF70A0C08),
    card2 = Color(0xFF050505),
    txt = Color(0xFFF7F7F2),
    dim = Color(0xFFC4C4B5),
    dim2 = Color(0xFF929387),
    line = Color(0x38FACC15),
    line2 = Color(0x6122C55E),
    accent = Color(0xFFFACC15),
    accent2 = Color(0xFF22C55E),
    violet = Color(0xFFA3E635),
    warning = Color(0xFFFACC15),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF050505),
)

private val DaylightPalette = TrillPalette(
    id = AppThemeId.DAYLIGHT,
    bg = Color(0xFFF4F6F0),
    bg2 = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    card2 = Color(0xFFECEFE6),
    txt = Color(0xFF10130E),
    dim = Color(0xFF41473C),
    dim2 = Color(0xFF636A5D),
    line = Color(0x2810130E),
    line2 = Color(0x4516A34A),
    accent = Color(0xFFCA8A04),
    accent2 = Color(0xFF16A34A),
    violet = Color(0xFF4D7C0F),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    onAccent = Color(0xFFFFFFFF),
)

private val MidnightPalette = TrillPalette(
    id = AppThemeId.MIDNIGHT,
    bg = Color(0xFF070B18),
    bg2 = Color(0xFF0C1226),
    card = Color(0xF70E162E),
    card2 = Color(0xFF090E1E),
    txt = Color(0xFFF1F5F9),
    dim = Color(0xFFCBD5E1),
    dim2 = Color(0xFF94A3B8),
    line = Color(0x3867E8F9),
    line2 = Color(0x4FA78BFA),
    accent = Color(0xFF67E8F9),
    accent2 = Color(0xFFA78BFA),
    violet = Color(0xFFC084FC),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF070B18),
)

private val ForestPalette = TrillPalette(
    id = AppThemeId.FOREST,
    bg = Color(0xFF07110B),
    bg2 = Color(0xFF0C1B12),
    card = Color(0xF70D1D14),
    card2 = Color(0xFF07110B),
    txt = Color(0xFFECFDF5),
    dim = Color(0xFFA7F3D0),
    dim2 = Color(0xFF6EE7B7),
    line = Color(0x384ADE80),
    line2 = Color(0x4DA3E635),
    accent = Color(0xFF4ADE80),
    accent2 = Color(0xFFA3E635),
    violet = Color(0xFF34D399),
    warning = Color(0xFFFACC15),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF07110B),
)

private val AmberPalette = TrillPalette(
    id = AppThemeId.AMBER,
    bg = Color(0xFF0C0902),
    bg2 = Color(0xFF171105),
    card = Color(0xF7191306),
    card2 = Color(0xFF0C0902),
    txt = Color(0xFFFFFBEB),
    dim = Color(0xFFFDE68A),
    dim2 = Color(0xFFD6B96E),
    line = Color(0x3BFBBF24),
    line2 = Color(0x52F97316),
    accent = Color(0xFFFBBF24),
    accent2 = Color(0xFFF97316),
    violet = Color(0xFFFCD34D),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF0C0902),
)

private val OceanPalette = TrillPalette(
    id = AppThemeId.OCEAN,
    bg = Color(0xFF04121C),
    bg2 = Color(0xFF082030),
    card = Color(0xF7082132),
    card2 = Color(0xFF04121C),
    txt = Color(0xFFECFEFF),
    dim = Color(0xFFA5F3FC),
    dim2 = Color(0xFF67C4D4),
    line = Color(0x3822D3EE),
    line2 = Color(0x4D34D399),
    accent = Color(0xFF22D3EE),
    accent2 = Color(0xFF34D399),
    violet = Color(0xFF38BDF8),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF04121C),
)

private val MonoPalette = TrillPalette(
    id = AppThemeId.MONO,
    bg = Color(0xFF000000),
    bg2 = Color(0xFF0D0D0D),
    card = Color(0xFF0A0A0A),
    card2 = Color(0xFF000000),
    txt = Color(0xFFFFFFFF),
    dim = Color(0xFFD4D4D4),
    dim2 = Color(0xFFA3A3A3),
    line = Color(0x4DFFFFFF),
    line2 = Color(0x80FFFFFF),
    accent = Color(0xFFFFFFFF),
    accent2 = Color(0xFFD4D4D4),
    violet = Color(0xFFE5E5E5),
    warning = Color(0xFFFFFFFF),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF000000),
)

fun paletteFor(id: AppThemeId): TrillPalette = when (id) {
    AppThemeId.TRILL_DARK -> TrillDarkPalette
    AppThemeId.DAYLIGHT -> DaylightPalette
    AppThemeId.MIDNIGHT -> MidnightPalette
    AppThemeId.FOREST -> ForestPalette
    AppThemeId.AMBER -> AmberPalette
    AppThemeId.OCEAN -> OceanPalette
    AppThemeId.MONO -> MonoPalette
}

val LocalTrillPalette = staticCompositionLocalOf { TrillDarkPalette }

private fun TrillPalette.toColorScheme(): ColorScheme = if (id.isLight) {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.16f),
        onPrimaryContainer = txt,
        secondary = accent2,
        onSecondary = onAccent,
        secondaryContainer = accent2.copy(alpha = 0.16f),
        onSecondaryContainer = txt,
        tertiary = violet,
        onTertiary = onAccent,
        error = danger,
        onError = Color.White,
        background = bg,
        onBackground = txt,
        surface = card,
        onSurface = txt,
        surfaceVariant = bg2,
        onSurfaceVariant = dim,
        surfaceContainerLowest = bg,
        surfaceContainerLow = card2,
        surfaceContainer = card,
        surfaceContainerHigh = bg2,
        surfaceContainerHighest = line,
        outline = line,
        outlineVariant = line2,
    )
} else {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = accent,
        secondary = accent2,
        onSecondary = onAccent,
        secondaryContainer = accent2.copy(alpha = 0.18f),
        onSecondaryContainer = accent2,
        tertiary = violet,
        onTertiary = onAccent,
        error = danger,
        onError = Color.White,
        background = bg,
        onBackground = txt,
        surface = card,
        onSurface = txt,
        surfaceVariant = bg2,
        onSurfaceVariant = dim,
        surfaceContainerLowest = bg,
        surfaceContainerLow = card2,
        surfaceContainer = card,
        surfaceContainerHigh = bg2,
        surfaceContainerHighest = line,
        outline = line,
        outlineVariant = line2,
    )
}

@Composable
fun TrillestRadioTheme(
    themeId: AppThemeId = AppThemeId.TRILL_DARK,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(themeId)
    CompositionLocalProvider(LocalTrillPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = ScannerTypography,
            shapes = ScannerShapes,
            content = content,
        )
    }
}
