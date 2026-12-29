package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.repository.ToolPreferencesRepository
import java.util.prefs.Preferences

/**
 * Keeps the pinned tools in the user's Java preferences, by name, next to the settings. A name no
 * longer known (a tool since removed) is left out.
 */
class PreferencesToolPreferencesRepository(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
) : ToolPreferencesRepository {

    override fun pinned(): Set<Tool>? {
        val saved = prefs?.let { runCatching { it.get(PINNED, null) }.getOrNull() } ?: return null
        return saved.split(SEPARATOR).mapNotNull { name -> Tool.entries.firstOrNull { it.name == name } }.toSet()
    }

    override fun savePinned(tools: Set<Tool>) {
        val node = prefs ?: return
        runCatching {
            node.put(PINNED, tools.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name })
            node.flush()
        }
    }

    private companion object {
        const val NODE = "com/accord/hhtransfer/tools"
        const val PINNED = "pinned"
        const val SEPARATOR = ","
    }
}
