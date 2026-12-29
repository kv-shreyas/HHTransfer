package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.maps_maps
import com.accord.hhtransfer.resources.maps_pages
import com.accord.hhtransfer.resources.smartnav_page_map_combine
import com.accord.hhtransfer.resources.smartnav_page_map_generation
import com.accord.hhtransfer.resources.smartnav_page_map_preview
import com.accord.hhtransfer.ui.smartnav.SmartNavPage
import com.accord.hhtransfer.ui.smartnav.common.BandTab
import com.accord.hhtransfer.ui.smartnav.common.BandTabs
import com.accord.hhtransfer.ui.smartnav.common.SmartNavBand
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The three Maps pages, as the band's tabs show them. */
private enum class MapsTab(val page: SmartNavPage, val icon: ImageVector, val title: StringResource) {
    Preview(SmartNavPage.Maps, MapsIcons.Preview, Res.string.smartnav_page_map_preview),
    Combine(SmartNavPage.MapCombine, MapsIcons.Combine, Res.string.smartnav_page_map_combine),
    Generation(SmartNavPage.MapGeneration, MapsIcons.Generate, Res.string.smartnav_page_map_generation),
}

/**
 * The dark band on every Maps page: SmartNav / Maps, the staging folder and the three pages' tabs on
 * the left; on the right what the page is about ([summary]) and the target devices.
 */
@Composable
internal fun MapsBand(
    current: SmartNavPage,
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    onTab: (SmartNavPage) -> Unit,
    onOpenOverview: () -> Unit,
    onOpenSettings: () -> Unit,
    summary: @Composable () -> Unit,
) {
    SmartNavBand(
        stringResource(Res.string.maps_maps), state, viewModel, onOpenOverview, onOpenSettings,
        tabs = {
            BandTabs(
                MapsTab.entries.map { BandTab(it.page, it.icon, stringResource(it.title)) },
                selected = current,
                label = stringResource(Res.string.maps_pages),
                onSelect = onTab,
            )
        },
        summary = summary,
    )
}
