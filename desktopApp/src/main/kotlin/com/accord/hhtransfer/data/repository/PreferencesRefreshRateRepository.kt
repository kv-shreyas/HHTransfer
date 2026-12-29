package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.repository.RefreshRatePreferencesRepository
import java.util.prefs.Preferences

/** Keeps each live tool's refresh rate in the user's Java preferences, by name, beside the tools' pins. */
class PreferencesRefreshRateRepository(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
) : RefreshRatePreferencesRepository {

    override fun refreshRate(tool: Tool): RefreshRate? {
        val saved = prefs?.let { runCatching { it.get(key(tool), null) }.getOrNull() } ?: return null
        return RefreshRate.entries.firstOrNull { it.name == saved }
    }

    override fun saveRefreshRate(tool: Tool, rate: RefreshRate) {
        val node = prefs ?: return
        runCatching {
            node.put(key(tool), rate.name)
            node.flush()
        }
    }

    private fun key(tool: Tool) = "refreshRate.${tool.name}"

    private companion object {
        const val NODE = "com/accord/hhtransfer/tools"
    }
}
