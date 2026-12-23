package com.accord.hhtransfer.ui.dock

import java.util.prefs.Preferences

internal actual object SidebarLayoutStore {
    private const val KEY = "sidebarLayout"
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node("com/accord/hhtransfer/ui") }.getOrNull()

    actual fun load(): SidebarLayout = SidebarLayout.decode(runCatching { prefs?.get(KEY, null) }.getOrNull())

    actual fun save(layout: SidebarLayout) {
        runCatching { prefs?.put(KEY, layout.encode()) }
    }
}
