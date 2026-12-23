package com.accord.hhtransfer.client.presentation.theme

import androidx.annotation.StringRes
import com.accord.hhtransfer.client.R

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
