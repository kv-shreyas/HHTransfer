package com.accord.hhtransfer.client.presentation.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode

/** The name shown for each theme mode on the Settings screen. */
@get:StringRes
val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.System -> R.string.theme_mode_system
        ThemeMode.Light -> R.string.theme_mode_light
        ThemeMode.Dark -> R.string.theme_mode_dark
    }

/** The name shown for each accent colour on the Settings screen. */
@get:StringRes
val AccentColor.labelRes: Int
    get() = when (this) {
        AccentColor.Jade -> R.string.accent_jade
        AccentColor.Cobalt -> R.string.accent_cobalt
        AccentColor.Teal -> R.string.accent_teal
        AccentColor.Violet -> R.string.accent_violet
        AccentColor.Magenta -> R.string.accent_magenta
        AccentColor.Orange -> R.string.accent_orange
        AccentColor.Slate -> R.string.accent_slate
    }

/** Whether the app draws dark right now, following the system when the theme mode says so. */
@Composable
fun Appearance.isDark(): Boolean = when (themeMode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}
