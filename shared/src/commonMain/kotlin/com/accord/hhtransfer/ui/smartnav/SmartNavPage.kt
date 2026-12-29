package com.accord.hhtransfer.ui.smartnav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.smartnav_page_clone
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.resources.smartnav_page_device_management
import com.accord.hhtransfer.resources.smartnav_page_map_combine
import com.accord.hhtransfer.resources.smartnav_page_map_generation
import com.accord.hhtransfer.resources.smartnav_page_maps
import com.accord.hhtransfer.resources.smartnav_page_overview
import com.accord.hhtransfer.resources.smartnav_page_tools
import com.accord.hhtransfer.resources.smartnav_page_tracks
import com.accord.hhtransfer.resources.smartnav_page_updates
import com.accord.hhtransfer.resources.wp_routes
import com.accord.hhtransfer.resources.wp_waypoints
import org.jetbrains.compose.resources.StringResource

/** Hub and spoke: the overview is the hub, and every task screen has a breadcrumb and a way back to it. */
internal enum class SmartNavPage(val title: StringResource) {
    Overview(Res.string.smartnav_page_overview),
    Clone(Res.string.smartnav_page_clone),
    Maps(Res.string.smartnav_page_maps),
    Credentials(Res.string.smartnav_page_credentials),
    Updates(Res.string.smartnav_page_updates),
    Tools(Res.string.smartnav_page_tools),
    MapCombine(Res.string.smartnav_page_map_combine),
    MapGeneration(Res.string.smartnav_page_map_generation),
    Waypoints(Res.string.wp_waypoints),
    Routes(Res.string.wp_routes),
    Tracks(Res.string.smartnav_page_tracks),
    DeviceManagement(Res.string.smartnav_page_device_management);

    /**
     * The page one level up. Every page opens from the Overview. Combine maps and Map generation are
     * tabs of Maps (whose first tab, Map preview, is Maps itself), so they are one level below it.
     */
    val parent: SmartNavPage? get() = when (this) {
        Overview -> null
        MapCombine, MapGeneration -> Maps
        else -> Overview
    }

    /** Waypoints and Routes are two screens over the same navigation data, each its own Overview card. */
    val navigationTab: NavigationTab? get() = when (this) {
        Waypoints -> NavigationTab.Waypoints
        Routes -> NavigationTab.Routes
        else -> null
    }
}
