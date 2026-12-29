package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.usecase.LoadPinnedToolsUseCase
import com.accord.hhtransfer.domain.usecase.SetToolPinnedUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The Tools page: the search, the pins (kept between runs), and which tool is open. */
class ToolsViewModel(
    loadPinned: LoadPinnedToolsUseCase,
    private val setPinned: SetToolPinnedUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ToolsUiState(pinned = loadPinned()))
    val state: StateFlow<ToolsUiState> = _state.asStateFlow()

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun togglePin(tool: Tool) = _state.update { it.copy(pinned = setPinned(it.pinned, tool, tool !in it.pinned)) }

    /** Opens [tool] in place of the list; one not built yet stays shut. */
    fun open(tool: Tool) {
        if (tool.isAvailable) _state.update { it.copy(open = tool) }
    }

    /** Back to the list. */
    fun close() = _state.update { it.copy(open = null) }

    /** Leaving the page: the next visit starts at the list with an empty search. */
    fun leave() = _state.update { it.copy(query = "", open = null) }
}
