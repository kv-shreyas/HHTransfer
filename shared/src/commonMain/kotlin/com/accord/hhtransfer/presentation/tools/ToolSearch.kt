package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolCategory

/**
 * The page's groups with the tools matching [query], in order; a group with none is left out. A tool
 * matches when every word of the query is in its name or its line, case ignored. [textOf] gives a
 * tool's name and line in the shown language, so a search finds what is on screen.
 */
fun toolSections(query: String, textOf: (Tool) -> String): List<ToolSection> {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val shown = Tool.entries.filter { tool ->
        val text = textOf(tool).lowercase()
        words.all { it in text }
    }
    return ToolCategory.entries.mapNotNull { category ->
        shown.filter { it.category == category }.takeIf { it.isNotEmpty() }?.let { ToolSection(category, it) }
    }
}
