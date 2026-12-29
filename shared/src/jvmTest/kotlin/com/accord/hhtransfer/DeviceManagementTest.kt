package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository
import com.accord.hhtransfer.domain.usecase.FetchDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.PushNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.SaveDeviceDatabaseUseCase
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.FileConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.FileEditor
import com.accord.hhtransfer.presentation.devicemanagement.RecordEditor
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_work_directory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Databases by path, in memory: enough of SQLite's behaviour for the screen's logic. */
private class MemoryDatabases : NavigationDataRepository, SmartNavExtrasRepository {
    val waypoints = mutableMapOf<String, MutableList<Waypoint>>()
    val zones = mutableMapOf<String, MutableList<ProjectionZone>>()
    private var nextId = 100L

    fun put(path: String, vararg names: String) {
        waypoints[path] = names.map { Waypoint(nextId++, it, 1.0, 2.0) }.toMutableList()
        zones[path] = mutableListOf()
    }

    private fun missing(path: String) = Result.failure<Nothing>(HostError.NoDatabase(path))

    override suspend fun load(dbPath: String): Result<NavigationData> =
        waypoints[dbPath]?.let { Result.success(NavigationData(it.toList(), emptyList())) } ?: missing(dbPath)

    override suspend fun loadExtras(dbPath: String): Result<SmartNavExtras> =
        zones[dbPath]?.let { Result.success(SmartNavExtras(zones = it.toList())) } ?: missing(dbPath)

    override suspend fun createEmpty(dbPath: String): Result<Unit> = Result.success(put(dbPath))

    override suspend fun saveWaypoint(dbPath: String, waypoint: Waypoint): Result<Waypoint> {
        val list = waypoints.getValue(dbPath)
        val saved = if (waypoint.id == 0L) waypoint.copy(id = nextId++) else waypoint
        list.removeAll { it.id == saved.id }
        list += saved
        return Result.success(saved)
    }

    override suspend fun deleteWaypoints(dbPath: String, ids: Collection<Long>): Result<Unit> {
        waypoints.getValue(dbPath).removeAll { it.id in ids }
        return Result.success(Unit)
    }

    override suspend fun saveRoute(dbPath: String, route: NavRoute, stops: List<RouteStop>) = Result.success(route)
    override suspend fun deleteRoutes(dbPath: String, ids: Collection<Long>) = Result.success(Unit)
    val imported = mutableListOf<Pair<String, String>>()
    override suspend fun importDatabase(sourcePath: String, dbPath: String, deleteSource: Boolean): Result<Unit> {
        imported += sourcePath to dbPath
        return Result.success(Unit)
    }
    override suspend fun prepareForDevice(dbPath: String) = Result.success("$dbPath.outgoing")
    override suspend fun mergeInto(sourcePath: String, targetPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long>) = Result.success(MergeSummary())

    override suspend fun saveZone(dbPath: String, zone: ProjectionZone): Result<ProjectionZone> {
        val list = zones.getValue(dbPath)
        val saved = if (zone.id == 0L) zone.copy(id = nextId++) else zone
        list.removeAll { it.id == saved.id }
        list += saved
        return Result.success(saved)
    }
    override suspend fun deleteZones(dbPath: String, ids: Collection<Long>) = Result.success(Unit)
    override suspend fun saveIgrsZone(dbPath: String, zone: IgrsZone) = Result.success(zone)
    override suspend fun deleteIgrsZones(dbPath: String, ids: Collection<Long>) = Result.success(Unit)
    override suspend fun deleteMessages(dbPath: String, textIds: Collection<Long>) = Result.success(Unit)
}

/** A device: fetching its database creates the working copy; uploads and renames are recorded. */
private class FakeDeviceLink(private val databases: MemoryDatabases) : FileTransferRepository, RemoteFileRepository {
    val executed = mutableListOf<TransferRequest>()
    val renamed = mutableListOf<Pair<String, String>>()
    var deviceWaypoints = arrayOf("Device A", "Device B")
    val listings = mutableMapOf<String, List<RemoteFile>>()
    val deleted = mutableListOf<String>()

    override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        executed += request
        if (request is TransferRequest.FetchFile) databases.put(request.localPath, *deviceWaypoints)
        return Result.success(Unit)
    }
    override fun cancelActive(deviceId: String) = Unit

    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> {
        // After the swap, smartnav.db is there and the incoming file is gone.
        if (path.endsWith("/database")) return Result.success(listOf(RemoteFile("smartnav.db", "$path/smartnav.db", false, 10, 0)))
        return Result.success(listings[path].orEmpty())
    }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit> {
        renamed += path to newName
        return Result.success(Unit)
    }
    override suspend fun delete(deviceId: String, path: String): Result<Unit> {
        deleted += path
        return Result.success(Unit)
    }
}

private class MemoryLocalFiles : LocalFileRepository {
    val listings = mutableMapOf<String, List<FileEntry>>()
    val deleted = mutableListOf<String>()
    val created = mutableListOf<String>()
    override suspend fun list(directory: String) = Result.success(listings[directory].orEmpty())
    override suspend fun createFolder(path: String): Result<Unit> {
        created += path
        return Result.success(Unit)
    }
    override suspend fun rename(path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(path: String): Result<Unit> {
        deleted += path
        return Result.success(Unit)
    }
}

private class FolderReader : LocalWorkspaceRepository {
    override suspend fun listFolders(root: String) = Result.success(emptyList<LocalFolder>())
    override suspend fun readFolder(path: String) =
        Result.success(LocalFolder(path.substringAfterLast('/'), path, listOf(LocalFile("", "a.map", "$path/a.map"))))
    override suspend fun existing(root: String, files: List<WorkspaceFile>) = emptyList<String>()
    override suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean) = Result.success(Unit)
    override suspend fun writeTemporary(fileName: String, contents: String) = Result.success("/tmp/$fileName")
    val copied = mutableListOf<Pair<String, String>>()
    override suspend fun copyInto(sourcePath: String, directory: String): Result<Unit> {
        copied += sourcePath to directory
        return Result.success(Unit)
    }
}

private class QueueRecorder : TransferScheduler {
    val requests = mutableListOf<Pair<String, TransferRequest>>()
    override val items = MutableStateFlow<List<TransferItem>>(emptyList())
    override fun enqueue(deviceId: String, request: TransferRequest): Long {
        requests += deviceId to request
        val id = requests.size.toLong()
        items.value = items.value + TransferItem(id, deviceId, deviceId, request)
        return id
    }
}

private class Devices(vararg ids: String) : ConnectionRepository {
    override val devices = MutableStateFlow(ids.map { UsbDevice(it, "Device $it", true, ConnectionState.Connected) })
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

private object NoPathPicker : LocalPathPicker {
    override suspend fun pickFile(): LocalPath? = null
    override suspend fun pickDirectory(): LocalPath? = null
    override suspend fun pickSaveLocation(suggestedName: String): LocalPath? = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceManagementTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val ws = "/ws"
    private val cache = "/cache"
    private val databases = MemoryDatabases()
    private val device = FakeDeviceLink(databases)
    private val localFiles = MemoryLocalFiles()
    private val devices = Devices("a")

    private fun databaseViewModel(): DeviceDatabaseViewModel {
        val push = PushNavigationDatabaseUseCase(databases, device, device)
        return DeviceDatabaseViewModel(
            databases, databases, FetchDeviceDatabaseUseCase(device, localFiles), SaveDeviceDatabaseUseCase(push), localFiles, ObserveConnectedDevicesUseCase(devices), cache, now = { 42 },
        ).also { it.setWorkDirectory(ws) }
    }

    @Test
    fun theDesktopSourceEditsTheWorkspaceDatabaseDirectly() {
        databases.put(DeviceDataLayout.desktopDatabase(ws), "Gate")
        val vm = databaseViewModel()
        assertTrue(vm.state.value.hasDatabase)
        assertEquals(listOf("Gate"), vm.state.value.waypoints.map { it.name })

        vm.newRecord()
        vm.updateEditor { (it as RecordEditor.EditWaypoint).copy(latitude = "28.6", longitude = "77.2") }
        assertNull(vm.editorProblem(vm.state.value.editor!!))
        vm.saveEditor()
        assertNull(vm.state.value.editor)
        assertEquals(listOf("Gate", "WP_1"), vm.state.value.waypoints.map { it.name })
    }

    @Test
    fun choosingADeviceFetchesItIntoTemporaryStorageNotTheWorkspace() {
        val vm = databaseViewModel()
        assertTrue(cache in localFiles.deleted, "an earlier run's fetches are cleared at start")
        vm.selectSource(DataSource.Device("a"))
        val fetch = device.executed.single() as TransferRequest.FetchFile
        assertEquals("${SmartNavLayout.APP_ROOT}/database/smartnav.db", fetch.remotePath)
        assertEquals("/cache/a/smartnav.db", fetch.localPath)
        assertFalse(fetch.localPath.startsWith(ws), "nothing fetched lands in the workspace")
        assertTrue("/cache/a/smartnav.db-journal" in localFiles.deleted, "stale side files go first")
        assertEquals(listOf("Device A", "Device B"), vm.state.value.waypoints.map { it.name })
        assertEquals(false, vm.state.value.deviceCopy?.unsaved)
        assertTrue(databases.imported.isEmpty())
    }

    @Test
    fun savingToThisComputerIsManualAndMakesTheFetchedCopyTheWorkspaceDatabase() {
        val vm = databaseViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.saveToComputer()
        assertIs<DatabaseConfirmation.SaveToComputer>(vm.state.value.confirmation)
        vm.resolveConfirmation(false)
        assertTrue(databases.imported.isEmpty(), "cancel saves nothing")
        vm.saveToComputer()
        vm.resolveConfirmation(true)
        assertEquals(listOf("/cache/a/smartnav.db" to "/ws/database/smartnav.db"), databases.imported)
    }

    @Test
    fun editsToADeviceCopyStayUnsavedUntilSavedBackWithTheSafeSwap() {
        val vm = databaseViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.askDelete(setOf(vm.state.value.waypoints.first().id))
        vm.resolveConfirmation(true)
        assertEquals(listOf("Device B"), vm.state.value.waypoints.map { it.name })
        assertEquals(true, vm.state.value.deviceCopy?.unsaved)

        vm.saveToDevice()
        assertIs<DatabaseConfirmation.SaveToDevice>(vm.state.value.confirmation)
        vm.resolveConfirmation(true)
        val upload = device.executed.last() as TransferRequest.SendFile
        assertEquals("/cache/a/smartnav.db.outgoing", upload.localPath)
        assertEquals("smartnav.db.incoming", upload.fileName)
        assertEquals("smartnav.db", device.renamed.single().second)
        assertEquals(false, vm.state.value.deviceCopy?.unsaved)
    }

    @Test
    fun fetchingAgainOverUnsavedEditsAsksFirst() {
        val vm = databaseViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.askDelete(setOf(vm.state.value.waypoints.first().id))
        vm.resolveConfirmation(true)

        vm.fetchFromDevice()
        assertIs<DatabaseConfirmation.DiscardEdits>(vm.state.value.confirmation)
        vm.resolveConfirmation(false)
        assertEquals(1, device.executed.count { it is TransferRequest.FetchFile }, "cancel keeps the edits")
        vm.fetchFromDevice()
        vm.resolveConfirmation(true)
        assertEquals(listOf("Device A", "Device B"), vm.state.value.waypoints.map { it.name })
        assertEquals(false, vm.state.value.deviceCopy?.unsaved)
    }

    @Test
    fun unpluggingClearsTheFetchedDataAndReconnectingFetchesItFresh() {
        val vm = databaseViewModel()
        vm.selectSource(DataSource.Device("a"))
        assertEquals(2, vm.state.value.waypoints.size)

        devices.devices.value = emptyList()
        assertEquals(DataSource.Device("a"), vm.state.value.source, "stays on the device, waiting for it")
        assertTrue(vm.state.value.deviceDisconnected)
        assertFalse(vm.state.value.hasDatabase)
        assertTrue(vm.state.value.waypoints.isEmpty())
        assertNull(vm.state.value.deviceCopy)
        assertTrue("/cache/a" in localFiles.deleted, "the fetched copy is removed from temporary storage")
        assertEquals("Device a", vm.state.value.deviceLabel)

        device.deviceWaypoints = arrayOf("Changed on the device")
        devices.devices.value = listOf(UsbDevice("a", "Device a", true, ConnectionState.Connected))
        assertEquals(2, device.executed.count { it is TransferRequest.FetchFile }, "fetched again on reconnect")
        assertEquals(listOf("Changed on the device"), vm.state.value.waypoints.map { it.name })
    }

    @Test
    fun zoneAndRouteEditorsCheckTheirValues() {
        databases.put(DeviceDataLayout.desktopDatabase(ws), "Gate")
        val vm = databaseViewModel()
        vm.selectCategory(DatabaseCategory.Zones)
        vm.newRecord()
        vm.updateEditor { (it as RecordEditor.EditZone).copy(fields = it.fields.copy(scalingFactor = "0")) }
        assertEquals(ValidationProblem.ZoneScalingFactor, vm.editorProblem(vm.state.value.editor!!))
        vm.updateEditor { (it as RecordEditor.EditZone).copy(fields = it.fields.copy(scalingFactor = "abc")) }
        assertEquals(ValidationProblem.NotANumber, vm.editorProblem(vm.state.value.editor!!))
        vm.closeEditor()

        vm.selectCategory(DatabaseCategory.Routes)
        vm.newRecord()
        val gate = vm.state.value.waypoints.single().id
        vm.updateEditor { (it as RecordEditor.EditRoute).copy(waypointIds = listOf(gate)) }
        assertEquals(ValidationProblem.RouteTooFewPoints(2), vm.editorProblem(vm.state.value.editor!!))
        vm.closeEditor()

        vm.selectCategory(DatabaseCategory.Messages)
        vm.newRecord()
        assertNull(vm.state.value.editor, "messages can't be created")
    }

    // ---- Files

    private val queue = QueueRecorder()

    private val folders = FolderReader()

    private fun filesViewModel() = DeviceFilesViewModel(localFiles, folders, device, queue, NoPathPicker, ObserveConnectedDevicesUseCase(devices)).also { it.setWorkDirectory(ws) }

    @Test
    fun browsingStaysInsideTheRoot() {
        localFiles.listings[ws] = listOf(FileEntry("maps", "/ws/maps", true))
        val vm = filesViewModel()
        assertEquals("/ws", vm.state.value.currentPath)
        assertFalse(vm.state.value.canGoUp)
        vm.goTo("/")
        assertEquals("/ws", vm.state.value.currentPath, "outside the workspace is refused")
        vm.open(vm.state.value.entries.single())
        assertEquals(listOf(uiText(Res.string.files_work_directory) to "/ws", UiText.Raw("maps") to "/ws/maps"), vm.state.value.breadcrumb)
        vm.up()
        assertEquals("/ws", vm.state.value.currentPath)

        vm.selectSource(DataSource.Device("a"))
        assertEquals(SmartNavLayout.APP_ROOT, vm.state.value.currentPath)
    }

    @Test
    fun workspaceItemsGoToTheSamePlaceOnTheDevice() {
        localFiles.listings["/ws/maps"] = listOf(FileEntry("vector", "/ws/maps/vector", true), FileEntry("readme.txt", "/ws/maps/readme.txt", false))
        val vm = filesViewModel()
        vm.goTo("/ws/maps")
        vm.checkAll()
        vm.sendCheckedToDevice("a")
        assertEquals(
            listOf(
                TransferRequest.SendFile("/ws/maps/vector/a.map", "${SmartNavLayout.APP_ROOT}/maps/vector", "a.map"),
                TransferRequest.SendFile("/ws/maps/readme.txt", "${SmartNavLayout.APP_ROOT}/maps", "readme.txt"),
            ),
            queue.requests.map { it.second },
        )
        assertEquals(setOf(1L, 2L), vm.state.value.pending)
    }

    @Test
    fun updateFoldersGoToSdcardAsTheUpdaterExpects() {
        localFiles.listings["/ws/updateApp"] = listOf(FileEntry("smartnav.apk", "/ws/updateApp/smartnav.apk", false))
        val vm = filesViewModel()
        vm.goTo("/ws/updateApp")
        vm.checkAll()
        vm.sendCheckedToDevice("a")
        assertEquals(TransferRequest.SendFile("/ws/updateApp/smartnav.apk", "/sdcard/updateApp", "smartnav.apk"), queue.requests.single().second)
    }

    @Test
    fun deviceItemsComeToTheSamePlaceInTheWorkspaceAskingBeforeReplacing() {
        val logs = "${SmartNavLayout.APP_ROOT}/devLogs"
        device.listings[logs] = listOf(RemoteFile("today.log", "$logs/today.log", false, 5, 0))
        localFiles.listings["/ws/devLogs"] = listOf(FileEntry("today.log", "/ws/devLogs/today.log", false))
        val vm = filesViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.goTo(logs)
        vm.checkAll()
        vm.fetchCheckedToDesktop()
        val ask = assertIs<FileConfirmation.Replace>(vm.state.value.confirmation)
        assertEquals(listOf("today.log"), ask.names)
        vm.resolveConfirmation(true)
        assertEquals(TransferRequest.FetchFile("$logs/today.log", "/ws/devLogs/today.log", "today.log"), queue.requests.single().second)
    }

    @Test
    fun aDevicesFilesAreClearedWhenItUnplugsAndListedAgainWhenItReturns() {
        val logs = "${SmartNavLayout.APP_ROOT}/devLogs"
        device.listings[SmartNavLayout.APP_ROOT] = listOf(RemoteFile("devLogs", logs, true, 0, 0))
        val vm = filesViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.goTo(logs)

        devices.devices.value = emptyList()
        assertTrue(vm.state.value.entries.isEmpty())
        assertTrue(vm.state.value.deviceDisconnected)

        devices.devices.value = listOf(UsbDevice("a", "Device a", true, ConnectionState.Connected))
        assertEquals(SmartNavLayout.APP_ROOT, vm.state.value.currentPath, "listed afresh from the top")
        assertEquals(listOf("devLogs"), vm.state.value.entries.map { it.name })
    }

    @Test
    fun deletingTheDevicesDatabaseWarnsThatSmartNavHasItOpen() {
        val db = "${SmartNavLayout.APP_ROOT}/database"
        device.listings[SmartNavLayout.APP_ROOT] = listOf(RemoteFile("database", db, true, 0, 0))
        val vm = filesViewModel()
        vm.selectSource(DataSource.Device("a"))
        vm.askDelete(vm.state.value.entries)
        val ask = assertIs<FileConfirmation.Delete>(vm.state.value.confirmation)
        assertNotNull(ask.warning)
        assertTrue("database" in ask.warning!!)
        vm.resolveConfirmation(true)
        assertEquals(listOf(db), device.deleted)
    }

    @Test
    fun droppedFilesAndFoldersAreAddedToTheFolderShownAskingOnceAboutClashes() {
        localFiles.listings[ws] = listOf(FileEntry("notes.txt", "/ws/notes.txt", false))
        val vm = filesViewModel()
        vm.addDropped(listOf(LocalPath("/home/me/notes.txt", "notes.txt", 5), LocalPath("/home/me/maps", "maps", isDirectory = true)))
        val ask = assertIs<FileConfirmation.Replace>(vm.state.value.confirmation)
        assertEquals(listOf("notes.txt"), ask.names, "only the clash is named")
        vm.resolveConfirmation(true)
        assertEquals(listOf("/home/me/notes.txt" to ws, "/home/me/maps" to ws), folders.copied)

        // On a device, a dropped folder is sent with what is in it.
        vm.selectSource(DataSource.Device("a"))
        vm.addDropped(listOf(LocalPath("/home/me/a.bin", "a.bin", 3), LocalPath("/home/me/maps", "maps", isDirectory = true)))
        val sent = queue.requests.map { it.second }
        assertEquals(TransferRequest.SendFile("/home/me/a.bin", SmartNavLayout.APP_ROOT, "a.bin"), sent.first())
        assertTrue(sent.size >= 2, "the folder's contents are queued too: $sent")
    }

    @Test
    fun newFolderNamesMustBeUsableAndNew() {
        localFiles.listings[ws] = listOf(FileEntry("maps", "/ws/maps", true))
        val vm = filesViewModel()
        vm.newFolder()
        vm.updateEditorName("Maps")
        assertEquals(ValidationProblem.FileAlreadyHere("Maps"), vm.editorProblem(vm.state.value.editor!!))
        vm.updateEditorName("a/b")
        assertNotNull(vm.editorProblem(vm.state.value.editor!!))
        vm.updateEditorName("notes")
        vm.saveEditor()
        assertEquals(listOf("/ws/notes"), localFiles.created)
        assertNull(vm.state.value.editor)
        assertIs<FileEditor?>(vm.state.value.editor)
    }
}
