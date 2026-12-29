package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.repository.ToolPreferencesRepository

/** The tools pinned to the top of the Tools page: as last saved, or [Tool.DEFAULT_PINNED] before any change. */
class LoadPinnedToolsUseCase(private val repository: ToolPreferencesRepository) {
    operator fun invoke(): Set<Tool> = repository.pinned() ?: Tool.DEFAULT_PINNED
}
