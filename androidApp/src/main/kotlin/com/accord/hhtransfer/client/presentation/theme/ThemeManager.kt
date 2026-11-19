package com.accord.hhtransfer.client.presentation.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The appearance choices on the Settings screen, kept between runs. */
object ThemeManager {
    private const val PREFS = "appearance"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_ACCENT = "accent"

    private var prefs: SharedPreferences? = null

    var themeMode by mutableStateOf(ThemeMode.System)
        private set
    var accent by mutableStateOf(AccentColor.Cobalt)
        private set

    /** Loads the saved choices. Call once, before the first composition. */
    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        themeMode = p.getString(KEY_MODE, null)?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.System
        accent = p.getString(KEY_ACCENT, null)?.let { name -> AccentColor.entries.firstOrNull { it.name == name } } ?: AccentColor.Cobalt
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString(KEY_MODE, mode.name)?.apply()
    }

    fun updateAccent(color: AccentColor) {
        accent = color
        prefs?.edit()?.putString(KEY_ACCENT, color.name)?.apply()
    }

    /** Whether the app draws dark right now, following the system when [themeMode] says so. */
    @Composable
    fun isDark(): Boolean = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
}
