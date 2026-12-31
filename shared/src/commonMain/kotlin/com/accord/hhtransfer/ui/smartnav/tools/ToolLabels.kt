package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.material.icons.automirrored.outlined.ScreenShare
import com.accord.hhtransfer.resources.tl_mirror_hint
import com.accord.hhtransfer.resources.tl_mirror
import androidx.compose.material.icons.outlined.HealthAndSafety
import com.accord.hhtransfer.resources.tl_bist_hint
import com.accord.hhtransfer.resources.tl_bist
import androidx.compose.material.icons.outlined.Tune
import com.accord.hhtransfer.resources.tl_others_hint
import com.accord.hhtransfer.resources.tl_others
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import com.accord.hhtransfer.resources.tl_antenna_hint
import com.accord.hhtransfer.resources.tl_antenna
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.BatteryStd
// import androidx.compose.material.icons.outlined.Calculate
// import androidx.compose.material.icons.outlined.FormatShapes
// import androidx.compose.material.icons.outlined.GpsFixed
// import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.VerifiedUser
// import androidx.compose.material.icons.outlined.Schedule
// import androidx.compose.material.icons.outlined.Straighten
// import androidx.compose.material.icons.outlined.Tag
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolCategory
import com.accord.hhtransfer.resources.Res
// import com.accord.hhtransfer.resources.tl_area
// import com.accord.hhtransfer.resources.tl_area_hint
import com.accord.hhtransfer.resources.tl_battery
import com.accord.hhtransfer.resources.tl_battery_hint
// import com.accord.hhtransfer.resources.tl_calculator
// import com.accord.hhtransfer.resources.tl_calculator_hint
// import com.accord.hhtransfer.resources.tl_cat_calculators
// import com.accord.hhtransfer.resources.tl_cat_calculators_hint
import com.accord.hhtransfer.resources.tl_cat_device
import com.accord.hhtransfer.resources.tl_cat_device_hint
// import com.accord.hhtransfer.resources.tl_cat_files
// import com.accord.hhtransfer.resources.tl_cat_files_hint
// import com.accord.hhtransfer.resources.tl_checksum
// import com.accord.hhtransfer.resources.tl_checksum_hint
// import com.accord.hhtransfer.resources.tl_coordinates
// import com.accord.hhtransfer.resources.tl_coordinates_hint
// import com.accord.hhtransfer.resources.tl_distance
// import com.accord.hhtransfer.resources.tl_distance_hint
// import com.accord.hhtransfer.resources.tl_grid_zone
// import com.accord.hhtransfer.resources.tl_grid_zone_hint
import com.accord.hhtransfer.resources.tl_logs
import com.accord.hhtransfer.resources.tl_logs_hint
import com.accord.hhtransfer.resources.tl_screenshot
import com.accord.hhtransfer.resources.tl_screenshot_hint
import com.accord.hhtransfer.resources.tl_verification
import com.accord.hhtransfer.resources.tl_verification_hint
// import com.accord.hhtransfer.resources.tl_time
// import com.accord.hhtransfer.resources.tl_time_hint
import org.jetbrains.compose.resources.StringResource

/** A tool's name on its tile, its chip and its own page. */
internal val Tool.nameRes: StringResource
    get() = when (this) {
        Tool.Logs -> Res.string.tl_logs
        Tool.Screenshot -> Res.string.tl_screenshot
        Tool.ScreenMirror -> Res.string.tl_mirror
        Tool.BatteryReport -> Res.string.tl_battery
        Tool.AntennaInfo -> Res.string.tl_antenna
        Tool.Others -> Res.string.tl_others
        Tool.Bist -> Res.string.tl_bist
        Tool.Verification -> Res.string.tl_verification
        // Tool.CoordinateConverter -> Res.string.tl_coordinates
        // Tool.DistanceBearing -> Res.string.tl_distance
        // Tool.Calculator -> Res.string.tl_calculator
        // Tool.Area -> Res.string.tl_area
        // Tool.GridZoneFinder -> Res.string.tl_grid_zone
        // Tool.TimeUtc -> Res.string.tl_time
        // Tool.FileChecksum -> Res.string.tl_checksum
    }

/** What a tool does, in a line. */
internal val Tool.hintRes: StringResource
    get() = when (this) {
        Tool.Logs -> Res.string.tl_logs_hint
        Tool.Screenshot -> Res.string.tl_screenshot_hint
        Tool.ScreenMirror -> Res.string.tl_mirror_hint
        Tool.BatteryReport -> Res.string.tl_battery_hint
        Tool.AntennaInfo -> Res.string.tl_antenna_hint
        Tool.Others -> Res.string.tl_others_hint
        Tool.Bist -> Res.string.tl_bist_hint
        Tool.Verification -> Res.string.tl_verification_hint
        // Tool.CoordinateConverter -> Res.string.tl_coordinates_hint
        // Tool.DistanceBearing -> Res.string.tl_distance_hint
        // Tool.Calculator -> Res.string.tl_calculator_hint
        // Tool.Area -> Res.string.tl_area_hint
        // Tool.GridZoneFinder -> Res.string.tl_grid_zone_hint
        // Tool.TimeUtc -> Res.string.tl_time_hint
        // Tool.FileChecksum -> Res.string.tl_checksum_hint
    }

internal val Tool.icon: ImageVector
    get() = when (this) {
        Tool.Logs -> Icons.AutoMirrored.Outlined.Article
        Tool.Screenshot -> Icons.Outlined.PhotoCamera
        Tool.ScreenMirror -> Icons.AutoMirrored.Outlined.ScreenShare
        Tool.BatteryReport -> Icons.Outlined.BatteryStd
        Tool.AntennaInfo -> Icons.Outlined.SettingsInputAntenna
        Tool.Others -> Icons.Outlined.Tune
        Tool.Bist -> Icons.Outlined.HealthAndSafety
        Tool.Verification -> Icons.Outlined.VerifiedUser
        // Tool.CoordinateConverter -> Icons.Outlined.GpsFixed
        // Tool.DistanceBearing -> Icons.Outlined.Straighten
        // Tool.Calculator -> Icons.Outlined.Calculate
        // Tool.Area -> Icons.Outlined.FormatShapes
        // Tool.GridZoneFinder -> Icons.Outlined.GridOn
        // Tool.TimeUtc -> Icons.Outlined.Schedule
        // Tool.FileChecksum -> Icons.Outlined.Tag
    }

internal val ToolCategory.titleRes: StringResource
    get() = when (this) {
        ToolCategory.Device -> Res.string.tl_cat_device
        // ToolCategory.Calculators -> Res.string.tl_cat_calculators
        // ToolCategory.Files -> Res.string.tl_cat_files
    }

/** Where a group's tools work, beside its title. */
internal val ToolCategory.hintRes: StringResource
    get() = when (this) {
        ToolCategory.Device -> Res.string.tl_cat_device_hint
        // ToolCategory.Calculators -> Res.string.tl_cat_calculators_hint
        // ToolCategory.Files -> Res.string.tl_cat_files_hint
    }
