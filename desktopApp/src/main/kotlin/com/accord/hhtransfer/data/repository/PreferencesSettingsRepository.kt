package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.AccentColor
import com.accord.hhtransfer.domain.model.AppSettings
import com.accord.hhtransfer.domain.model.ThemeMode
import com.accord.hhtransfer.domain.repository.SettingsRepository
import java.util.prefs.Preferences

/**
 * Keeps the settings in the user's Java preferences, next to the sidebar layout. A value that is
 * missing or no longer known (say, an accent since removed) falls back to its default.
 */
class PreferencesSettingsRepository(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
) : SettingsRepository {

    override fun load(): AppSettings {
        val defaults = AppSettings()
        val node = prefs ?: return defaults
        return runCatching {
            AppSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == node.get(THEME, null) } ?: defaults.themeMode,
                accent = AccentColor.entries.firstOrNull { it.name == node.get(ACCENT, null) } ?: defaults.accent,
                workspacePath = node.get(WORKSPACE, null)?.takeIf { it.isNotBlank() },
                workDirectory = node.get(WORK_DIRECTORY, null)?.takeIf { it.isNotBlank() },
            )
        }.getOrDefault(defaults)
    }

    override fun save(settings: AppSettings) {
        val node = prefs ?: return
        runCatching {
            node.put(THEME, settings.themeMode.name)
            node.put(ACCENT, settings.accent.name)
            settings.workspacePath?.let { node.put(WORKSPACE, it) } ?: node.remove(WORKSPACE)
            settings.workDirectory?.let { node.put(WORK_DIRECTORY, it) } ?: node.remove(WORK_DIRECTORY)
            node.flush()
        }
    }

    private companion object {
        const val NODE = "com/accord/hhtransfer/settings"
        const val THEME = "themeMode"
        const val ACCENT = "accent"
        const val WORKSPACE = "workspacePath"
        const val WORK_DIRECTORY = "workDirectory"
    }
}
