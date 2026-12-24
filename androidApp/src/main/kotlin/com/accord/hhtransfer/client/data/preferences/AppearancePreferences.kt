package com.accord.hhtransfer.client.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode
import com.accord.hhtransfer.client.domain.repo.AppearanceStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The appearance choices in their own SharedPreferences file, read once when first injected. */
@Singleton
class AppearancePreferences @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AppearanceStore {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _appearance = MutableStateFlow(
        Appearance(
            themeMode = prefs.getString(KEY_MODE, null)?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.System,
            accent = prefs.getString(KEY_ACCENT, null)?.let { name -> AccentColor.entries.firstOrNull { it.name == name } } ?: AccentColor.Cobalt,
        ),
    )
    override val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        _appearance.update { it.copy(themeMode = mode) }
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    override fun setAccent(accent: AccentColor) {
        _appearance.update { it.copy(accent = accent) }
        prefs.edit().putString(KEY_ACCENT, accent.name).apply()
    }

    private companion object {
        // The same file and keys as before, so saved choices carry over.
        const val PREFS = "appearance"
        const val KEY_MODE = "theme_mode"
        const val KEY_ACCENT = "accent"
    }
}
