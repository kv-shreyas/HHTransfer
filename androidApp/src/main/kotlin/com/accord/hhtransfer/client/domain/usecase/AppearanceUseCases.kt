package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode
import com.accord.hhtransfer.client.domain.repo.AppearanceStore
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** The appearance choices as they are now, and as they change. */
class ObserveAppearanceUseCase @Inject constructor(private val store: AppearanceStore) {
    operator fun invoke(): StateFlow<Appearance> = store.appearance
}

/** Light, dark, or following the system; kept between runs. */
class SetThemeModeUseCase @Inject constructor(private val store: AppearanceStore) {
    operator fun invoke(mode: ThemeMode) = store.setThemeMode(mode)
}

/** The accent colour; kept between runs. */
class SetAccentUseCase @Inject constructor(private val store: AppearanceStore) {
    operator fun invoke(accent: AccentColor) = store.setAccent(accent)
}
