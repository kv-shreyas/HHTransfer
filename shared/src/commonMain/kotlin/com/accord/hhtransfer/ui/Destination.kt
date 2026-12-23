package com.accord.hhtransfer.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.app_nav_commands
import com.accord.hhtransfer.resources.app_nav_files
import com.accord.hhtransfer.resources.app_nav_settings
import com.accord.hhtransfer.resources.app_nav_smartnav
import com.accord.hhtransfer.resources.app_nav_transfers
import com.accord.hhtransfer.ui.auth.canUse
import org.jetbrains.compose.resources.StringResource

/**
 * The pages of the app. A page with a [feature] is only shown to roles that may use it (see
 * [availableDestinations]); the others are always shown.
 */
internal enum class Destination(val title: StringResource, val icon: ImageVector, val feature: Feature? = null) {
    Files(Res.string.app_nav_files, Icons.Outlined.FolderOpen, Feature.FileExplorer),
    SmartNav(Res.string.app_nav_smartnav, Icons.Outlined.Explore),

    Transfers(Res.string.app_nav_transfers, Icons.Outlined.SwapVert),
    //Commands(Res.string.app_nav_commands, Icons.Outlined.Terminal),
    Settings(Res.string.app_nav_settings, Icons.Outlined.Settings),
}

/** The pages the signed-in role may use, in order. */
@Composable
internal fun availableDestinations(): List<Destination> =
    Destination.entries.filter { it.feature == null || canUse(it.feature) }
