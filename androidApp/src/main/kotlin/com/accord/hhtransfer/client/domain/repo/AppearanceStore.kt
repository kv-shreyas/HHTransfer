package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Keeps the appearance choices between runs. */
interface AppearanceStore {
    val appearance: StateFlow<Appearance>

    fun setThemeMode(mode: ThemeMode)

    fun setAccent(accent: AccentColor)
}
