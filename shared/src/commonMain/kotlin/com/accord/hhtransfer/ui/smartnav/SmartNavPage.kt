package com.accord.hhtransfer.ui.smartnav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.smartnav_page_clone
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.resources.smartnav_page_device_management
import com.accord.hhtransfer.resources.smartnav_page_map_generation
import com.accord.hhtransfer.resources.smartnav_page_map_preview
import com.accord.hhtransfer.resources.smartnav_page_map_transfer
import com.accord.hhtransfer.resources.smartnav_page_maps
import com.accord.hhtransfer.resources.smartnav_page_navigation
import com.accord.hhtransfer.resources.smartnav_page_overview
import com.accord.hhtransfer.resources.smartnav_page_tools
import com.accord.hhtransfer.resources.smartnav_page_tracks
import com.accord.hhtransfer.resources.smartnav_page_updates
import org.jetbrains.compose.resources.StringResource

/** Hub and spoke: the overview is the hub, and every task screen has a breadcrumb and a way back to it. */
internal enum class SmartNavPage(val title: StringResource) {
    Overview(Res.string.smartnav_page_overview),
    Clone(Res.string.smartnav_page_clone),
    Maps(Res.string.smartnav_page_maps),
    MapTransfer(Res.string.smartnav_page_map_transfer),
    Credentials(Res.string.smartnav_page_credentials),
    Updates(Res.string.smartnav_page_updates),
    Tools(Res.string.smartnav_page_tools),
    MapPreview(Res.string.smartnav_page_map_preview),
    MapGeneration(Res.string.smartnav_page_map_generation),
    Navigation(Res.string.smartnav_page_navigation),
    Tracks(Res.string.smartnav_page_tracks),
    DeviceManagement(Res.string.smartnav_page_device_management);

    /**
     * The page one level up. Every page opens from the Overview, except Map file transfer, Map preview
     * and Map generation, which open from Maps; so no breadcrumb is deeper than SmartNav › Maps › Map preview.
     */
    val parent: SmartNavPage? get() = when (this) {
        Overview -> null
        MapTransfer, MapPreview, MapGeneration -> Maps
        else -> Overview
    }
}
