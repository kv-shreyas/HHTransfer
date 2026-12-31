package com.accord.hhtransfer.domain.repository

import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.AppSettings
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.CombineEstimate
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.FirmwareOutcome
import com.accord.hhtransfer.domain.model.FirmwareProgress
import com.accord.hhtransfer.domain.model.GenerationEvent
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.InstallOutcome
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MapMetadata
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorPoll
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import com.accord.hhtransfer.domain.model.OsUpdateOutcome
import com.accord.hhtransfer.domain.model.OsUpdateProgress
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.RasterMapRequest
import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeSource
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolStatus
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.VectorMapRequest
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.domain.model.VerificationSheet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ConnectionRepository {
    /** Every device on USB, with its own connection state. */
    val devices: StateFlow<List<UsbDevice>>
    suspend fun connect(deviceId: String): Result<Unit>
    suspend fun disconnect(deviceId: String)
}

// Every device operation names its device, because several can be connected at once.

interface RemoteFileRepository {
    suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>>
    suspend fun createFolder(deviceId: String, path: String): Result<Unit>
    suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit>
    suspend fun delete(deviceId: String, path: String): Result<Unit>
}

/** Pictures of a device's files, made on this computer (the device sends only the file itself). */
interface RemotePreviewRepository {
    /** Whether a picture can be made of a file with this name at all, so nothing is fetched in vain. */
    fun canPreview(fileName: String): Boolean

    /** A picture of [file] at [size], as encoded image bytes. Made once, then kept while the file is unchanged. */
    suspend fun preview(deviceId: String, file: RemoteFile, size: PreviewSize): Result<ByteArray>
}

interface FileTransferRepository {
    suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit>
    /** Cancels whatever transfer is running on [deviceId]. Other devices carry on. */
    fun cancelActive(deviceId: String)
}

interface DeviceCommandRepository {
    /** Sends [value] to the client app on [deviceId] as the ID it should use for this host. */
    suspend fun sendDeviceId(deviceId: String, value: String): Result<Unit>
    suspend fun executeCustomCommand(deviceId: String, commandId: Byte, payload: ByteArray): Result<ByteArray>
}

/** Files on this computer that the SmartNav tools stage before upload. */
interface LocalWorkspaceRepository {
    /** The folders directly inside [root], each with all of its files. */
    suspend fun listFolders(root: String): Result<List<LocalFolder>>
    suspend fun readFolder(path: String): Result<LocalFolder>
    /** Which of [files] already exist under [root], by relative path. */
    suspend fun existing(root: String, files: List<WorkspaceFile>): List<String>
    suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean): Result<Unit>
    /** Writes [contents] to a new temporary file called [fileName] and returns its path. */
    suspend fun writeTemporary(fileName: String, contents: String): Result<String>
    /**
     * Copies the file or folder at [sourcePath] into [directory], creating it if needed.
     * Files with the same name are replaced: this only ever touches the staging workspace.
     */
    suspend fun copyInto(sourcePath: String, directory: String): Result<Unit>
}

/** Opens offline map files on this computer for previewing. */
interface OfflineMapRepository {
    suspend fun open(file: OfflineMapFile): Result<OfflineMap>

    /**
     * Opens a vector map drawn with [style] instead of its own theme. Icons the theme names are looked
     * up next to the map, as SmartNav does, wherever the theme came from.
     */
    suspend fun openStyled(file: OfflineMapFile, style: MapStyle): Result<OfflineMap>
}

/**
 * Finds the outside programs map generation runs (Osmosis and its plug-ins, osmium, GDAL,
 * GraphHopper) on this computer, or where they were chosen, and remembers choices between runs.
 */
interface MapToolsRepository {
    suspend fun check(): List<ToolStatus>

    /**
     * Uses [path] for [tool]. A map-writer or POI-writer plug-in is copied into Osmosis, where Osmosis
     * finds it; a GraphHopper `.yml` becomes the routing configuration instead of the built-in one.
     */
    suspend fun choose(tool: MapTool, path: String): Result<ToolStatus>

    /** Goes back to finding [tool] by itself. */
    suspend fun forget(tool: MapTool)
}

/**
 * Builds maps with the outside tools. Each job is a flow of [GenerationEvent]s ending in
 * [GenerationEvent.Finished]; stopping the collection stops the tools and removes the job's unfinished
 * files. A job that can't be done ends the flow with a [com.accord.hhtransfer.domain.model.HostError].
 * Results go in [workDirectory]'s `map-generation` folder, never straight into the staging folder.
 */
interface MapGenerator {
    fun generateVector(request: VectorMapRequest, workDirectory: String): Flow<GenerationEvent>

    fun generateRaster(request: RasterMapRequest, workDirectory: String): Flow<GenerationEvent>

    /** About how many seconds [request] would take on this computer, or null when it can't be told. */
    suspend fun estimateVector(request: VectorMapRequest, workDirectory: String): Long?

    suspend fun estimateRaster(request: RasterMapRequest, workDirectory: String): Long?
}

/** Reads what a map file says about itself: an MBTiles file's metadata and tiles, a Mapsforge file's header. */
interface MapMetadataReader {
    suspend fun read(file: OfflineMapFile): Result<MapMetadata>
}

/**
 * Joins raster (MBTiles) maps, and vector maps drawn into them, into one raster map. [layers] are top
 * first: where maps overlap at the same zoom, a map that covers (see [CombineLayer.covers]) hides
 * those below it, and a see-through one is mixed with them. A raster tile no other map has is kept as
 * it is. The result has tiles exactly where the raster maps have them: vector maps are drawn there,
 * at the raster maps' zoom levels, never across their whole area.
 */
interface MapCombiner {
    /** One map's area and zoom levels, to show where and when it is drawn. */
    suspend fun describe(file: OfflineMapFile): Result<OfflineMapInfo>

    /** Whether [file] has any tile at [zoom] inside [area]: a zoom level may cover only part of a map. */
    suspend fun hasTiles(file: OfflineMapFile, zoom: Int, area: GeoBounds): Result<Boolean>

    /** The area [file]'s tiles at [zoom] cover, or null when it has none at that level. */
    suspend fun levelArea(file: OfflineMapFile, zoom: Int): Result<GeoBounds?>

    /**
     * The maps drawn as one, at [tileSize] pixels a tile, for previewing before saving; with [crop],
     * only the tiles touching that area, as the save will have them.
     */
    suspend fun open(layers: List<CombineLayer>, tileSize: Int = TileResolution.STANDARD_TILE, crop: GeoBounds? = null): Result<OfflineMap>

    /** How many tiles saving [layers] at [tileSize] (within [crop]) means drawing again, and roughly how long it takes. */
    suspend fun estimate(layers: List<CombineLayer>, tileSize: Int = TileResolution.STANDARD_TILE, crop: GeoBounds? = null): Result<CombineEstimate>

    /**
     * Writes [layers] as one new `<name>.mbtiles`, with the `.json` SmartNav keeps beside it, in the
     * folder of the first map, so the next Clone sends it. An existing file of that name is refused.
     */
    suspend fun save(
        layers: List<CombineLayer>,
        name: String,
        /** Each tile image's width and height. Every tile in the file is this size. */
        tileSize: Int = TileResolution.STANDARD_TILE,
        /** Only the tiles touching this area are saved; null for all of it. Tiles on its edge are kept whole. */
        crop: GeoBounds? = null,
        onProgress: (CombineProgress) -> Unit,
    ): Result<OfflineMapFile>
}

/**
 * Reads and edits vector map themes, and keeps the theme library: themes saved in the work directory
 * under `map-themes/<map name>/`, one of which can be staged next to its map for the handhelds.
 */
interface MapThemeRepository {
    suspend fun read(path: String): Result<ThemeSource>

    /** [xml] with [edits] made in order. */
    suspend fun apply(xml: ByteArray, edits: List<ThemeEdit>): Result<ThemeSource>

    /** The saved themes, by map then name; [stagedMaps] decide which are on the handhelds. */
    suspend fun library(workDirectory: String, stagedMaps: List<OfflineMapFile>): Result<List<SavedTheme>>

    /** Saves [xml] as [name] for [mapName], replacing a saved theme of that name. */
    suspend fun save(workDirectory: String, mapName: String, name: String, xml: ByteArray): Result<SavedTheme>

    suspend fun delete(theme: SavedTheme): Result<Unit>

    /**
     * Stages [theme] as the theme SmartNav draws [map] with (`India_latest.xml` next to
     * `India_latest.map`), so the next Clone sends it. A staged theme that isn't in the library yet is
     * saved there as "Original" first, so it can always be put back.
     */
    suspend fun useOnHandhelds(workDirectory: String, theme: SavedTheme, map: OfflineMapFile): Result<Unit>
}

/** Reads SmartNav track logs (`.atf`) on this computer. */
interface TrackRepository {
    suspend fun read(file: TrackFile): Result<Track>
}

/** Deletes SmartNav track logs on this computer, with anything SmartNav keeps alongside them. */
interface TrackFileRemover {
    /** Deleting a file that is already gone succeeds. */
    suspend fun delete(file: TrackFile): Result<Unit>
}

/**
 * Reads and edits a SmartNav database file (smartnav.db) on this computer. Every change is saved
 * at once, in one transaction, and keeps the file one SmartNav can open.
 */
interface NavigationDataRepository {
    /** The waypoints and routes in [dbPath]. Fails if it is not a SmartNav database HHTransfer knows. */
    suspend fun load(dbPath: String): Result<NavigationData>

    /** Creates an empty SmartNav database at [dbPath]. */
    suspend fun createEmpty(dbPath: String): Result<Unit>

    /** Adds the waypoint, or updates it when it has an id. Routes through it get their distance redone. */
    suspend fun saveWaypoint(dbPath: String, waypoint: Waypoint): Result<Waypoint>

    /** Deletes waypoints, takes them out of their routes, and deletes routes left with fewer than two points. */
    suspend fun deleteWaypoints(dbPath: String, ids: Collection<Long>): Result<Unit>

    /** Adds or updates a route. [stops] placed on the map become new RWP_ waypoints. */
    suspend fun saveRoute(dbPath: String, route: NavRoute, stops: List<RouteStop>): Result<NavRoute>

    suspend fun deleteRoutes(dbPath: String, ids: Collection<Long>): Result<Unit>

    /**
     * Replaces [dbPath] with a checked, compacted copy of [sourcePath], keeping a backup of the old one.
     * [deleteSource] removes the source afterwards, for a temporary download.
     */
    suspend fun importDatabase(sourcePath: String, dbPath: String, deleteSource: Boolean = false): Result<Unit>

    /** A checked, compacted copy of [dbPath] with no side files, ready to send to a device. */
    suspend fun prepareForDevice(dbPath: String): Result<String>

    /**
     * Adds the chosen waypoints and routes of [sourcePath] to [targetPath], leaving the rest of
     * [targetPath] as it is. Items are matched by name, ignoring case: a match is updated, anything
     * else is added. A route brings its waypoints with it.
     */
    suspend fun mergeInto(sourcePath: String, targetPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long>): Result<MergeSummary>
}

/**
 * Asks the HHTransfer app on a device about installed apps, and to install one from an APK
 * already sent to it, with no prompt on the device.
 */
interface AppInstallRepository {
    suspend fun installedApp(deviceId: String, packageName: String): Result<InstalledApp>

    suspend fun install(deviceId: String, apkPath: String, packageName: String): Result<InstallOutcome>
}

/** Asks the HHTransfer app on a device for the handheld's details: versions, serial and battery. */
interface DeviceInfoRepository {
    suspend fun deviceInfo(deviceId: String): Result<DeviceInfo>
}

/** A handheld's battery report: the readings SmartNav's Battery test shows. */
interface BatteryReportRepository {
    suspend fun report(deviceId: String): Result<BatteryReport>
}

/** A handheld's antenna: the Antenna section of SmartNav's Battery test. */
interface AntennaInfoRepository {
    suspend fun antennaInfo(deviceId: String): Result<AntennaInfo>
}

/**
 * A handheld's screen, mirrored live, and touches, pinches, scrolls and button presses played on it. The device stops
 * mirroring by itself once it isn't asked for a while.
 */
interface ScreenMirrorRepository {
    /** Starts mirroring at pictures of at most [maxSize] on their longest side; false if the device wouldn't. */
    suspend fun start(deviceId: String, maxSize: Int): Result<Boolean>

    /** The next picture after the [afterSeq]th, or what's happening instead. */
    suspend fun poll(deviceId: String, afterSeq: Int): Result<MirrorPoll>

    suspend fun stop(deviceId: String): Result<Unit>

    /** One finger at [at]. */
    suspend fun touch(deviceId: String, action: MirrorTouchAction, at: MirrorPoint): Result<Unit>

    /** Two fingers, at [first] and [second]: a pinch to zoom. */
    suspend fun pinch(deviceId: String, action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Result<Unit>

    /** A mouse wheel turned over [at]: [horizontal] notches right, [vertical] notches up (negative the other way). */
    suspend fun scroll(deviceId: String, at: MirrorPoint, horizontal: Float, vertical: Float): Result<Unit>

    suspend fun press(deviceId: String, key: MirrorKey): Result<Unit>
}

/** A handheld's built-in self-test (BIST), as SmartNav's BIST screen runs it. */
interface BistRepository {
    suspend fun runBist(deviceId: String): Result<BistReport>
}

/** A handheld's kiosk mode and USB debugging, and its HHTransfer app's screen, for the Others tool. */
interface DeviceControlsRepository {
    suspend fun controls(deviceId: String): Result<DeviceControls>

    /** Asks the device to turn [control] on or off; gives both controls as the device has them afterwards. */
    suspend fun setControl(deviceId: String, control: DeviceControl, enabled: Boolean): Result<DeviceControls>

    /**
     * Opens the HHTransfer app's screen on the device ([open]), or closes it; false when the device couldn't.
     * The device stays connected either way.
     */
    suspend fun setAppScreen(deviceId: String, open: Boolean): Result<Boolean>
}

/**
 * Asks the HHTransfer app on a device to update the GNSS receiver firmware from a file already
 * sent to it, using SmartNav's own firmware protocol, with no taps on the device.
 */
interface FirmwareUpdateRepository {
    /** [onProgress] is called as the device reports each step and percentage, when its transfer app can. */
    suspend fun updateFirmware(deviceId: String, firmwarePath: String, onProgress: (FirmwareProgress) -> Unit = {}): Result<FirmwareOutcome>
}

/** Keeps the Settings screen's choices between runs. A store that cannot be read gives the defaults. */
interface SettingsRepository {
    fun load(): AppSettings

    fun save(settings: AppSettings)
}

/** Which tools are pinned to the top of the Tools page, kept between runs. */
/** How often each live tool reads its devices, kept between runs. */
interface RefreshRatePreferencesRepository {
    /** [tool]'s chosen refresh rate, or null when it was never changed. */
    fun refreshRate(tool: Tool): RefreshRate?

    fun saveRefreshRate(tool: Tool, rate: RefreshRate)
}

interface VerificationPreferencesRepository {
    /** What Verification was last set to check, or null when it never was. */
    fun plan(): VerificationPlan?

    fun savePlan(plan: VerificationPlan)

    /** The file verification results are added to, or null until one is chosen. */
    fun runningFile(): String?

    fun saveRunningFile(path: String)
}

interface ToolPreferencesRepository {
    /** The pinned tools, or null when they were never changed. */
    fun pinned(): Set<Tool>?

    fun savePinned(tools: Set<Tool>)
}

/**
 * The rest of a smartnav.db: grid zones, IGRS zones and received type 18 messages. Like
 * [NavigationDataRepository], each change is one transaction and only rows are touched.
 */
interface SmartNavExtrasRepository {
    suspend fun loadExtras(dbPath: String): Result<SmartNavExtras>

    /** Adds the zone, or updates it when it has an id. Selecting a zone unselects every other one. */
    suspend fun saveZone(dbPath: String, zone: ProjectionZone): Result<ProjectionZone>

    suspend fun deleteZones(dbPath: String, ids: Collection<Long>): Result<Unit>

    suspend fun saveIgrsZone(dbPath: String, zone: IgrsZone): Result<IgrsZone>

    suspend fun deleteIgrsZones(dbPath: String, ids: Collection<Long>): Result<Unit>

    suspend fun deleteMessages(dbPath: String, textIds: Collection<Long>): Result<Unit>
}

/** Reads small text files on this computer, such as a password file just fetched from a device. */
interface TextFileRepository {
    suspend fun readText(path: String): Result<String>
}

/**
 * Verification results as an Excel workbook on this computer: a sheet of rows, the first the header
 * ([VerificationSheet.HEADER]), each cell [VerificationSheet.isFailed] shown highlighted.
 */
interface VerificationWorkbookRepository {
    /** The rows in the workbook at [path], header first; null when there's no file there. */
    suspend fun read(path: String): Result<List<List<String>>?>

    /** Writes [rows] (header first) to [path], replacing any file there. */
    suspend fun write(path: String, rows: List<List<String>>): Result<Unit>
}

/** Writes text files on this computer, such as a report the person chose where to save. */
interface TextFileWriter {
    /** Writes [text] as UTF-8 to [path], replacing any file there. */
    suspend fun writeText(path: String, text: String): Result<Unit>
}

/** Plain file management on this computer, for browsing and tidying the workspace. */
interface LocalFileRepository {
    /** What is directly inside [directory], folders first. A folder that doesn't exist yet is empty. */
    suspend fun list(directory: String): Result<List<FileEntry>>

    suspend fun createFolder(path: String): Result<Unit>

    suspend fun rename(path: String, newName: String): Result<Unit>

    /** Deletes a file, or a folder with everything in it. */
    suspend fun delete(path: String): Result<Unit>
}

/** Restarts a device through its HHTransfer app (the Others tool, and OS Update on the Go). */
fun interface DeviceRestarter {
    /** Restarts the device; it answers first, then disconnects as it restarts. */
    suspend fun restart(deviceId: String): Result<Unit>
}

/**
 * Asks the HHTransfer app on a device to apply an A/B OS update with Android's update_engine
 * (SmartNav's OsUpdateManager, run by the transfer app), with no taps on the device. [restart] then
 * boots it into the applied update.
 */
interface OsUpdateRepository : DeviceRestarter {
    suspend fun check(deviceId: String): Result<OsUpdateCheck>

    /** Applies the payload already sent to [directory] and follows it; [onProgress] gets each stage and percentage. */
    suspend fun apply(deviceId: String, directory: String, onProgress: (OsUpdateProgress) -> Unit = {}): Result<OsUpdateOutcome>
}
