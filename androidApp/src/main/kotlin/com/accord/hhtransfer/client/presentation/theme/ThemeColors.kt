package com.accord.hhtransfer.client.presentation.theme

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
    val transferTile: Tone,
    val updatesTile: Tone,
    val logsTile: Tone,
)

@Immutable
internal data class AccentTones(val primary: Color, val onPrimary: Color, val container: Color, val onContainer: Color)

/** The accent on the ink header, the same in light and dark mode. */
@Immutable
internal data class InkAccent(val logo: Color, val activeIcon: Color)

internal data class AccentPalette(val light: AccentTones, val dark: AccentTones, val ink: InkAccent)
