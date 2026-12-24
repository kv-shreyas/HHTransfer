package com.accord.hhtransfer.client.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.accord.hhtransfer.client.domain.model.AccentColor
import com.accord.hhtransfer.client.domain.model.Appearance
import com.accord.hhtransfer.client.domain.model.ThemeMode
import com.accord.hhtransfer.client.domain.repo.AppearanceStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** The theme and accent the app draws with, and the Settings controls that change them. */
@HiltViewModel
class AppearanceViewModel @Inject constructor(private val store: AppearanceStore) : ViewModel() {
    val appearance: StateFlow<Appearance> = store.appearance

    fun setThemeMode(mode: ThemeMode) = store.setThemeMode(mode)

    fun setAccent(accent: AccentColor) = store.setAccent(accent)
}
