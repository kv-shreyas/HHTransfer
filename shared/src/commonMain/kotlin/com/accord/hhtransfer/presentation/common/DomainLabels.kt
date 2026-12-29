package com.accord.hhtransfer.presentation.common

import com.accord.hhtransfer.resources.package_app
import com.accord.hhtransfer.resources.package_app_description
import com.accord.hhtransfer.resources.package_firmware
import com.accord.hhtransfer.resources.package_firmware_description
import com.accord.hhtransfer.resources.package_os
import com.accord.hhtransfer.resources.package_os_description
import com.accord.hhtransfer.resources.theme_category_boundaries
import com.accord.hhtransfer.resources.theme_category_buildings
import com.accord.hhtransfer.resources.theme_category_land
import com.accord.hhtransfer.resources.theme_category_other
import com.accord.hhtransfer.resources.theme_category_paths
import com.accord.hhtransfer.resources.theme_category_places
import com.accord.hhtransfer.resources.theme_category_poi
import com.accord.hhtransfer.resources.theme_category_railways
import com.accord.hhtransfer.resources.theme_category_roads
import com.accord.hhtransfer.resources.theme_category_water
import com.accord.hhtransfer.resources.theme_kind_area
import com.accord.hhtransfer.resources.theme_kind_dot
import com.accord.hhtransfer.resources.theme_kind_label
import com.accord.hhtransfer.resources.theme_kind_line
import com.accord.hhtransfer.resources.theme_kind_path_label
import com.accord.hhtransfer.resources.theme_prop_colour
import com.accord.hhtransfer.resources.theme_prop_fill
import com.accord.hhtransfer.resources.theme_prop_halo
import com.accord.hhtransfer.resources.theme_prop_halo_width
import com.accord.hhtransfer.resources.theme_prop_outline
import com.accord.hhtransfer.resources.theme_prop_outline_width
import com.accord.hhtransfer.resources.theme_prop_size
import com.accord.hhtransfer.resources.theme_prop_text
import com.accord.hhtransfer.resources.theme_prop_text_size
import com.accord.hhtransfer.resources.theme_prop_width
import com.accord.hhtransfer.resources.waypoint_category_building
import com.accord.hhtransfer.resources.waypoint_category_civic
import com.accord.hhtransfer.resources.waypoint_category_education
import com.accord.hhtransfer.resources.waypoint_category_emergency
import com.accord.hhtransfer.resources.waypoint_category_food
import com.accord.hhtransfer.resources.waypoint_category_others
import com.accord.hhtransfer.resources.waypoint_category_sports
import com.accord.hhtransfer.resources.waypoint_category_worship
import com.accord.hhtransfer.domain.model.ThemeStyleKind
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.resources.tool_problem_choose_graphhopper
import com.accord.hhtransfer.resources.tool_problem_gdal_companions
import com.accord.hhtransfer.resources.tool_problem_plugin_plain_jar
import com.accord.hhtransfer.resources.tool_problem_plugin_duplicates
import com.accord.hhtransfer.resources.tool_problem_plugin_not_installed
import com.accord.hhtransfer.resources.tool_problem_not_unzipped_osmosis
import com.accord.hhtransfer.resources.tool_problem_not_executable
import com.accord.hhtransfer.resources.tool_problem_windows_launcher
import com.accord.hhtransfer.resources.tool_problem_file_gone
import com.accord.hhtransfer.resources.tool_problem_java_too_old
import com.accord.hhtransfer.resources.tool_problem_did_not_start
import com.accord.hhtransfer.resources.tool_problem_not_found
import com.accord.hhtransfer.resources.accent_graphite
import com.accord.hhtransfer.resources.accent_jade
import com.accord.hhtransfer.resources.accent_copper
import com.accord.hhtransfer.resources.accent_wine
import com.accord.hhtransfer.resources.accent_bronze
import com.accord.hhtransfer.resources.accent_sage
import com.accord.hhtransfer.resources.accent_indigo
import com.accord.hhtransfer.resources.accent_slate
import com.accord.hhtransfer.resources.accent_orange
import com.accord.hhtransfer.resources.accent_magenta
import com.accord.hhtransfer.resources.accent_violet
import com.accord.hhtransfer.resources.accent_teal
import com.accord.hhtransfer.resources.accent_cobalt
import com.accord.hhtransfer.resources.theme_mode_dark
import com.accord.hhtransfer.resources.theme_mode_light
import com.accord.hhtransfer.resources.theme_mode_system
import com.accord.hhtransfer.resources.vector_fill_vector_area
import com.accord.hhtransfer.resources.vector_fill_raster_area
import com.accord.hhtransfer.resources.vector_fill_none
import com.accord.hhtransfer.resources.tile_format_jpeg
import com.accord.hhtransfer.resources.tile_format_png
import com.accord.hhtransfer.resources.map_kind_raster
import com.accord.hhtransfer.resources.map_kind_vector
import com.accord.hhtransfer.resources.map_tool_graphhopper
import com.accord.hhtransfer.resources.map_tool_gdal
import com.accord.hhtransfer.resources.map_tool_osmium
import com.accord.hhtransfer.resources.map_tool_poi_writer
import com.accord.hhtransfer.resources.map_tool_map_writer
import com.accord.hhtransfer.resources.map_tool_osmosis
import com.accord.hhtransfer.resources.map_tool_java
import com.accord.hhtransfer.domain.model.ToolProblem
import com.accord.hhtransfer.domain.model.AccentColor
import com.accord.hhtransfer.domain.model.ThemeMode
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.resources.map_step_add_theme
import com.accord.hhtransfer.resources.map_step_build_routing
import com.accord.hhtransfer.resources.map_step_write_search
import com.accord.hhtransfer.resources.map_step_write_map
import com.accord.hhtransfer.resources.map_step_roads
import com.accord.hhtransfer.resources.map_step_leave_out
import com.accord.hhtransfer.resources.map_step_cut
import com.accord.hhtransfer.resources.map_step_merge
import com.accord.hhtransfer.resources.map_step_write_json
import com.accord.hhtransfer.resources.map_step_lower_levels
import com.accord.hhtransfer.resources.map_step_tiles
import com.accord.hhtransfer.resources.map_step_join
import com.accord.hhtransfer.resources.map_step_resample
import com.accord.hhtransfer.domain.model.MapStep
import com.accord.hhtransfer.resources.flash_step_failed
import com.accord.hhtransfer.resources.flash_step_success
import com.accord.hhtransfer.resources.flash_step_completing
import com.accord.hhtransfer.resources.flash_step_transferring_data
import com.accord.hhtransfer.resources.flash_step_sending_crc
import com.accord.hhtransfer.resources.flash_step_requesting_crc
import com.accord.hhtransfer.resources.flash_step_entering_swug_mode
import com.accord.hhtransfer.resources.flash_step_requesting_upgrade
import com.accord.hhtransfer.resources.flash_step_factory_loading
import com.accord.hhtransfer.resources.flash_step_factory_connecting
import com.accord.hhtransfer.resources.flash_step_initializing
import com.accord.hhtransfer.resources.flash_step_validating_file
import com.accord.hhtransfer.resources.flash_step_preparing
import com.accord.hhtransfer.resources.flash_step_idle
import com.accord.hhtransfer.resources.flash_os_starting
import com.accord.hhtransfer.resources.flash_os_restarting
import com.accord.hhtransfer.domain.model.FlashStage
import com.accord.hhtransfer.resources.tile_resolution_high
import com.accord.hhtransfer.resources.tile_resolution_standard
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.credential_kmm
import com.accord.hhtransfer.resources.credential_maintenance
import com.accord.hhtransfer.resources.credential_password
import com.accord.hhtransfer.resources.credential_security_id
import com.accord.hhtransfer.resources.log_dev
import com.accord.hhtransfer.resources.log_gnss
import com.accord.hhtransfer.resources.merge_nothing_changed
import com.accord.hhtransfer.resources.merge_routes_added
import com.accord.hhtransfer.resources.merge_routes_updated
import com.accord.hhtransfer.resources.merge_waypoints_added
import com.accord.hhtransfer.resources.merge_waypoints_updated
import com.accord.hhtransfer.resources.role_developer
import com.accord.hhtransfer.resources.role_user
import org.jetbrains.compose.resources.StringResource

/** What each role is called on screen. */
val UserRole.labelRes: StringResource
    get() = when (this) {
        UserRole.User -> Res.string.role_user
        UserRole.Developer -> Res.string.role_developer
    }

/** What each SmartNav password file is called on screen. */
val SmartNavCredential.labelRes: StringResource
    get() = when (this) {
        SmartNavCredential.Password -> Res.string.credential_password
        SmartNavCredential.Maintenance -> Res.string.credential_maintenance
        SmartNavCredential.Kmm -> Res.string.credential_kmm
        SmartNavCredential.SecurityId -> Res.string.credential_security_id
    }

/** What each SmartNav log folder is called on screen. */
val SmartNavLog.titleRes: StringResource
    get() = when (this) {
        SmartNavLog.Dev -> Res.string.log_dev
        SmartNavLog.Gnss -> Res.string.log_gnss
    }

/** "2 waypoints added, 1 route updated", or "nothing changed". */
fun MergeSummary.toUiText(): UiText {
    val parts = listOfNotNull(
        waypointsAdded.takeIf { it > 0 }?.let { uiPlural(Res.plurals.merge_waypoints_added, it) },
        waypointsUpdated.takeIf { it > 0 }?.let { uiPlural(Res.plurals.merge_waypoints_updated, it) },
        routesAdded.takeIf { it > 0 }?.let { uiPlural(Res.plurals.merge_routes_added, it) },
        routesUpdated.takeIf { it > 0 }?.let { uiPlural(Res.plurals.merge_routes_updated, it) },
    )
    return if (parts.isEmpty()) uiText(Res.string.merge_nothing_changed) else UiText.Joined(parts, ", ")
}

/** What each map-making tool is called on screen. */
val MapTool.labelRes: StringResource
    get() = when (this) {
        MapTool.Java -> Res.string.map_tool_java
        MapTool.Osmosis -> Res.string.map_tool_osmosis
        MapTool.MapWriter -> Res.string.map_tool_map_writer
        MapTool.PoiWriter -> Res.string.map_tool_poi_writer
        MapTool.Osmium -> Res.string.map_tool_osmium
        MapTool.Gdal -> Res.string.map_tool_gdal
        MapTool.GraphHopper -> Res.string.map_tool_graphhopper
    }

/** What each kind of offline map is called on screen. */
val OfflineMapKind.labelRes: StringResource
    get() = when (this) {
        OfflineMapKind.Vector -> Res.string.map_kind_vector
        OfflineMapKind.Raster -> Res.string.map_kind_raster
    }

/** What each raster tile format is called on screen. */
val RasterTileFormat.labelRes: StringResource
    get() = when (this) {
        RasterTileFormat.Png -> Res.string.tile_format_png
        RasterTileFormat.Jpeg -> Res.string.tile_format_jpeg
    }

/** What each way of filling levels is called on screen. */
val VectorFill.labelRes: StringResource
    get() = when (this) {
        VectorFill.None -> Res.string.vector_fill_none
        VectorFill.RasterArea -> Res.string.vector_fill_raster_area
        VectorFill.VectorArea -> Res.string.vector_fill_vector_area
    }

/** What each colour mode is called on screen. */
val ThemeMode.labelRes: StringResource
    get() = when (this) {
        ThemeMode.System -> Res.string.theme_mode_system
        ThemeMode.Light -> Res.string.theme_mode_light
        ThemeMode.Dark -> Res.string.theme_mode_dark
    }

/** What each accent colour is called on screen. */
val AccentColor.labelRes: StringResource
    get() = when (this) {
        AccentColor.Jade -> Res.string.accent_jade
        AccentColor.Cobalt -> Res.string.accent_cobalt
        AccentColor.Teal -> Res.string.accent_teal
        AccentColor.Violet -> Res.string.accent_violet
        AccentColor.Magenta -> Res.string.accent_magenta
        AccentColor.Orange -> Res.string.accent_orange
        AccentColor.Slate -> Res.string.accent_slate
        AccentColor.Indigo -> Res.string.accent_indigo
        AccentColor.Sage -> Res.string.accent_sage
        AccentColor.Bronze -> Res.string.accent_bronze
        AccentColor.Wine -> Res.string.accent_wine
        AccentColor.Copper -> Res.string.accent_copper
        AccentColor.Graphite -> Res.string.accent_graphite
    }

/** Why a tool can't be used yet, worded for the tools screen. */
fun ToolProblem.toUiText(): UiText = when (this) {
    ToolProblem.NotFound -> uiText(Res.string.tool_problem_not_found)
    ToolProblem.DidNotStart -> uiText(Res.string.tool_problem_did_not_start)
    is ToolProblem.JavaTooOld -> uiText(Res.string.tool_problem_java_too_old, version)
    is ToolProblem.FileGone -> uiText(Res.string.tool_problem_file_gone, name)
    ToolProblem.WindowsLauncher -> uiText(Res.string.tool_problem_windows_launcher)
    is ToolProblem.NotExecutable -> uiText(Res.string.tool_problem_not_executable, path)
    ToolProblem.NotUnzippedOsmosis -> uiText(Res.string.tool_problem_not_unzipped_osmosis)
    is ToolProblem.PluginNotInstalled -> uiText(Res.string.tool_problem_plugin_not_installed, folder)
    is ToolProblem.PluginDuplicates -> uiText(Res.string.tool_problem_plugin_duplicates, names.size, names.joinToString())
    ToolProblem.PluginPlainJar -> uiText(Res.string.tool_problem_plugin_plain_jar)
    is ToolProblem.GdalCompanionsMissing -> uiText(Res.string.tool_problem_gdal_companions, programs.joinToString())
    ToolProblem.ChooseGraphHopperJar -> uiText(Res.string.tool_problem_choose_graphhopper)
}

/** What each tile resolution is called on screen. */
val TileResolution.labelRes: StringResource
    get() = when (this) {
        TileResolution.Standard -> Res.string.tile_resolution_standard
        TileResolution.High -> Res.string.tile_resolution_high
    }

/** How a flashing step reads on screen. A firmware step this app doesn't know yet reads as its code in words. */
fun FlashStage.toUiText(): UiText = when (this) {
    is FlashStage.Firmware -> FIRMWARE_STEPS[step]?.let { uiText(it) }
        ?: step.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }.asUiText()
    FlashStage.OsStarting -> uiText(Res.string.flash_os_starting)
    FlashStage.OsRestarting -> uiText(Res.string.flash_os_restarting)
    is FlashStage.Device -> text.asUiText()
}

private val FIRMWARE_STEPS: Map<String, StringResource> = mapOf(
    "IDLE" to Res.string.flash_step_idle,
    "PREPARING" to Res.string.flash_step_preparing,
    "VALIDATING_FILE" to Res.string.flash_step_validating_file,
    "INITIALIZING" to Res.string.flash_step_initializing,
    "FACTORY_CONNECTING" to Res.string.flash_step_factory_connecting,
    "FACTORY_LOADING" to Res.string.flash_step_factory_loading,
    "REQUESTING_UPGRADE" to Res.string.flash_step_requesting_upgrade,
    "ENTERING_SWUG_MODE" to Res.string.flash_step_entering_swug_mode,
    "REQUESTING_CRC" to Res.string.flash_step_requesting_crc,
    "SENDING_CRC" to Res.string.flash_step_sending_crc,
    "TRANSFERRING_DATA" to Res.string.flash_step_transferring_data,
    "COMPLETING" to Res.string.flash_step_completing,
    "SUCCESS" to Res.string.flash_step_success,
    "FAILED" to Res.string.flash_step_failed,
)

/** What each stage of making a map is called on screen. */
fun MapStep.toUiText(): UiText = when (this) {
    MapStep.Join -> uiText(Res.string.map_step_join)
    MapStep.Tiles -> uiText(Res.string.map_step_tiles)
    MapStep.LowerLevels -> uiText(Res.string.map_step_lower_levels)
    MapStep.WriteJson -> uiText(Res.string.map_step_write_json)
    MapStep.Merge -> uiText(Res.string.map_step_merge)
    MapStep.Cut -> uiText(Res.string.map_step_cut)
    MapStep.LeaveOut -> uiText(Res.string.map_step_leave_out)
    MapStep.Roads -> uiText(Res.string.map_step_roads)
    MapStep.WriteMap -> uiText(Res.string.map_step_write_map)
    MapStep.WriteSearch -> uiText(Res.string.map_step_write_search)
    MapStep.BuildRouting -> uiText(Res.string.map_step_build_routing)
    MapStep.AddTheme -> uiText(Res.string.map_step_add_theme)
    is MapStep.Resample -> uiText(Res.string.map_step_resample, zoom)
}

/** What each kind of theme style is called on screen. */
val ThemeStyleKind.labelRes: StringResource
    get() = when (this) {
        ThemeStyleKind.Area -> Res.string.theme_kind_area
        ThemeStyleKind.Line -> Res.string.theme_kind_line
        ThemeStyleKind.Circle -> Res.string.theme_kind_dot
        ThemeStyleKind.Caption -> Res.string.theme_kind_label
        ThemeStyleKind.PathText -> Res.string.theme_kind_path_label
    }

/** What [property] means for this kind of style: a label's stroke is its halo, a line's stroke is the line. */
fun ThemeStyleKind.labelResOf(property: ThemeProperty): StringResource = when (property) {
    ThemeProperty.Fill -> if (isText) Res.string.theme_prop_text else Res.string.theme_prop_fill
    ThemeProperty.Stroke -> when {
        isText -> Res.string.theme_prop_halo
        this == ThemeStyleKind.Line -> Res.string.theme_prop_colour
        else -> Res.string.theme_prop_outline
    }
    ThemeProperty.StrokeWidth -> when {
        isText -> Res.string.theme_prop_halo_width
        this == ThemeStyleKind.Line -> Res.string.theme_prop_width
        else -> Res.string.theme_prop_outline_width
    }
    ThemeProperty.FontSize -> Res.string.theme_prop_text_size
    ThemeProperty.Radius -> Res.string.theme_prop_size
}

/** What each group of theme features is called on screen. */
val ThemeCategory.labelRes: StringResource
    get() = when (this) {
        ThemeCategory.Roads -> Res.string.theme_category_roads
        ThemeCategory.Paths -> Res.string.theme_category_paths
        ThemeCategory.Railways -> Res.string.theme_category_railways
        ThemeCategory.Water -> Res.string.theme_category_water
        ThemeCategory.Land -> Res.string.theme_category_land
        ThemeCategory.Buildings -> Res.string.theme_category_buildings
        ThemeCategory.Boundaries -> Res.string.theme_category_boundaries
        ThemeCategory.Places -> Res.string.theme_category_places
        ThemeCategory.PointsOfInterest -> Res.string.theme_category_poi
        ThemeCategory.Other -> Res.string.theme_category_other
    }

/** What each SmartNav waypoint category is called on screen. */
val WaypointCategory.labelRes: StringResource
    get() = when (this) {
        WaypointCategory.Building -> Res.string.waypoint_category_building
        WaypointCategory.Civic -> Res.string.waypoint_category_civic
        WaypointCategory.Education -> Res.string.waypoint_category_education
        WaypointCategory.Emergency -> Res.string.waypoint_category_emergency
        WaypointCategory.Food -> Res.string.waypoint_category_food
        WaypointCategory.Sports -> Res.string.waypoint_category_sports
        WaypointCategory.Others -> Res.string.waypoint_category_others
        WaypointCategory.Worship -> Res.string.waypoint_category_worship
    }

/** What each SmartNav update package is called on screen. */
val SmartNavPackage.labelRes: StringResource
    get() = when (this) {
        SmartNavPackage.App -> Res.string.package_app
        SmartNavPackage.Os -> Res.string.package_os
        SmartNavPackage.Firmware -> Res.string.package_firmware
    }

/** One line on what each SmartNav update package holds. */
val SmartNavPackage.descriptionRes: StringResource
    get() = when (this) {
        SmartNavPackage.App -> Res.string.package_app_description
        SmartNavPackage.Os -> Res.string.package_os_description
        SmartNavPackage.Firmware -> Res.string.package_firmware_description
    }

/** What each kind of SmartNav map folder is called on screen. */
val MapType.labelRes: StringResource
    get() = when (this) {
        MapType.Vector -> Res.string.map_kind_vector
        MapType.Raster -> Res.string.map_kind_raster
    }
