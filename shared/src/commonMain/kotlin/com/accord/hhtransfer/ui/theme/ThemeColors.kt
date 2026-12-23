package com.accord.hhtransfer.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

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

/** The four colours an accent sets: [primary] and what sits on it, and its pale [container] pair. */
@Immutable
internal data class AccentTones(val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color)

/**
 * The accent on the ink sidebar, the same in light and dark mode. [logo] sits behind white icons
 * and badge numbers, so it stays dark enough for white text.
 */
@Immutable
internal data class SidebarAccent(val logo: Color, val activeIcon: Color, val activeItem: Color, val link: Color, val selectedBorder: Color)

internal data class AccentPalette(val light: AccentTones, val dark: AccentTones, val sidebar: SidebarAccent)
