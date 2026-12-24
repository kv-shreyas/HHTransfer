package com.accord.hhtransfer.client.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode
import com.accord.hhtransfer.client.domain.usecase.ObserveAppearanceUseCase
import com.accord.hhtransfer.client.domain.usecase.SetAccentUseCase
import com.accord.hhtransfer.client.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** The theme and accent the app draws with, and the Settings controls that change them. */
@HiltViewModel
class AppearanceViewModel @Inject constructor(
    observeAppearance: ObserveAppearanceUseCase,
    private val setThemeModeUseCase: SetThemeModeUseCase,
    private val setAccentUseCase: SetAccentUseCase,
) : ViewModel() {
    val appearance: StateFlow<Appearance> = observeAppearance()

    fun setThemeMode(mode: ThemeMode) = setThemeModeUseCase(mode)

    fun setAccent(accent: AccentColor) = setAccentUseCase(accent)
}
