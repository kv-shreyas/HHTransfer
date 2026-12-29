package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolCategory

/** One group of the Tools page with the tools it shows. */
data class ToolSection(val category: ToolCategory, val tools: List<Tool>)
