package com.accord.hhtransfer.domain.model

/**
 * Why an input can't be used. The domain rules say which rule failed; the UI words it
 * (see `presentation.common.toUiText`). The data layer throws one as [HostError.Invalid].
 */
sealed interface ValidationProblem {
    // Waypoint, route and zone names
    data object NameBlank : ValidationProblem
    data class NameTooLong(val max: Int) : ValidationProblem
    data class NameTaken(val name: String) : ValidationProblem

    // Theme and map file names
    data object ThemeNameBlank : ValidationProblem
    data class ThemeNameTooLong(val max: Int) : ValidationProblem
    data object ThemeNameForbiddenCharacters : ValidationProblem
    data object ThemeNameStartsWithDot : ValidationProblem
    /** [mapName] can't be used as the folder its themes are kept in, because of [problem]. */
    data class ThemeFolderName(val mapName: String, val problem: ValidationProblem) : ValidationProblem

    // Coordinates
    data object CoordinatesMissing : ValidationProblem
    data object LatitudeOutOfRange : ValidationProblem
    data object LongitudeOutOfRange : ValidationProblem
    /** The altitude isn't a number; [optional] when it may be left at 0. */
    data class AltitudeNotNumber(val optional: Boolean) : ValidationProblem

    // Routes
    data class RouteTooFewPoints(val min: Int) : ValidationProblem
    data class RouteTooManyPoints(val max: Int) : ValidationProblem
    data object RouteRepeatsWaypoint : ValidationProblem

    // Zones
    data object ZoneOriginLatitude : ValidationProblem
    data object ZoneCentralMeridian : ValidationProblem
    data object ZoneStandardParallels : ValidationProblem
    data object ZoneScalingFactor : ValidationProblem
    data object ZoneBoundsLatitude : ValidationProblem
    data object ZoneBoundsLongitude : ValidationProblem
    data object ZoneLatitudeOrder : ValidationProblem
    data object ZoneLongitudeOrder : ValidationProblem
    /** A form field that should hold a number doesn't. */
    data object NotANumber : ValidationProblem

    // Combining raster maps
    data object CombineTooFewMaps : ValidationProblem
    data object CombineNoRaster : ValidationProblem
    data class CombinedMapExists(val fileName: String) : ValidationProblem

    // Making maps
    data object MapNameBlank : ValidationProblem
    data object MapNoOsmSources : ValidationProblem
    data object MapSourcesNotOsm : ValidationProblem
    data object MapAreaInverted : ValidationProblem
    data object MapAreaOutOfRange : ValidationProblem
    data object MapStartZoomOutOfRange : ValidationProblem
    data object MapStartZoomNotWhole : ValidationProblem
    data class MapDegreesNotNumber(val field: MapCoordinateField) : ValidationProblem
    data object MapNoImages : ValidationProblem
    data object MapMinZoomOutOfRange : ValidationProblem
    data object MapMaxZoomOutOfRange : ValidationProblem
    data object MapMaxZoomBelowMin : ValidationProblem
    data object MapMinZoomNotWhole : ValidationProblem
    data object MapMaxZoomNotWhole : ValidationProblem
    data object MapQualityOutOfRange : ValidationProblem
    data object MapQualityNotWhole : ValidationProblem
    /** A typed coordinate is outside -[limit]..[limit] degrees. */
    data class DegreesOutOfRange(val field: MapCoordinateField, val limit: Int) : ValidationProblem
    data object CropNorthBelowSouth : ValidationProblem
    data object CropEastBelowWest : ValidationProblem

    // Files, maps and databases the data layer can't use
    data class FileGone(val name: String) : ValidationProblem
    data class FileExists(val name: String) : ValidationProblem
    data class NotAFolder(val path: String) : ValidationProblem
    data class CouldNotCreate(val path: String) : ValidationProblem
    data class CouldNotDelete(val name: String) : ValidationProblem
    data class FileInUse(val name: String) : ValidationProblem
    data class NameUnusable(val name: String) : ValidationProblem
    data class AlreadyInWorkspace(val name: String) : ValidationProblem
    data class NotMapsforgeMap(val name: String, val detail: String? = null) : ValidationProblem
    data class NotMbTiles(val name: String, val detail: String) : ValidationProblem
    data class MbTilesNoTiles(val name: String) : ValidationProblem
    data class MbTilesNoTileTable(val name: String) : ValidationProblem
    /** A track log outside the workspace's tracks folder, which is never deleted. */
    data class TrackOutsideWorkspace(val name: String) : ValidationProblem
    data class Unreadable(val name: String, val detail: String) : ValidationProblem
    data class ThemeUnreadable(val detail: String) : ValidationProblem
    data object NotATheme : ValidationProblem
    data class ThemeStyleUnreadable(val name: String, val detail: String) : ValidationProblem
    data class RasterHasNoTheme(val name: String) : ValidationProblem
    data class MapNotStaged(val name: String) : ValidationProblem
    data class TrackHasNoPositions(val name: String) : ValidationProblem
    data class RecordGone(val name: String) : ValidationProblem
    data object RouteWaypointDeleted : ValidationProblem
    data class DatabaseUnreadable(val name: String, val detail: String) : ValidationProblem
    data class DatabaseUnsupported(val name: String, val version: Int?, val supported: List<Int>) : ValidationProblem
    data class DatabaseDamaged(val name: String, val detail: String) : ValidationProblem
    data class DatabaseBrokenRoutes(val name: String) : ValidationProblem
    data class DeviceDatabaseFetchFailed(val detail: String) : ValidationProblem
    data class DeviceDatabaseMergeFailed(val detail: String) : ValidationProblem
    data object WorkDirectoryNotSet : ValidationProblem
    data class CommandIdReserved(val id: Int) : ValidationProblem
    data object DeviceIdBlank : ValidationProblem
    data object OsUpdatePendingRestart : ValidationProblem
    data object DeviceAppTooOldForOsUpdate : ValidationProblem
    data object DeviceAppTooOldForUpdates : ValidationProblem

    /** Clearing [folder] on the device before an update left [left] item(s) there, so the update didn't start. */
    data class UpdateFolderNotCleared(val folder: String, val left: Int) : ValidationProblem

    /** Verification was asked to check devices with no version given and BIST off: nothing to check. */
    data object NoExpectedVersions : ValidationProblem

    /** The running verification file [name] is there but isn't an Excel workbook that can be read, so it was left as it is. */
    data class WorkbookUnreadable(val name: String) : ValidationProblem
    data object DeviceAppTooOldForDeviceInfo : ValidationProblem
    data object DeviceAppTooOldForBatteryReport : ValidationProblem
    data object DeviceAppTooOldForAntenna : ValidationProblem
    data object DeviceAppTooOldForBist : ValidationProblem
    data object DeviceAppTooOldForMirror : ValidationProblem

    /** The device answered, but wouldn't mirror its screen. */
    data object DeviceMirrorNotStarted : ValidationProblem
    data object DeviceAppTooOldForControls : ValidationProblem

    /** The device answered, but kiosk mode or USB debugging didn't change. */
    data object DeviceControlNotChanged : ValidationProblem

    /** The device answered, but didn't open or close the HHTransfer app's screen. */
    data object DeviceAppScreenNotChanged : ValidationProblem
    data object SelfUpdateNoReconnect : ValidationProblem
    data class SelfUpdateNotInstalled(val versionName: String, val versionCode: Long, val expectedName: String?, val expectedCode: Long?) : ValidationProblem
    data object CombineNoTilesInArea : ValidationProblem
    data object CombineNoTilesAtLevels : ValidationProblem
    data class ToolFailed(val step: MapStep, val program: String, val exitCode: Int) : ValidationProblem
    data class ToolsMissing(val tools: List<MapTool>) : ValidationProblem
    data class ToolNotStarted(val program: String, val detail: String) : ValidationProblem
    data object GdalNoTiles : ValidationProblem
    data class GdalProgramMissing(val program: String) : ValidationProblem
    data class WrongJar(val artifact: String) : ValidationProblem

    // Files on the device or this computer
    data object FileNameInvalid : ValidationProblem
    data class FileAlreadyHere(val name: String) : ValidationProblem
}

/** The coordinate fields of a map-making form. */
enum class MapCoordinateField { South, West, North, East, StartLatitude, StartLongitude }
