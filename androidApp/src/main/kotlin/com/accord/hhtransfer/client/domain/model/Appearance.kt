package com.accord.hhtransfer.client.domain.model

/** How the app picks light or dark, as on the desktop's Settings screen. */
enum class ThemeMode { System, Light, Dark }

/** The app's accent colour: buttons, links, selection and focus. Same choices as the desktop. */
enum class AccentColor {
    // The design's own green, and the default, as on the desktop.
    Jade,
    Cobalt, Teal, Violet, Magenta, Orange, Slate,
}

/** The appearance choices on the Settings screen. */
data class Appearance(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.Jade,
)
