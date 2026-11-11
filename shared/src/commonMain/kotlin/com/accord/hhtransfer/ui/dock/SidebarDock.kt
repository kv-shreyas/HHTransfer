package com.accord.hhtransfer.ui.dock

import androidx.compose.ui.Modifier

/** Which window edge the sidebar is docked to. */
enum class DockSide { Left, Right }

/**
 * Where the sidebar is docked, whether it is collapsed to its icon rail, and how wide it is when
 * expanded. Kept between runs.
 */
data class SidebarLayout(
    val side: DockSide = DockSide.Left,
    val collapsed: Boolean = false,
    val widthDp: Float = DEFAULT_WIDTH_DP,
) {
    /** The layout after dragging the sidebar's inner edge by [dragDp] (positive = to the right). */
    fun resizedBy(dragDp: Float): SidebarLayout {
        // Docked left, the inner edge is the right one, so dragging right widens; docked right, the opposite.
        val delta = if (side == DockSide.Left) dragDp else -dragDp
        return copy(widthDp = (widthDp + delta).coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP))
    }

    fun movedToOtherSide(): SidebarLayout = copy(side = if (side == DockSide.Left) DockSide.Right else DockSide.Left)

    fun toggledCollapsed(): SidebarLayout = copy(collapsed = !collapsed)

    /** As stored: `side;collapsed;width`. */
    fun encode(): String = "${side.name};$collapsed;$widthDp"

    companion object {
        const val DEFAULT_WIDTH_DP = 248f
        const val MIN_WIDTH_DP = 208f
        const val MAX_WIDTH_DP = 420f
        const val RAIL_WIDTH_DP = 64f

        /** Reads [encode]'s form; anything unreadable gives the default layout. */
        fun decode(stored: String?): SidebarLayout {
            val parts = stored?.split(';') ?: return SidebarLayout()
            if (parts.size != 3) return SidebarLayout()
            val side = DockSide.entries.firstOrNull { it.name == parts[0] } ?: return SidebarLayout()
            val collapsed = parts[1].toBooleanStrictOrNull() ?: return SidebarLayout()
            val width = parts[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: return SidebarLayout()
            return SidebarLayout(side, collapsed, width.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP))
        }
    }
}

/** Keeps the sidebar layout between runs. */
internal expect object SidebarLayoutStore {
    fun load(): SidebarLayout
    fun save(layout: SidebarLayout)
}

/** Shows the left-right resize cursor over the sidebar's drag edge. */
internal expect fun Modifier.horizontalResizeCursor(): Modifier
