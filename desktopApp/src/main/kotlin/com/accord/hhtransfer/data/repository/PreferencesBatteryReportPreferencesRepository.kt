package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.BatteryRefreshRate
import com.accord.hhtransfer.domain.repository.BatteryReportPreferencesRepository
import java.util.prefs.Preferences

/** Keeps the Battery report's refresh rate in the user's Java preferences, by name, beside the tools' pins. */
class PreferencesBatteryReportPreferencesRepository(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
) : BatteryReportPreferencesRepository {

    override fun refreshRate(): BatteryRefreshRate? {
        val saved = prefs?.let { runCatching { it.get(REFRESH_RATE, null) }.getOrNull() } ?: return null
        return BatteryRefreshRate.entries.firstOrNull { it.name == saved }
    }

    override fun saveRefreshRate(rate: BatteryRefreshRate) {
        val node = prefs ?: return
        runCatching {
            node.put(REFRESH_RATE, rate.name)
            node.flush()
        }
    }

    private companion object {
        const val NODE = "com/accord/hhtransfer/tools/battery"
        const val REFRESH_RATE = "refreshRate"
    }
}
