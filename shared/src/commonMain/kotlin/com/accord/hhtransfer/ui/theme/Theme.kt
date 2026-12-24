package com.accord.hhtransfer.ui.theme

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.AccentColor

// The design's light mode: a soft green-grey page, white cards, green-black text and quiet green-grey
// fills and borders. Each colour is the one the design uses in that place; the dark scheme below holds
// the design's dark twin of each. Tertiary is the success colour, since Material 3 has no success role.
// Primary and its container are replaced by the accent picked in Settings (see withAccent).
private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3F1EE),
    onPrimaryContainer = Color(0xFF0A5E51),
    // The design's ink: icons and picture strokes.
    secondary = Color(0xFF22302E),
    onSecondary = Color(0xFFFFFFFF),
    // Selected chips and segments: must show on a white card.
    secondaryContainer = Color(0xFFDCE3E1),
    onSecondaryContainer = Color(0xFF22302E),
    tertiary = Color(0xFF0A5E51),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3F1EE),
    onTertiaryContainer = Color(0xFF0A5E51),
    error = Color(0xFF8E2418),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF6DEDA),
    onErrorContainer = Color(0xFF8E2418),
    // The page.
    background = Color(0xFFF3F5F4),
    onBackground = Color(0xFF10201E),
    surface = Color(0xFFF3F5F4),
    onSurface = Color(0xFF10201E),
    surfaceVariant = Color(0xFFEEF1F0),
    // Secondary text.
    onSurfaceVariant = Color(0xFF5B6B68),
    // Cards.
    surfaceContainerLowest = Color(0xFFFFFFFF),
    // Bars and footers inside cards.
    surfaceContainerLow = Color(0xFFF8FAF9),
    // Icon tiles, path boxes and tile pictures.
    surfaceContainer = Color(0xFFEEF1F0),
    // Dialogs and menus, which the design draws white.
    surfaceContainerHigh = Color(0xFFFFFFFF),
    // The switch's off track and filled fields.
    surfaceContainerHighest = Color(0xFFDCE3E1),
    // Lines and quiet strokes.
    outline = Color(0xFF9AA8A4),
    // Card borders.
    outlineVariant = Color(0xFFDDE5E2),
)

// The design's dark mode (the "… · dark" artboards): a deep green-black page, cards one step lighter,
// soft green-grey text, and borders and fills a step or two above the cards. Each colour is the one the
// design puts where light mode has its light twin.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD1B2),
    onPrimary = Color(0xFF0A1F1B),
    primaryContainer = Color(0xFF12332D),
    onPrimaryContainer = Color(0xFF7BE0C6),
    // The design's ink (#22302E in light mode).
    secondary = Color(0xFFC5D2CF),
    onSecondary = Color(0xFF0A1F1B),
    secondaryContainer = Color(0xFF2C3D39),
    onSecondaryContainer = Color(0xFFC5D2CF),
    tertiary = Color(0xFF7BE0C6),
    onTertiary = Color(0xFF0A1F1B),
    tertiaryContainer = Color(0xFF12332D),
    onTertiaryContainer = Color(0xFF7BE0C6),
    error = Color(0xFFF2958A),
    onError = Color(0xFF3A1D19),
    errorContainer = Color(0xFF3A1D19),
    onErrorContainer = Color(0xFFF2958A),
    // The page (#F3F5F4 in light mode).
    background = Color(0xFF0C1514),
    onBackground = Color(0xFFE7EFED),
    surface = Color(0xFF0C1514),
    onSurface = Color(0xFFE7EFED),
    surfaceVariant = Color(0xFF1C2A27),
    // Secondary text (#5B6B68 in light mode).
    onSurfaceVariant = Color(0xFF93A4A0),
    // Cards (white in light mode).
    surfaceContainerLowest = Color(0xFF131E1C),
    // Bars and footers inside cards (#F8FAF9).
    surfaceContainerLow = Color(0xFF17231F),
    // Icon tiles, path boxes and tile pictures (#EEF1F0).
    surfaceContainer = Color(0xFF1C2A27),
    // Dialogs and menus, raised a step off the cards (#F1F4F3).
    surfaceContainerHigh = Color(0xFF1F2C29),
    // The switch's off track and filled fields (#DCE3E1).
    surfaceContainerHighest = Color(0xFF2B3A37),
    // Lines and quiet strokes (#9AA8A4).
    outline = Color(0xFF566965),
    // Card borders (#DDE5E2).
    outlineVariant = Color(0xFF2B3A37),
)

private val LightExtended = HHColors(
    success = Tone(Color(0xFFE3F1EE), Color(0xFF0A5E51)),
    warning = Tone(Color(0xFFF6E7D6), Color(0xFF7A3E09)),
    danger = Tone(Color(0xFFF6DEDA), Color(0xFF8E2418)),
    neutral = Tone(Color(0xFFEEF1F0), Color(0xFF22302E)),
    info = Tone(Color(0xFFE3F1EE), Color(0xFF0A5E51)),
    transferTile = Tone(Color(0xFFE3F1EE), Color(0xFF0E7C6B)),
    mapsTile = Tone(Color(0xFFCDEDF1), Color(0xFF0E6D80)),
    updatesTile = Tone(Color(0xFFE2DAF9), Color(0xFF5B3AB8)),
    credentialsTile = Tone(Color(0xFFF6E7D6), Color(0xFF7A3E09)),
    logsTile = Tone(Color(0xFFEEF1F0), Color(0xFF22302E)),
)

private val DarkExtended = HHColors(
    success = Tone(Color(0xFF12332D), Color(0xFF7BE0C6)),
    warning = Tone(Color(0xFF3A2A17), Color(0xFFF0B678)),
    danger = Tone(Color(0xFF3A1D19), Color(0xFFF2958A)),
    neutral = Tone(Color(0xFF1C2A27), Color(0xFFC5D2CF)),
    info = Tone(Color(0xFF12332D), Color(0xFF7BE0C6)),
    transferTile = Tone(Color(0xFF12332D), Color(0xFF4FD1B2)),
    mapsTile = Tone(Color(0xFF0E3239), Color(0xFF67D4E4)),
    updatesTile = Tone(Color(0xFF2A2150), Color(0xFFBBA6F5)),
    credentialsTile = Tone(Color(0xFF3A2A17), Color(0xFFF0B678)),
    logsTile = Tone(Color(0xFF1C2A27), Color(0xFFC5D2CF)),
)

/**
 * The ink sidebar. It is dark in both light and dark mode, so these colours are fixed
 * rather than part of the colour scheme.
 */
object SidebarColors {
    // A deep ink, so the accent glow rising from the bottom reads clearly. Every text colour below
    // keeps at least 6.5:1 on it (muted 6.5, subtle 8.7, text 12.3).
    val background = Color(0xFF0A1120)
    val text = Color(0xFFC9D1E0)
    val textStrong = Color(0xFFFFFFFF)
    val textMuted = Color(0xFF9AA5BD)
    val textSubtle = Color(0xFFA6B1C6)
    val divider = Color(0xFF1A2540)
    /** A raised surface on the ink: the selected device, the top of the sidebar's lift. */
    val card = Color(0xFF131C31)
    /** A quieter surface for resting cards and insets, one step above the ink. */
    val cardSubtle = Color(0xFF0F1729)
    /** A card under the pointer. */
    val cardHover = Color(0xFF17223A)
    val cardBorder = Color(0xFF25344F)
    val online = Color(0xFF34D399)

    // These follow the accent colour, tuned for the dark ink background.
    val activeItem: Color @Composable get() = LocalSidebarAccent.current.activeItem
    val activeIcon: Color @Composable get() = LocalSidebarAccent.current.activeIcon
    val logo: Color @Composable get() = LocalSidebarAccent.current.logo

    /**
     * The sidebar's own background: the ink tinted 35% toward the accent, so the sidebar carries the
     * accent but stays dark in light and dark mode alike. Every text colour here keeps at least 5:1 on
     * it for all twelve accents (muted text is the lowest, at about 5.2:1 on Teal).
     */
    val surface: Color @Composable get() = lerp(background, logo, 0.35f)

    /** A selected item on [surface]: the accent, lighter than the surface so the selection shows. */
    val selected: Color @Composable get() = logo.copy(alpha = 0.55f)
    val cardBorderSelected: Color @Composable get() = LocalSidebarAccent.current.selectedBorder
    val link: Color @Composable get() = LocalSidebarAccent.current.link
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

/** How thick every card's border is, so cards read as distinct panels on the page. */
val CardBorderWidth = 1.5.dp

/** The border every card and panel uses: [CardBorderWidth] in the outline colour for cards. */
@Composable
fun cardBorder(): BorderStroke = BorderStroke(CardBorderWidth, MaterialTheme.colorScheme.outlineVariant)

/** Monospace style for hex values, paths and other machine-readable text. */
val CodeTextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)

// Matte accents: each hue with its saturation turned down and a touch of grey mixed in, for a calm,
// chalky look instead of a glossy one. Every pair keeps WCAG AA contrast (4.5:1 or more): primary on
// white and on the canvas, text on each container, dark-mode primary on its cards, and on the ink
// sidebar white on the logo and selected item, the active icon and links on the ink.
private val AccentPalettes = mapOf(
    // The design's green: #0E7C6B on light pages; in dark mode its bright twin #4FD1B2, with dark ink on
    // it. On the sidebar, the Overview hero's greens.
    AccentColor.Jade to AccentPalette(
        AccentTones(Color(0xFF0E7C6B), Color(0xFFFFFFFF), Color(0xFFE3F1EE), Color(0xFF0A5E51)),
        AccentTones(Color(0xFF4FD1B2), Color(0xFF0A1F1B), Color(0xFF12332D), Color(0xFF7BE0C6)),
        SidebarAccent(Color(0xFF0E7C6B), Color(0xFF5FD3B5), Color(0xFF17493F), Color(0xFF7BE0C6), Color(0xFF2C4A45)),
    ),
    // Matte blue.
    AccentColor.Cobalt to AccentPalette(
        AccentTones(Color(0xFF3A5A9F), Color(0xFFFFFFFF), Color(0xFFDEE4F0), Color(0xFF2C4680)),
        AccentTones(Color(0xFF9DB2DE), Color(0xFF162A52), Color(0xFF222D45), Color(0xFFDFE6F3)),
        SidebarAccent(Color(0xFF4A68AD), Color(0xFF9DB2DE), Color(0xFF222D45), Color(0xFFAFC0E4), Color(0xFF33415F)),
    ),
    // Matte teal.
    AccentColor.Teal to AccentPalette(
        AccentTones(Color(0xFF2F6B73), Color(0xFFFFFFFF), Color(0xFFD6E9EA), Color(0xFF245358)),
        AccentTones(Color(0xFF86C2C8), Color(0xFF0F3337), Color(0xFF183236), Color(0xFFD5EEF0)),
        SidebarAccent(Color(0xFF3A7880), Color(0xFF86C2C8), Color(0xFF183236), Color(0xFFA0D0D5), Color(0xFF284A4F)),
    ),
    // Matte violet.
    AccentColor.Violet to AccentPalette(
        AccentTones(Color(0xFF5B4C93), Color(0xFFFFFFFF), Color(0xFFE4E0F0), Color(0xFF463A75)),
        AccentTones(Color(0xFFB8ADDB), Color(0xFF2A2152), Color(0xFF2A2645), Color(0xFFE8E4F5)),
        SidebarAccent(Color(0xFF6A5AA6), Color(0xFFB8ADDB), Color(0xFF2A2645), Color(0xFFC9C0E5), Color(0xFF3D3763)),
    ),
    // Matte berry.
    AccentColor.Magenta to AccentPalette(
        AccentTones(Color(0xFF944766), Color(0xFFFFFFFF), Color(0xFFF2DFE6), Color(0xFF763650)),
        AccentTones(Color(0xFFE0AFC4), Color(0xFF4A1A2F), Color(0xFF3E2330), Color(0xFFF7E4EC)),
        SidebarAccent(Color(0xFFA0506F), Color(0xFFE0AFC4), Color(0xFF3E2330), Color(0xFFE8C2D2), Color(0xFF5A3446)),
    ),
    // Matte terracotta.
    AccentColor.Orange to AccentPalette(
        AccentTones(Color(0xFF9A4E2B), Color(0xFFFFFFFF), Color(0xFFF3E0D5), Color(0xFF7E4022)),
        AccentTones(Color(0xFFE6B492), Color(0xFF4A2410), Color(0xFF3A2A20), Color(0xFFF8E8DD)),
        SidebarAccent(Color(0xFFA85C36), Color(0xFFE6B492), Color(0xFF3A2A20), Color(0xFFEDC6AA), Color(0xFF553D2E)),
    ),
    // Matte slate.
    AccentColor.Slate to AccentPalette(
        AccentTones(Color(0xFF4F5B6B), Color(0xFFFFFFFF), Color(0xFFE0E4EA), Color(0xFF3B4553)),
        AccentTones(Color(0xFFC3CAD6), Color(0xFF232B38), Color(0xFF28303E), Color(0xFFE6E9EF)),
        SidebarAccent(Color(0xFF5D6A7D), Color(0xFFC3CAD6), Color(0xFF28303E), Color(0xFFD2D8E1), Color(0xFF3A4455)),
    ),
    // Premium: midnight indigo.
    AccentColor.Indigo to AccentPalette(
        AccentTones(Color(0xFF3E4483), Color(0xFFFFFFFF), Color(0xFFE1E2F0), Color(0xFF2F3466)),
        AccentTones(Color(0xFFAEB2E0), Color(0xFF1F2350), Color(0xFF25284A), Color(0xFFE5E6F5)),
        SidebarAccent(Color(0xFF4D54A0), Color(0xFFAEB2E0), Color(0xFF25284A), Color(0xFFC2C5EA), Color(0xFF393D66)),
    ),
    // Premium: grey-green sage.
    AccentColor.Sage to AccentPalette(
        AccentTones(Color(0xFF4A6656), Color(0xFFFFFFFF), Color(0xFFDDE8E1), Color(0xFF37503F)),
        AccentTones(Color(0xFFA7C4B3), Color(0xFF1C3326), Color(0xFF213229), Color(0xFFE2EEE7)),
        SidebarAccent(Color(0xFF557563), Color(0xFFA7C4B3), Color(0xFF213229), Color(0xFFBDD4C6), Color(0xFF324A3D)),
    ),
    // Premium: antique bronze, a muted gold.
    AccentColor.Bronze to AccentPalette(
        AccentTones(Color(0xFF7D5F2A), Color(0xFFFFFFFF), Color(0xFFF0E6D2), Color(0xFF5F4720)),
        AccentTones(Color(0xFFDCC293), Color(0xFF3C2C0E), Color(0xFF352B1A), Color(0xFFF5ECDB)),
        SidebarAccent(Color(0xFF8A6A30), Color(0xFFDCC293), Color(0xFF352B1A), Color(0xFFE6D2AC), Color(0xFF524229)),
    ),
    // Premium: deep wine.
    AccentColor.Wine to AccentPalette(
        AccentTones(Color(0xFF7E3045), Color(0xFFFFFFFF), Color(0xFFF1DDE2), Color(0xFF632536)),
        AccentTones(Color(0xFFDDA9B6), Color(0xFF45141F), Color(0xFF3C2028), Color(0xFFF6E3E8)),
        SidebarAccent(Color(0xFF8E3A51), Color(0xFFDDA9B6), Color(0xFF3C2028), Color(0xFFE7BEC9), Color(0xFF5A3039)),
    ),
    // Premium: rose copper.
    AccentColor.Copper to AccentPalette(
        AccentTones(Color(0xFF935542), Color(0xFFFFFFFF), Color(0xFFF3E1DA), Color(0xFF744234)),
        AccentTones(Color(0xFFE4B4A3), Color(0xFF46201A), Color(0xFF3A2723), Color(0xFFF8E8E2)),
        SidebarAccent(Color(0xFFA05F4B), Color(0xFFE4B4A3), Color(0xFF3A2723), Color(0xFFECC5B8), Color(0xFF553A33)),
    ),
    // Premium: graphite, a near-black neutral.
    AccentColor.Graphite to AccentPalette(
        AccentTones(Color(0xFF3A3F47), Color(0xFFFFFFFF), Color(0xFFE2E4E8), Color(0xFF2B2F35)),
        AccentTones(Color(0xFFC8CCD3), Color(0xFF22262C), Color(0xFF2A2E35), Color(0xFFE8EAED)),
        SidebarAccent(Color(0xFF4A505A), Color(0xFFC8CCD3), Color(0xFF2A2E35), Color(0xFFD6D9DE), Color(0xFF3D424B)),
    ),
)

private val LocalSidebarAccent = staticCompositionLocalOf { AccentPalettes.getValue(AccentColor.Jade).sidebar }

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
    accent: AccentColor = AccentColor.Jade,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val tones = accent.tones(darkTheme)
    // Info highlights and the File transfer tile are the accent's tone; status and other category colours keep their meaning.
    val extended = (if (darkTheme) DarkExtended else LightExtended).copy(
        info = Tone(tones.container, if (darkTheme) tones.primary else tones.onContainer),
        transferTile = Tone(tones.container, tones.primary),
    )
    CompositionLocalProvider(
        LocalHHColors provides extended,
        LocalSidebarAccent provides AccentPalettes.getValue(accent).sidebar,
    ) {
        MaterialTheme(
            colorScheme = base.withAccent(tones),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
