package com.accord.hhtransfer.ui.dock

/** Which window edge the sidebar is docked to. */
enum class DockSide { Left, Right }

/** Where the sidebar rail is docked. Kept between runs. */
data class SidebarLayout(val side: DockSide = DockSide.Left) {

    fun movedToOtherSide(): SidebarLayout = copy(side = if (side == DockSide.Left) DockSide.Right else DockSide.Left)

    /** As stored: the side's name. */
    fun encode(): String = side.name

    companion object {
        const val RAIL_WIDTH_DP = 88f

        /**
         * Reads [encode]'s form. Older versions stored `side;collapsed;width`; only the side is still read
         * from that. Anything unreadable gives the default layout.
         */
        fun decode(stored: String?): SidebarLayout {
            val side = stored?.substringBefore(';')?.let { name -> DockSide.entries.firstOrNull { it.name == name } }
            return side?.let { SidebarLayout(it) } ?: SidebarLayout()
        }
    }
}

/** Keeps the sidebar layout between runs. */
internal expect object SidebarLayoutStore {
    fun load(): SidebarLayout
    fun save(layout: SidebarLayout)
}
