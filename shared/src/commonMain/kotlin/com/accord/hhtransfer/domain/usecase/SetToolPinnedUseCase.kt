package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.repository.ToolPreferencesRepository

/** Pins [tool] (or takes its pin away), saves the pins, and returns them. */
class SetToolPinnedUseCase(private val repository: ToolPreferencesRepository) {
    operator fun invoke(current: Set<Tool>, tool: Tool, pinned: Boolean): Set<Tool> {
        val next = if (pinned) current + tool else current - tool
        if (next != current) repository.savePinned(next)
        return next
    }
}
