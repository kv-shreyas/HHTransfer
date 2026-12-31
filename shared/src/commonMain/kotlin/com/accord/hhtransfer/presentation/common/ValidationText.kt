package com.accord.hhtransfer.presentation.common

import com.accord.hhtransfer.resources.input_device_mirror_not_started
import com.accord.hhtransfer.resources.input_device_app_too_old_mirror
import com.accord.hhtransfer.resources.input_device_app_too_old_bist
import com.accord.hhtransfer.resources.input_device_app_screen_not_changed
import com.accord.hhtransfer.resources.input_device_control_not_changed
import com.accord.hhtransfer.resources.input_device_app_too_old_controls
import com.accord.hhtransfer.resources.input_device_app_too_old_antenna
import com.accord.hhtransfer.resources.input_device_app_too_old_battery
import com.accord.hhtransfer.resources.validation_degrees_range
import com.accord.hhtransfer.resources.validation_crop_north_south
import com.accord.hhtransfer.resources.validation_crop_east_west
import com.accord.hhtransfer.resources.input_track_outside_workspace
import com.accord.hhtransfer.domain.model.MapCoordinateField
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.input_already_in_workspace
import com.accord.hhtransfer.resources.input_combine_no_tiles_area
import com.accord.hhtransfer.resources.input_combine_no_tiles_levels
import com.accord.hhtransfer.resources.input_command_id_reserved
import com.accord.hhtransfer.resources.input_could_not_create
import com.accord.hhtransfer.resources.input_could_not_delete
import com.accord.hhtransfer.resources.input_db_broken_routes
import com.accord.hhtransfer.resources.input_db_damaged
import com.accord.hhtransfer.resources.input_db_unreadable
import com.accord.hhtransfer.resources.input_db_unsupported
import com.accord.hhtransfer.resources.input_db_version_unknown
import com.accord.hhtransfer.resources.input_device_id_blank
import com.accord.hhtransfer.resources.input_file_exists
import com.accord.hhtransfer.resources.input_file_gone
import com.accord.hhtransfer.resources.input_file_in_use
import com.accord.hhtransfer.resources.input_gdal_no_tiles
import com.accord.hhtransfer.resources.input_gdal_program_missing
import com.accord.hhtransfer.resources.input_map_not_staged
import com.accord.hhtransfer.resources.input_mbtiles_no_table
import com.accord.hhtransfer.resources.input_mbtiles_no_tiles
import com.accord.hhtransfer.resources.input_name_unusable
import com.accord.hhtransfer.resources.input_not_a_folder
import com.accord.hhtransfer.resources.input_not_a_theme
import com.accord.hhtransfer.resources.input_not_mapsforge
import com.accord.hhtransfer.resources.input_not_mapsforge_detail
import com.accord.hhtransfer.resources.input_not_mbtiles
import com.accord.hhtransfer.resources.input_os_update_pending_restart
import com.accord.hhtransfer.resources.input_device_app_too_old_os
import com.accord.hhtransfer.resources.input_device_app_too_old_device_info
import com.accord.hhtransfer.resources.input_device_app_too_old_updates
import com.accord.hhtransfer.resources.input_update_folder_not_cleared
import com.accord.hhtransfer.resources.input_no_expected_versions
import com.accord.hhtransfer.resources.input_workbook_unreadable
import com.accord.hhtransfer.resources.input_device_db_fetch_failed
import com.accord.hhtransfer.resources.input_device_db_merge_failed
import com.accord.hhtransfer.resources.input_raster_no_theme
import com.accord.hhtransfer.resources.input_record_gone
import com.accord.hhtransfer.resources.input_route_waypoint_deleted
import com.accord.hhtransfer.resources.input_self_update_no_reconnect
import com.accord.hhtransfer.resources.input_self_update_not_installed
import com.accord.hhtransfer.resources.input_self_update_not_installed_expected
import com.accord.hhtransfer.resources.input_theme_style_unreadable
import com.accord.hhtransfer.resources.input_theme_unreadable
import com.accord.hhtransfer.resources.input_tool_failed
import com.accord.hhtransfer.resources.input_tool_not_started
import com.accord.hhtransfer.resources.input_tool_out_of_memory
import com.accord.hhtransfer.resources.input_tool_told_to_stop
import com.accord.hhtransfer.resources.input_tools_missing
import com.accord.hhtransfer.resources.input_track_no_positions
import com.accord.hhtransfer.resources.input_unreadable
import com.accord.hhtransfer.resources.input_work_directory_not_set
import com.accord.hhtransfer.resources.input_wrong_jar
import com.accord.hhtransfer.resources.validation_altitude
import com.accord.hhtransfer.resources.validation_altitude_optional
import com.accord.hhtransfer.resources.map_field_east
import com.accord.hhtransfer.resources.map_field_north
import com.accord.hhtransfer.resources.map_field_south
import com.accord.hhtransfer.resources.map_field_startlatitude
import com.accord.hhtransfer.resources.map_field_startlongitude
import com.accord.hhtransfer.resources.map_field_west
import com.accord.hhtransfer.resources.validation_combine_no_raster
import com.accord.hhtransfer.resources.validation_combine_too_few
import com.accord.hhtransfer.resources.validation_combined_map_exists
import com.accord.hhtransfer.resources.validation_coordinates_missing
import com.accord.hhtransfer.resources.validation_file_already_here
import com.accord.hhtransfer.resources.validation_file_name_invalid
import com.accord.hhtransfer.resources.validation_latitude_range
import com.accord.hhtransfer.resources.validation_longitude_range
import com.accord.hhtransfer.resources.validation_map_area_inverted
import com.accord.hhtransfer.resources.validation_map_area_range
import com.accord.hhtransfer.resources.validation_map_degrees
import com.accord.hhtransfer.resources.validation_map_max_below_min
import com.accord.hhtransfer.resources.validation_map_max_zoom_range
import com.accord.hhtransfer.resources.validation_map_max_zoom_whole
import com.accord.hhtransfer.resources.validation_map_min_zoom_range
import com.accord.hhtransfer.resources.validation_map_min_zoom_whole
import com.accord.hhtransfer.resources.validation_map_name_blank
import com.accord.hhtransfer.resources.validation_map_no_images
import com.accord.hhtransfer.resources.validation_map_no_osm
import com.accord.hhtransfer.resources.validation_map_quality_range
import com.accord.hhtransfer.resources.validation_map_quality_whole
import com.accord.hhtransfer.resources.validation_map_sources_not_osm
import com.accord.hhtransfer.resources.validation_map_start_zoom_range
import com.accord.hhtransfer.resources.validation_map_start_zoom_whole
import com.accord.hhtransfer.resources.validation_name_blank
import com.accord.hhtransfer.resources.validation_name_taken
import com.accord.hhtransfer.resources.validation_name_too_long
import com.accord.hhtransfer.resources.validation_not_a_number
import com.accord.hhtransfer.resources.validation_route_repeats
import com.accord.hhtransfer.resources.validation_route_too_few
import com.accord.hhtransfer.resources.validation_route_too_many
import com.accord.hhtransfer.resources.validation_theme_folder_name
import com.accord.hhtransfer.resources.validation_theme_name_blank
import com.accord.hhtransfer.resources.validation_theme_name_dot
import com.accord.hhtransfer.resources.validation_theme_name_forbidden
import com.accord.hhtransfer.resources.validation_theme_name_too_long
import com.accord.hhtransfer.resources.validation_zone_bounds_latitude
import com.accord.hhtransfer.resources.validation_zone_bounds_longitude
import com.accord.hhtransfer.resources.validation_zone_central_meridian
import com.accord.hhtransfer.resources.validation_zone_latitude_order
import com.accord.hhtransfer.resources.validation_zone_longitude_order
import com.accord.hhtransfer.resources.validation_zone_origin_latitude
import com.accord.hhtransfer.resources.validation_zone_scaling_factor
import com.accord.hhtransfer.resources.validation_zone_standard_parallels

/** How each domain rule's refusal reads. */
fun ValidationProblem.toUiText(): UiText = when (this) {
    is ValidationProblem.FileGone -> uiText(Res.string.input_file_gone, name)
    is ValidationProblem.FileExists -> uiText(Res.string.input_file_exists, name)
    is ValidationProblem.NotAFolder -> uiText(Res.string.input_not_a_folder, path)
    is ValidationProblem.CouldNotCreate -> uiText(Res.string.input_could_not_create, path)
    is ValidationProblem.CouldNotDelete -> uiText(Res.string.input_could_not_delete, name)
    is ValidationProblem.FileInUse -> uiText(Res.string.input_file_in_use, name)
    is ValidationProblem.NameUnusable -> uiText(Res.string.input_name_unusable, name)
    is ValidationProblem.AlreadyInWorkspace -> uiText(Res.string.input_already_in_workspace, name)
    is ValidationProblem.NotMapsforgeMap -> if (detail == null) uiText(Res.string.input_not_mapsforge, name) else uiText(Res.string.input_not_mapsforge_detail, name, detail)
    is ValidationProblem.NotMbTiles -> uiText(Res.string.input_not_mbtiles, name, detail)
    is ValidationProblem.MbTilesNoTiles -> uiText(Res.string.input_mbtiles_no_tiles, name)
    is ValidationProblem.MbTilesNoTileTable -> uiText(Res.string.input_mbtiles_no_table, name)
    is ValidationProblem.Unreadable -> uiText(Res.string.input_unreadable, name, detail)
    is ValidationProblem.ThemeUnreadable -> uiText(Res.string.input_theme_unreadable, detail)
    ValidationProblem.NotATheme -> uiText(Res.string.input_not_a_theme)
    is ValidationProblem.ThemeStyleUnreadable -> uiText(Res.string.input_theme_style_unreadable, name, detail)
    is ValidationProblem.RasterHasNoTheme -> uiText(Res.string.input_raster_no_theme, name)
    is ValidationProblem.MapNotStaged -> uiText(Res.string.input_map_not_staged, name)
    is ValidationProblem.TrackHasNoPositions -> uiText(Res.string.input_track_no_positions, name)
    is ValidationProblem.RecordGone -> uiText(Res.string.input_record_gone, name)
    ValidationProblem.RouteWaypointDeleted -> uiText(Res.string.input_route_waypoint_deleted)
    is ValidationProblem.DatabaseUnreadable -> uiText(Res.string.input_db_unreadable, name, detail)
    is ValidationProblem.DatabaseUnsupported -> uiText(Res.string.input_db_unsupported, name, version ?: uiText(Res.string.input_db_version_unknown), supported.joinToString(", "))
    is ValidationProblem.DatabaseDamaged -> uiText(Res.string.input_db_damaged, name, detail)
    is ValidationProblem.DatabaseBrokenRoutes -> uiText(Res.string.input_db_broken_routes, name)
    is ValidationProblem.DeviceDatabaseFetchFailed -> uiText(Res.string.input_device_db_fetch_failed, detail)
    is ValidationProblem.DeviceDatabaseMergeFailed -> uiText(Res.string.input_device_db_merge_failed, detail)
    ValidationProblem.WorkDirectoryNotSet -> uiText(Res.string.input_work_directory_not_set)
    is ValidationProblem.CommandIdReserved -> uiText(Res.string.input_command_id_reserved, id)
    ValidationProblem.DeviceIdBlank -> uiText(Res.string.input_device_id_blank)
    ValidationProblem.OsUpdatePendingRestart -> uiText(Res.string.input_os_update_pending_restart)
    ValidationProblem.DeviceAppTooOldForOsUpdate -> uiText(Res.string.input_device_app_too_old_os)
    ValidationProblem.DeviceAppTooOldForUpdates -> uiText(Res.string.input_device_app_too_old_updates)
    is ValidationProblem.UpdateFolderNotCleared -> uiText(Res.string.input_update_folder_not_cleared, left, folder)
    ValidationProblem.NoExpectedVersions -> uiText(Res.string.input_no_expected_versions)
    is ValidationProblem.WorkbookUnreadable -> uiText(Res.string.input_workbook_unreadable, name)
    ValidationProblem.DeviceAppTooOldForDeviceInfo -> uiText(Res.string.input_device_app_too_old_device_info)
    ValidationProblem.DeviceAppTooOldForBatteryReport -> uiText(Res.string.input_device_app_too_old_battery)
    ValidationProblem.DeviceAppTooOldForAntenna -> uiText(Res.string.input_device_app_too_old_antenna)
    ValidationProblem.DeviceAppTooOldForBist -> uiText(Res.string.input_device_app_too_old_bist)
    ValidationProblem.DeviceAppTooOldForMirror -> uiText(Res.string.input_device_app_too_old_mirror)
    ValidationProblem.DeviceMirrorNotStarted -> uiText(Res.string.input_device_mirror_not_started)
    ValidationProblem.DeviceAppTooOldForControls -> uiText(Res.string.input_device_app_too_old_controls)
    ValidationProblem.DeviceControlNotChanged -> uiText(Res.string.input_device_control_not_changed)
    ValidationProblem.DeviceAppScreenNotChanged -> uiText(Res.string.input_device_app_screen_not_changed)
    ValidationProblem.SelfUpdateNoReconnect -> uiText(Res.string.input_self_update_no_reconnect)
    is ValidationProblem.SelfUpdateNotInstalled -> if (expectedName == null) uiText(Res.string.input_self_update_not_installed, versionName, versionCode) else uiText(Res.string.input_self_update_not_installed_expected, versionName, versionCode, expectedName, expectedCode ?: "")
    ValidationProblem.CombineNoTilesInArea -> uiText(Res.string.input_combine_no_tiles_area)
    ValidationProblem.CombineNoTilesAtLevels -> uiText(Res.string.input_combine_no_tiles_levels)
    is ValidationProblem.ToolFailed -> when (exitCode) {
        137, 9 -> uiText(Res.string.input_tool_out_of_memory, step.toUiText(), program)
        143, 15 -> uiText(Res.string.input_tool_told_to_stop, step.toUiText(), program, exitCode)
        else -> uiText(Res.string.input_tool_failed, step.toUiText(), program, exitCode)
    }
    is ValidationProblem.ToolsMissing -> uiText(Res.string.input_tools_missing, UiText.Joined(tools.map { uiText(it.labelRes) }, ", "))
    is ValidationProblem.ToolNotStarted -> uiText(Res.string.input_tool_not_started, program, detail)
    ValidationProblem.GdalNoTiles -> uiText(Res.string.input_gdal_no_tiles)
    is ValidationProblem.GdalProgramMissing -> uiText(Res.string.input_gdal_program_missing, program)
    is ValidationProblem.WrongJar -> uiText(Res.string.input_wrong_jar, artifact)
    ValidationProblem.NameBlank -> uiText(Res.string.validation_name_blank)
    is ValidationProblem.NameTooLong -> uiText(Res.string.validation_name_too_long, max)
    is ValidationProblem.NameTaken -> uiText(Res.string.validation_name_taken, name)
    ValidationProblem.ThemeNameBlank -> uiText(Res.string.validation_theme_name_blank)
    is ValidationProblem.ThemeNameTooLong -> uiText(Res.string.validation_theme_name_too_long, max)
    ValidationProblem.ThemeNameForbiddenCharacters -> uiText(Res.string.validation_theme_name_forbidden)
    ValidationProblem.ThemeNameStartsWithDot -> uiText(Res.string.validation_theme_name_dot)
    is ValidationProblem.ThemeFolderName -> uiText(Res.string.validation_theme_folder_name, mapName, problem.toUiText())
    ValidationProblem.CoordinatesMissing -> uiText(Res.string.validation_coordinates_missing)
    ValidationProblem.LatitudeOutOfRange -> uiText(Res.string.validation_latitude_range)
    ValidationProblem.LongitudeOutOfRange -> uiText(Res.string.validation_longitude_range)
    is ValidationProblem.AltitudeNotNumber -> uiText(if (optional) Res.string.validation_altitude_optional else Res.string.validation_altitude)
    is ValidationProblem.RouteTooFewPoints -> uiText(Res.string.validation_route_too_few, min)
    is ValidationProblem.RouteTooManyPoints -> uiText(Res.string.validation_route_too_many, max)
    ValidationProblem.RouteRepeatsWaypoint -> uiText(Res.string.validation_route_repeats)
    ValidationProblem.ZoneOriginLatitude -> uiText(Res.string.validation_zone_origin_latitude)
    ValidationProblem.ZoneCentralMeridian -> uiText(Res.string.validation_zone_central_meridian)
    ValidationProblem.ZoneStandardParallels -> uiText(Res.string.validation_zone_standard_parallels)
    ValidationProblem.ZoneScalingFactor -> uiText(Res.string.validation_zone_scaling_factor)
    ValidationProblem.ZoneBoundsLatitude -> uiText(Res.string.validation_zone_bounds_latitude)
    ValidationProblem.ZoneBoundsLongitude -> uiText(Res.string.validation_zone_bounds_longitude)
    ValidationProblem.ZoneLatitudeOrder -> uiText(Res.string.validation_zone_latitude_order)
    ValidationProblem.ZoneLongitudeOrder -> uiText(Res.string.validation_zone_longitude_order)
    ValidationProblem.NotANumber -> uiText(Res.string.validation_not_a_number)
    ValidationProblem.CombineTooFewMaps -> uiText(Res.string.validation_combine_too_few)
    ValidationProblem.CombineNoRaster -> uiText(Res.string.validation_combine_no_raster)
    is ValidationProblem.CombinedMapExists -> uiText(Res.string.validation_combined_map_exists, fileName)
    ValidationProblem.MapNameBlank -> uiText(Res.string.validation_map_name_blank)
    ValidationProblem.MapNoOsmSources -> uiText(Res.string.validation_map_no_osm)
    ValidationProblem.MapSourcesNotOsm -> uiText(Res.string.validation_map_sources_not_osm)
    ValidationProblem.MapAreaInverted -> uiText(Res.string.validation_map_area_inverted)
    ValidationProblem.MapAreaOutOfRange -> uiText(Res.string.validation_map_area_range)
    ValidationProblem.MapStartZoomOutOfRange -> uiText(Res.string.validation_map_start_zoom_range)
    ValidationProblem.MapStartZoomNotWhole -> uiText(Res.string.validation_map_start_zoom_whole)
    is ValidationProblem.MapDegreesNotNumber -> uiText(Res.string.validation_map_degrees, uiText(field.labelRes))
    ValidationProblem.MapNoImages -> uiText(Res.string.validation_map_no_images)
    ValidationProblem.MapMinZoomOutOfRange -> uiText(Res.string.validation_map_min_zoom_range)
    ValidationProblem.MapMaxZoomOutOfRange -> uiText(Res.string.validation_map_max_zoom_range)
    ValidationProblem.MapMaxZoomBelowMin -> uiText(Res.string.validation_map_max_below_min)
    ValidationProblem.MapMinZoomNotWhole -> uiText(Res.string.validation_map_min_zoom_whole)
    ValidationProblem.MapMaxZoomNotWhole -> uiText(Res.string.validation_map_max_zoom_whole)
    ValidationProblem.MapQualityOutOfRange -> uiText(Res.string.validation_map_quality_range)
    ValidationProblem.MapQualityNotWhole -> uiText(Res.string.validation_map_quality_whole)
    ValidationProblem.FileNameInvalid -> uiText(Res.string.validation_file_name_invalid)
    is ValidationProblem.FileAlreadyHere -> uiText(Res.string.validation_file_already_here, name)
    is ValidationProblem.DegreesOutOfRange -> uiText(Res.string.validation_degrees_range, uiText(field.labelRes), limit)
    ValidationProblem.CropNorthBelowSouth -> uiText(Res.string.validation_crop_north_south)
    ValidationProblem.CropEastBelowWest -> uiText(Res.string.validation_crop_east_west)
    is ValidationProblem.TrackOutsideWorkspace -> uiText(Res.string.input_track_outside_workspace, name)
}

private val MapCoordinateField.labelRes
    get() = when (this) {
        MapCoordinateField.South -> Res.string.map_field_south
        MapCoordinateField.West -> Res.string.map_field_west
        MapCoordinateField.North -> Res.string.map_field_north
        MapCoordinateField.East -> Res.string.map_field_east
        MapCoordinateField.StartLatitude -> Res.string.map_field_startlatitude
        MapCoordinateField.StartLongitude -> Res.string.map_field_startlongitude
    }
