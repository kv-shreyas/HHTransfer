package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.repository.RefreshRatePreferencesRepository

/** How often [Tool] reads each device: as last chosen for it, or [RefreshRate.DEFAULT]. */
class LoadRefreshRateUseCase(private val preferences: RefreshRatePreferencesRepository) {
    operator fun invoke(tool: Tool): RefreshRate = preferences.refreshRate(tool) ?: RefreshRate.DEFAULT
}

class SaveRefreshRateUseCase(private val preferences: RefreshRatePreferencesRepository) {
    operator fun invoke(tool: Tool, rate: RefreshRate) = preferences.saveRefreshRate(tool, rate)
}
