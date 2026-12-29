package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.Tool

data class ToolsUiState(
    /** What is typed in "Find a tool". */
    val query: String = "",
    val pinned: Set<Tool> = emptySet(),
    /** The tool shown in place of the list, or null for the list. */
    val open: Tool? = null,
) {
    /** The pinned tools in the page's order. */
    val pinnedInOrder: List<Tool> get() = Tool.entries.filter { it in pinned }
}
