package com.accord.hhtransfer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.AccentColor

// "Field Console" design system: calm grey canvas, white cards, one cobalt accent.
// Tertiary is the success colour, since Material 3 has no success role of its own.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2453C4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAF0FD),
    onPrimaryContainer = Color(0xFF1C42A0),
    secondary = Color(0xFF344054),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2F4F7),
    onSecondaryContainer = Color(0xFF344054),
    tertiary = Color(0xFF067647),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECFDF3),
    onTertiaryContainer = Color(0xFF067647),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEF3F2),
    onErrorContainer = Color(0xFFB42318),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFF5F6F8),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFF2F4F7),
    onSurfaceVariant = Color(0xFF475467),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color(0xFFF2F4F7),
    // Dialogs and menus use this, and the design draws them white.
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFEEF1F5),
    outline = Color(0xFFD0D5DD),
    outlineVariant = Color(0xFFE4E7EC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DB0FF),
    onPrimary = Color(0xFF0B2466),
    primaryContainer = Color(0xFF1D2B4D),
    onPrimaryContainer = Color(0xFFDCE6FB),
    secondary = Color(0xFFC9D1E0),
    onSecondary = Color(0xFF1F2A40),
    secondaryContainer = Color(0xFF24324F),
    onSecondaryContainer = Color(0xFFDCE1EE),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF003924),
    tertiaryContainer = Color(0xFF10372B),
    onTertiaryContainer = Color(0xFF6EE7B7),
    error = Color(0xFFFDA29B),
    onError = Color(0xFF55160C),
    errorContainer = Color(0xFF55160C),
    onErrorContainer = Color(0xFFFEE4E2),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE4E9F2),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFE4E9F2),
    surfaceVariant = Color(0xFF1B2538),
    onSurfaceVariant = Color(0xFFA6B1C6),
    surfaceContainerLowest = Color(0xFF131C2E),
    surfaceContainerLow = Color(0xFF172135),
    surfaceContainer = Color(0xFF1B2538),
    surfaceContainerHigh = Color(0xFF1F2A40),
    surfaceContainerHighest = Color(0xFF24324F),
    outline = Color(0xFF3A4A6B),
    outlineVariant = Color(0xFF24324F),
)

/** A status or category colour pair: a pale [container] and the [content] drawn on it. */
@Immutable
data class Tone(val container: Color, val content: Color)

/** Colours the design uses that Material 3 has no role for. */
@Immutable
data class HHColors(
    val success: Tone,
    val warning: Tone,
    val danger: Tone,
    val neutral: Tone,
    val info: Tone,
    // Category tints, only ever for task icon tiles.
    val transferTile: Tone,
    val mapsTile: Tone,
    val updatesTile: Tone,
    val credentialsTile: Tone,
    val logsTile: Tone,
)

private val LightExtended = HHColors(
    success = Tone(Color(0xFFECFDF3), Color(0xFF067647)),
    warning = Tone(Color(0xFFFFFAEB), Color(0xFFB54708)),
    danger = Tone(Color(0xFFFEF3F2), Color(0xFFB42318)),
    neutral = Tone(Color(0xFFF2F4F7), Color(0xFF344054)),
    info = Tone(Color(0xFFEAF0FD), Color(0xFF1C42A0)),
    transferTile = Tone(Color(0xFFEAF0FD), Color(0xFF2453C4)),
    mapsTile = Tone(Color(0xFFE3F5F7), Color(0xFF0E6D80)),
    updatesTile = Tone(Color(0xFFF1EDFC), Color(0xFF5B3AB8)),
    credentialsTile = Tone(Color(0xFFFFF4E5), Color(0xFF9A4A06)),
    logsTile = Tone(Color(0xFFF2F4F7), Color(0xFF344054)),
)

private val DarkExtended = HHColors(
    success = Tone(Color(0xFF10372B), Color(0xFF6EE7B7)),
    warning = Tone(Color(0xFF3D2A08), Color(0xFFFEC84B)),
    danger = Tone(Color(0xFF55160C), Color(0xFFFDA29B)),
    neutral = Tone(Color(0xFF24324F), Color(0xFFC9D1E0)),
    info = Tone(Color(0xFF1D2B4D), Color(0xFFA9BCFF)),
    transferTile = Tone(Color(0xFF1D2B4D), Color(0xFF8DB0FF)),
    mapsTile = Tone(Color(0xFF0E3239), Color(0xFF67D4E4)),
    updatesTile = Tone(Color(0xFF2A2150), Color(0xFFBBA6F5)),
    credentialsTile = Tone(Color(0xFF3D2A08), Color(0xFFFDB863)),
    logsTile = Tone(Color(0xFF24324F), Color(0xFFC9D1E0)),
)

/**
 * The ink sidebar. It is dark in both light and dark mode, so these colours are fixed
 * rather than part of the colour scheme.
 */
object SidebarColors {
    val background = Color(0xFF0F1729)
    val text = Color(0xFFC9D1E0)
    val textStrong = Color(0xFFFFFFFF)
    val textMuted = Color(0xFF8C98B1)
    val textSubtle = Color(0xFFA6B1C6)
    val activeItem = Color(0xFF1D2B4D)
    val activeIcon = Color(0xFF8DB0FF)
    val logo = Color(0xFF3D6BF0)
    val divider = Color(0xFF1F2B44)
    val card = Color(0xFF16213A)
    val cardBorder = Color(0xFF24324F)
    val cardBorderSelected = Color(0xFF2A3A5C)
    val link = Color(0xFFA9BCFF)
    val online = Color(0xFF34D399)
    val encrypted = Tone(Color(0xFF10372B), Color(0xFF6EE7B7))
    val error = Color(0xFFFDA29B)
}

private val LocalHHColors = staticCompositionLocalOf { LightExtended }

object HHTheme {
    val colors: HHColors
        @Composable get() = LocalHHColors.current
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    // Buttons and inputs.
    small = RoundedCornerShape(8.dp),
    // Cards.
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.26).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.24).sp),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    // Section eyebrows: shown in capitals.
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.66.sp),
)

/** Monospace style for hex values, paths and other machine-readable text. */
val CodeTextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)

/** The four colours an accent sets: [primary] and what sits on it, and its pale [container] pair. */
@Immutable
private data class AccentTones(val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color)

private data class AccentPalette(val light: AccentTones, val dark: AccentTones)

// Cobalt is the design's own accent. The others keep its contrast: text on each container stays readable.
private val AccentPalettes = mapOf(
    AccentColor.Cobalt to AccentPalette(
        AccentTones(Color(0xFF2453C4), Color(0xFFFFFFFF), Color(0xFFEAF0FD), Color(0xFF1C42A0)),
        AccentTones(Color(0xFF8DB0FF), Color(0xFF0B2466), Color(0xFF1D2B4D), Color(0xFFDCE6FB)),
    ),
    AccentColor.Teal to AccentPalette(
        AccentTones(Color(0xFF0E6D80), Color(0xFFFFFFFF), Color(0xFFE3F5F7), Color(0xFF0B5566)),
        AccentTones(Color(0xFF67D4E4), Color(0xFF00363F), Color(0xFF0E3239), Color(0xFFCDF3F8)),
    ),
    AccentColor.Violet to AccentPalette(
        AccentTones(Color(0xFF5B3AB8), Color(0xFFFFFFFF), Color(0xFFF1EDFC), Color(0xFF46289A)),
        AccentTones(Color(0xFFBBA6F5), Color(0xFF2A1466), Color(0xFF2A2150), Color(0xFFE9E1FD)),
    ),
    AccentColor.Magenta to AccentPalette(
        AccentTones(Color(0xFFB0185A), Color(0xFFFFFFFF), Color(0xFFFDEEF5), Color(0xFF8F1449)),
        AccentTones(Color(0xFFF9A8D4), Color(0xFF500724), Color(0xFF4A1430), Color(0xFFFCE7F3)),
    ),
    AccentColor.Orange to AccentPalette(
        AccentTones(Color(0xFFB93D0A), Color(0xFFFFFFFF), Color(0xFFFFF1E8), Color(0xFF8F3008)),
        AccentTones(Color(0xFFFDBA74), Color(0xFF4A1D04), Color(0xFF3D2412), Color(0xFFFFE7D4)),
    ),
    AccentColor.Slate to AccentPalette(
        AccentTones(Color(0xFF475467), Color(0xFFFFFFFF), Color(0xFFEEF1F5), Color(0xFF344054)),
        AccentTones(Color(0xFFC9D1E0), Color(0xFF1F2A40), Color(0xFF24324F), Color(0xFFE4E9F2)),
    ),
)

private fun AccentColor.tones(darkTheme: Boolean): AccentTones =
    AccentPalettes.getValue(this).let { if (darkTheme) it.dark else it.light }

/** The colour that stands for this accent, for swatches. */
fun AccentColor.swatch(darkTheme: Boolean): Color = tones(darkTheme).primary

/** The colour to draw on [swatch], such as a check mark. */
fun AccentColor.onSwatch(darkTheme: Boolean): Color = tones(darkTheme).onPrimary

private fun ColorScheme.withAccent(tones: AccentTones) = copy(
    primary = tones.primary,
    onPrimary = tones.onPrimary,
    primaryContainer = tones.container,
    onPrimaryContainer = tones.onContainer,
    surfaceTint = tones.primary,
    inversePrimary = tones.container,
)

@Composable
fun HHTransferTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentColor = AccentColor.Cobalt,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalHHColors provides if (darkTheme) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = base.withAccent(accent.tones(darkTheme)),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
