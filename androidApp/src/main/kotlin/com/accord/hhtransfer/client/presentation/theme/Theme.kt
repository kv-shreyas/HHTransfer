package com.accord.hhtransfer.client.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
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
import androidx.annotation.StringRes
import com.accord.hhtransfer.client.R

// The desktop host's "Field Console" design system (shared/.../ui/theme/Theme.kt), ported here because
// :shared is JVM only. Keep the two in step: same canvas, cards, accents and type scale.
// Tertiary is the success colour, since Material 3 has no success role of its own.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2453C4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E4FB),
    onPrimaryContainer = Color(0xFF1C42A0),
    secondary = Color(0xFF344054),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDD5E0),
    onSecondaryContainer = Color(0xFF344054),
    tertiary = Color(0xFF067647),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3F5E1),
    onTertiaryContainer = Color(0xFF067647),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE0DD),
    onErrorContainer = Color(0xFFB42318),
    background = Color(0xFFE2E7EE),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFE2E7EE),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFD4DBE4),
    onSurfaceVariant = Color(0xFF3D4A5C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE0E5EC),
    surfaceContainer = Color(0xFFD4DBE4),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFC7D0DB),
    outline = Color(0xFFB4BDCA),
    outlineVariant = Color(0xFFB3BDCB),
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
    outlineVariant = Color(0xFF34466A),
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
    val transferTile: Tone,
    val updatesTile: Tone,
    val logsTile: Tone,
)

private val LightExtended = HHColors(
    success = Tone(Color(0xFFD3F5E1), Color(0xFF067647)),
    warning = Tone(Color(0xFFFDEFC7), Color(0xFFB54708)),
    danger = Tone(Color(0xFFFDE0DD), Color(0xFFB42318)),
    neutral = Tone(Color(0xFFDCE2EA), Color(0xFF344054)),
    info = Tone(Color(0xFFD9E4FB), Color(0xFF1C42A0)),
    transferTile = Tone(Color(0xFFD9E4FB), Color(0xFF2453C4)),
    updatesTile = Tone(Color(0xFFE2DAF9), Color(0xFF5B3AB8)),
    logsTile = Tone(Color(0xFFDCE2EA), Color(0xFF344054)),
)

private val DarkExtended = HHColors(
    success = Tone(Color(0xFF10372B), Color(0xFF6EE7B7)),
    warning = Tone(Color(0xFF3D2A08), Color(0xFFFEC84B)),
    danger = Tone(Color(0xFF55160C), Color(0xFFFDA29B)),
    neutral = Tone(Color(0xFF24324F), Color(0xFFC9D1E0)),
    info = Tone(Color(0xFF1D2B4D), Color(0xFFA9BCFF)),
    transferTile = Tone(Color(0xFF1D2B4D), Color(0xFF8DB0FF)),
    updatesTile = Tone(Color(0xFF2A2150), Color(0xFFBBA6F5)),
    logsTile = Tone(Color(0xFF24324F), Color(0xFFC9D1E0)),
)

/**
 * The ink header, the phone's counterpart of the desktop's ink sidebar. It is dark in both light and
 * dark mode, so these colours are fixed rather than part of the colour scheme.
 */
object InkColors {
    val background = Color(0xFF0F1729)
    val text = Color(0xFFC9D1E0)
    val textStrong = Color(0xFFFFFFFF)
    val textMuted = Color(0xFF8C98B1)
    val card = Color(0xFF16213A)
    val cardBorder = Color(0xFF24324F)
    val online = Color(0xFF34D399)
    val error = Color(0xFFFDA29B)
    val warning = Color(0xFFFEC84B)

    val logo: Color @Composable get() = LocalInkAccent.current.logo
    val activeIcon: Color @Composable get() = LocalInkAccent.current.activeIcon
}

/** Terminal colours for the log viewer, the same in both themes. */
object ConsoleColors {
    val background = Color(0xFF0B1120)
    val text = Color(0xFFC9D1E0)
    val muted = Color(0xFF8C98B1)
    val error = Color(0xFFFDA29B)
    val warning = Color(0xFFFEC84B)
    val success = Color(0xFF6EE7B7)
}

private val LocalHHColors = staticCompositionLocalOf { LightExtended }

object HHTheme {
    val colors: HHColors
        @Composable get() = LocalHHColors.current
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.26).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.22).sp),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    // Section eyebrows: shown in capitals.
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.66.sp),
)

/** How thick every card's border is, so cards read as distinct panels on the page. */
val CardBorderWidth = 1.5.dp

@Composable
fun cardBorder(): BorderStroke = BorderStroke(CardBorderWidth, MaterialTheme.colorScheme.outlineVariant)

/** Monospace style for paths, log lines and other machine-readable text. */
val CodeTextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)

/** How the app picks light or dark, as on the desktop's Settings screen. */
enum class ThemeMode(@StringRes val labelRes: Int) {
    System(R.string.theme_mode_system),
    Light(R.string.theme_mode_light),
    Dark(R.string.theme_mode_dark),
}

/** The app's accent colour: buttons, links, selection and focus. Same choices as the desktop. */
enum class AccentColor(@StringRes val labelRes: Int) {
    Cobalt(R.string.accent_cobalt),
    Teal(R.string.accent_teal),
    Violet(R.string.accent_violet),
    Magenta(R.string.accent_magenta),
    Orange(R.string.accent_orange),
    Slate(R.string.accent_slate),
}

@Immutable
private data class AccentTones(val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color)

/** The accent on the ink header, the same in light and dark mode. */
@Immutable
private data class InkAccent(val logo: Color, val activeIcon: Color)

private data class AccentPalette(val light: AccentTones, val dark: AccentTones, val ink: InkAccent)

private val AccentPalettes = mapOf(
    AccentColor.Cobalt to AccentPalette(
        AccentTones(Color(0xFF2453C4), Color(0xFFFFFFFF), Color(0xFFD9E4FB), Color(0xFF1C42A0)),
        AccentTones(Color(0xFF8DB0FF), Color(0xFF0B2466), Color(0xFF1D2B4D), Color(0xFFDCE6FB)),
        InkAccent(Color(0xFF3D6BF0), Color(0xFF8DB0FF)),
    ),
    AccentColor.Teal to AccentPalette(
        AccentTones(Color(0xFF0E6D80), Color(0xFFFFFFFF), Color(0xFFCDEDF1), Color(0xFF0B5566)),
        AccentTones(Color(0xFF67D4E4), Color(0xFF00363F), Color(0xFF0E3239), Color(0xFFCDF3F8)),
        InkAccent(Color(0xFF0B7A8E), Color(0xFF67D4E4)),
    ),
    AccentColor.Violet to AccentPalette(
        AccentTones(Color(0xFF5B3AB8), Color(0xFFFFFFFF), Color(0xFFE2DAF9), Color(0xFF46289A)),
        AccentTones(Color(0xFFBBA6F5), Color(0xFF2A1466), Color(0xFF2A2150), Color(0xFFE9E1FD)),
        InkAccent(Color(0xFF7048E8), Color(0xFFBBA6F5)),
    ),
    AccentColor.Magenta to AccentPalette(
        AccentTones(Color(0xFFB0185A), Color(0xFFFFFFFF), Color(0xFFF9D9E8), Color(0xFF8F1449)),
        AccentTones(Color(0xFFF9A8D4), Color(0xFF500724), Color(0xFF4A1430), Color(0xFFFCE7F3)),
        InkAccent(Color(0xFFC2246F), Color(0xFFF9A8D4)),
    ),
    AccentColor.Orange to AccentPalette(
        AccentTones(Color(0xFFB93D0A), Color(0xFFFFFFFF), Color(0xFFFDDFCB), Color(0xFF8F3008)),
        AccentTones(Color(0xFFFDBA74), Color(0xFF4A1D04), Color(0xFF3D2412), Color(0xFFFFE7D4)),
        InkAccent(Color(0xFFC2510F), Color(0xFFFDBA74)),
    ),
    AccentColor.Slate to AccentPalette(
        AccentTones(Color(0xFF475467), Color(0xFFFFFFFF), Color(0xFFDCE2EA), Color(0xFF344054)),
        AccentTones(Color(0xFFC9D1E0), Color(0xFF1F2A40), Color(0xFF24324F), Color(0xFFE4E9F2)),
        InkAccent(Color(0xFF5B6B82), Color(0xFFC9D1E0)),
    ),
)

private val LocalInkAccent = staticCompositionLocalOf { AccentPalettes.getValue(AccentColor.Cobalt).ink }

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
fun SecureTransferTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentColor = AccentColor.Cobalt,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val tones = accent.tones(darkTheme)
    val extended = (if (darkTheme) DarkExtended else LightExtended).copy(
        info = Tone(tones.container, if (darkTheme) tones.primary else tones.onContainer),
        transferTile = Tone(tones.container, tones.primary),
    )
    val colorScheme = base.withAccent(tones)
    CompositionLocalProvider(
        LocalHHColors provides extended,
        LocalInkAccent provides AccentPalettes.getValue(accent).ink,
    ) {
        MaterialTheme(colorScheme = colorScheme, shapes = AppShapes, typography = AppTypography) {
            Surface(color = colorScheme.background, contentColor = colorScheme.onBackground, content = content)
        }
    }
}
