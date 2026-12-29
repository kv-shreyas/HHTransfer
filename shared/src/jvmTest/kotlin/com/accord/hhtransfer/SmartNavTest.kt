package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MapEntry
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.PlannedFile
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UploadItem
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.model.groupMapEntries
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.RemoveStagedFileUseCase
import com.accord.hhtransfer.domain.usecase.StageFilesUseCase
import com.accord.hhtransfer.domain.usecase.ValidateCredentialsUseCase
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.asUiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.smartnav.CloneCheck
import com.accord.hhtransfer.presentation.smartnav.ConflictChoice
import com.accord.hhtransfer.presentation.smartnav.MapPresence
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.cr_fix_first
import com.accord.hhtransfer.resources.credential_password
import com.accord.hhtransfer.resources.error_unexpected
import com.accord.hhtransfer.resources.smartnav_action_map_upload
import com.accord.hhtransfer.resources.smartnav_drop_folders_only
import com.accord.hhtransfer.resources.smartnav_dry_run_found
import com.accord.hhtransfer.resources.smartnav_enter_value
import com.accord.hhtransfer.resources.smartnav_nothing_staged
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private const val ROOT = SmartNavLayout.APP_ROOT

/** Devices whose file trees map a folder path to the entries in it, one tree per device. */
private class FakeDevices(val trees: Map<String, Map<String, List<RemoteFile>>>) : RemoteFileRepository {
    val failing = mutableMapOf<String, Throwable>()
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> {
        failing[deviceId]?.let { return Result.failure(it) }
        return trees[deviceId]?.get(path)?.let { Result.success(it) } ?: Result.failure(HostError.OperationFailed("list"))
    }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}

private fun remote(parent: String, name: String, size: Long = 0, dir: Boolean = false) =
    RemoteFile(name, "$parent/$name", dir, size, 0)

private class FakeWorkspace(var folders: List<LocalFolder> = emptyList(), var present: List<String> = emptyList()) : LocalWorkspaceRepository {
    val writes = mutableListOf<Boolean>()
    override suspend fun listFolders(root: String) = Result.success(folders)
    override suspend fun readFolder(path: String) = Result.success(folders.first { it.path == path })
    override suspend fun existing(root: String, files: List<WorkspaceFile>) = present
    override suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean) =
        Result.success(Unit).also { writes += overwrite }
    override suspend fun writeTemporary(fileName: String, contents: String) = Result.success("/tmp/$fileName")
    val copies = mutableListOf<Pair<String, String>>()
    override suspend fun copyInto(sourcePath: String, directory: String) = Result.success(Unit).also { copies += sourcePath to directory }
}

private class FolderPicker : LocalPathPicker {
    override suspend fun pickFile() = LocalPath("/picked/app.apk", "app.apk")
    override suspend fun pickDirectory() = LocalPath("/save", "save")
    override suspend fun pickSaveLocation(suggestedName: String): LocalPath? = null
}

private class RecordingScheduler : TransferScheduler {
    val requests = mutableListOf<Pair<String, TransferRequest>>()
    override val items = MutableStateFlow<List<TransferItem>>(emptyList())
    override fun enqueue(deviceId: String, request: TransferRequest): Long {
        requests += deviceId to request
        val id = requests.size.toLong()
        items.value = items.value + TransferItem(id, deviceId, "Device $deviceId", request)
        return id
    }
    fun on(deviceId: String) = requests.filter { it.first == deviceId }.map { it.second }

    /** Marks every queued transfer as finished, at [finishedAt]. */
    fun finishAll(status: TransferStatus = TransferStatus.Completed(1), finishedAt: Long = 1_000) {
        items.value = items.value.map { it.copy(status = status, finishedAtEpochMs = finishedAt) }
    }
}

private class SmartNavConnections(vararg connectedIds: String) : ConnectionRepository {
    override val devices = MutableStateFlow(connectedIds.map(::connectedDevice))
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

private fun connectedDevice(id: String) = UsbDevice(id, "Device $id", false, ConnectionState.Connected)

private val passwordFolder = LocalFolder(
    "password",
    "/ws/password",
    listOf(LocalFile("", "password.txt", "/ws/password/password.txt"), LocalFile("", "kmmpassword.txt", "/ws/password/kmmpassword.txt")),
)
private val mapsFolder = LocalFolder("maps", "/ws/maps", listOf(LocalFile("vector", "a.map", "/ws/maps/vector/a.map")))
/** The maps folder as SmartNav lays it out: map files next to the files named after them. */
private val smartNavMaps = LocalFolder(
    "maps", "/ws/maps",
    listOf(
        LocalFile("", "base_world.map", "/ws/maps/base_world.map", 5),
        LocalFile("vector", ".keep", "/ws/maps/vector/.keep"),
        LocalFile("vector", "India_latest.map", "/ws/maps/vector/India_latest.map", 100),
        LocalFile("vector", "India_latest.xml", "/ws/maps/vector/India_latest.xml", 2),
        LocalFile("vector", "India_latest.sqlite", "/ws/maps/vector/India_latest.sqlite", 30),
        LocalFile("vector/India_latest-gh", "nodes", "/ws/maps/vector/India_latest-gh/nodes", 20),
        LocalFile("vector/India_latest-gh", "edges", "/ws/maps/vector/India_latest-gh/edges", 1),
        LocalFile("vector/symbols", "bank.svg", "/ws/maps/vector/symbols/bank.svg", 1),
        LocalFile("raster", "Delhi.mbtiles", "/ws/maps/raster/Delhi.mbtiles", 40),
        LocalFile("raster", "Delhi.json", "/ws/maps/raster/Delhi.json", 1),
        LocalFile("raster", "SOUTH_AF_raster.mbtiles", "/ws/maps/raster/SOUTH_AF_raster.mbtiles", 50),
    ),
)
private val smartNavMapsKeys = listOf("vector/India_latest", "vector/symbols", "raster/Delhi", "raster/SOUTH_AF_raster")
private val updateFolder = LocalFolder("updateApp", "/ws/updateApp", listOf(LocalFile("", "app.apk", "/ws/updateApp/app.apk")))

/** Records what was deleted from the staging workspace. */
private object NoLocalFiles : LocalFileRepository {
    val deleted = mutableListOf<String>()
    override suspend fun list(directory: String): Result<List<FileEntry>> = Result.success(emptyList())
    override suspend fun createFolder(path: String) = Result.success(Unit)
    override suspend fun rename(path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(path: String): Result<Unit> { deleted += path; return Result.success(Unit) }
}

/** A device that already has password.txt. */
private val hasPassword = mapOf("$ROOT/password" to listOf(remote("$ROOT/password", "password.txt")))

@OptIn(ExperimentalCoroutinesApi::class)
class SmartNavTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        devices: FakeDevices,
        workspace: FakeWorkspace,
        scheduler: RecordingScheduler,
        connections: SmartNavConnections = SmartNavConnections("a"),
    ) = SmartNavViewModel(
        "/ws", workspace, FindRemoteConflictsUseCase(devices), CalculateRemoteStorageUseCase(devices),
        FolderPicker(), scheduler, ObserveConnectedDevicesUseCase(connections), ValidateCredentialsUseCase(),
        RemoveStagedFileUseCase(NoLocalFiles), StageFilesUseCase(workspace),
    )

    @Test
    fun updateFoldersGoToSdcardAndEverythingElseToTheAppRoot() {
        assertEquals("/sdcard", SmartNavLayout.remoteParentFor("updateApp"))
        assertEquals("/sdcard", SmartNavLayout.remoteParentFor("updateOs"))
        assertEquals(ROOT, SmartNavLayout.remoteParentFor("maps"))
    }

    @Test
    fun stagingIsOnlyForCloneSoTheDatabaseAndTracksAreNeverCloned() {
        assertTrue(SmartNavLayout.baseFiles.none { it.relativePath.startsWith("database/") }, "the database lives in the work directory")
        val state = SmartNavUiState(
            workspacePath = "/ws",
            folders = listOf(mapsFolder, LocalFolder("database", "/ws/database", emptyList()), LocalFolder("tracks", "/ws/tracks", emptyList())),
        )
        assertEquals(listOf("maps"), state.cloneableFolders.map { it.name })
    }

    @Test
    fun baseStructureHoldsTheFourPasswordsWithDefaults() {
        val passwords = SmartNavLayout.baseFiles.filter { it.relativePath.startsWith("password/") }
        assertEquals(SmartNavCredential.entries.map { "password/${it.fileName}" }, passwords.map { it.relativePath })
        assertEquals("123456", passwords.first().contents)
    }

    @Test
    fun aFolderIsSentFileByFileIntoItsSubfolders() {
        val item = UploadItem.Folder(mapsFolder, ROOT)
        assertEquals(listOf(PlannedFile("/ws/maps/vector/a.map", "$ROOT/maps/vector", "a.map")), item.files)
        assertEquals(listOf<TransferRequest>(TransferRequest.SendFile("/ws/maps/vector/a.map", "$ROOT/maps/vector", "a.map")), item.requests(emptySet()))
    }

    @Test
    fun anEmptyFolderIsStillSentSoItGetsCreated() {
        val item = UploadItem.Folder(LocalFolder("IMEI", "/ws/IMEI", emptyList()), ROOT)
        assertEquals(listOf<TransferRequest>(TransferRequest.SendDirectory("/ws/IMEI", ROOT, "IMEI")), item.requests(emptySet()))
    }

    @Test
    fun skippingSendsOnlyTheRemainingFilesOneByOne() {
        val item = UploadItem.Folder(passwordFolder, ROOT)
        val requests = item.requests(skip = setOf(item.files.first()))
        assertEquals(listOf<TransferRequest>(TransferRequest.SendFile("/ws/password/kmmpassword.txt", "$ROOT/password", "kmmpassword.txt")), requests)
    }

    @Test
    fun conflictsComeFromFilesWithTheSameNameAndMissingFoldersAreFine() = runTest {
        val devices = FakeDevices(mapOf("a" to hasPassword))
        val planned = UploadItem.Folder(passwordFolder, ROOT).files + UploadItem.Folder(mapsFolder, ROOT).files
        val conflicts = FindRemoteConflictsUseCase(devices)("a", planned).getOrThrow()
        assertEquals(listOf("password.txt"), conflicts.map { it.fileName })
    }

    @Test
    fun aLostConnectionIsNotMistakenForNoConflicts() = runTest {
        val devices = FakeDevices(emptyMap()).apply { failing["a"] = HostError.NotConnected() }
        val result = FindRemoteConflictsUseCase(devices)("a", UploadItem.Folder(mapsFolder, ROOT).files)
        assertIs<HostError.NotConnected>(result.exceptionOrNull())
    }

    @Test
    fun connectedDevicesAreTargetedAndANewOneIsAddedButAnUntickedOneStaysOff() = runTest {
        val connections = SmartNavConnections("a", "b")
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), RecordingScheduler(), connections)
        assertEquals(setOf("a", "b"), vm.state.value.targetDeviceIds)

        vm.toggleTarget("b")
        connections.devices.value = listOf(connectedDevice("a"), connectedDevice("b"), connectedDevice("c"))
        assertEquals(setOf("a", "c"), vm.state.value.targetDeviceIds)

        connections.devices.value = listOf(connectedDevice("b"), connectedDevice("c"))
        assertEquals(setOf("c"), vm.state.value.targetDeviceIds, "an unplugged device stops being a target")
    }

    @Test
    fun nothingIsSentWithoutATargetDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(mapsFolder)), scheduler)
        vm.clearTargets()
        vm.cloneSelected()
        assertTrue(scheduler.requests.isEmpty())
    }

    @Test
    fun cloneWithoutConflictsQueuesOnEveryTargetDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(mapsFolder, updateFolder)), scheduler, SmartNavConnections("a", "b"))
        assertEquals(setOf("maps", "updateApp"), vm.state.value.selectedFolders)
        vm.cloneSelected()
        assertNull(vm.state.value.confirmation)
        val expected = listOf<TransferRequest>(
            TransferRequest.SendFile("/ws/maps/vector/a.map", "$ROOT/maps/vector", "a.map"),
            TransferRequest.SendFile("/ws/updateApp/app.apk", "/sdcard/updateApp", "app.apk"),
        )
        assertEquals(expected, scheduler.on("a"))
        assertEquals(expected, scheduler.on("b"))
    }

    @Test
    fun skipLeavesAloneOnlyWhatEachDeviceAlreadyHas() = runTest {
        // Only device a has password.txt, so device b still gets the whole folder.
        val devices = FakeDevices(mapOf("a" to hasPassword))
        val scheduler = RecordingScheduler()
        val vm = viewModel(devices, FakeWorkspace(listOf(passwordFolder)), scheduler, SmartNavConnections("a", "b"))
        vm.cloneSelected()
        val confirmation = assertIs<SmartNavConfirmation.ReplaceDeviceFiles>(vm.state.value.confirmation)
        assertEquals(mapOf("Device a" to mapOf("$ROOT/password" to listOf("password.txt"))), confirmation.conflicts)
        assertTrue(scheduler.requests.isEmpty())

        vm.resolveDeviceConflict(ConflictChoice.Skip)
        assertNull(vm.state.value.confirmation)
        assertEquals(listOf("kmmpassword.txt"), scheduler.on("a").map { it.displayName })
        assertEquals(passwordFolder.files.map { it.name }, scheduler.on("b").map { it.displayName })
    }

    @Test
    fun replacingConflictsSendsTheWholeFolderToEveryDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(mapOf("a" to hasPassword)), FakeWorkspace(listOf(passwordFolder)), scheduler, SmartNavConnections("a", "b"))
        vm.cloneSelected()
        vm.resolveDeviceConflict(ConflictChoice.Replace)
        val whole = passwordFolder.files.map { it.name }
        assertEquals(whole, scheduler.on("a").map { it.displayName })
        assertEquals(whole, scheduler.on("b").map { it.displayName })
    }

    @Test
    fun cancellingAConflictQueuesNothing() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(mapOf("a" to hasPassword)), FakeWorkspace(listOf(passwordFolder)), scheduler)
        vm.cloneSelected()
        vm.resolveDeviceConflict(ConflictChoice.Cancel)
        assertTrue(scheduler.requests.isEmpty())
    }

    @Test
    fun aDeviceThatCannotBeCheckedStopsTheWholeUpload() = runTest {
        val devices = FakeDevices(emptyMap()).apply { failing["b"] = HostError.ConnectionLost() }
        val scheduler = RecordingScheduler()
        val vm = viewModel(devices, FakeWorkspace(listOf(mapsFolder)), scheduler, SmartNavConnections("a", "b"))
        vm.cloneSelected()
        assertTrue(scheduler.requests.isEmpty())
        assertTrue((vm.state.value.error as UiText.Resource).args.contains("Device b"))
    }

    @Test
    fun editedCredentialIsUploadedToThePasswordFolder() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "newSecret_1")
        vm.uploadCredentials(listOf(SmartNavCredential.Kmm))
        assertEquals(
            listOf<TransferRequest>(TransferRequest.SendFile("/tmp/kmmpassword.txt", SmartNavCredential.REMOTE_DIRECTORY, "kmmpassword.txt")),
            scheduler.on("a"),
        )
    }

    @Test
    fun anEditStaysUnwrittenUntilEveryDeviceHasIt() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "newSecret_1")
        assertEquals(listOf(SmartNavCredential.Kmm), vm.state.value.unwrittenCredentials)

        vm.uploadChangedCredentials()
        assertEquals(listOf<TransferRequest>(TransferRequest.SendFile("/tmp/kmmpassword.txt", SmartNavCredential.REMOTE_DIRECTORY, "kmmpassword.txt")), scheduler.on("a"))
        assertEquals(listOf(SmartNavCredential.Kmm), vm.state.value.unwrittenCredentials, "not written until the transfer is done")

        scheduler.finishAll(finishedAt = 5_000)
        assertEquals(emptyList(), vm.state.value.unwrittenCredentials)
        assertEquals("newSecret_1", vm.state.value.writtenCredentials[SmartNavCredential.Kmm])
        assertEquals(mapOf("a" to 5_000L), vm.state.value.credentialWrites)
    }

    @Test
    fun aFailedWriteLeavesTheEditUnwritten() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "newSecret_1")
        vm.uploadChangedCredentials()
        scheduler.finishAll(TransferStatus.Failed(uiText(Res.string.error_unexpected)))
        assertEquals(listOf(SmartNavCredential.Kmm), vm.state.value.unwrittenCredentials)
        assertTrue(vm.state.value.credentialWrites.isEmpty())
    }

    @Test
    fun aPasswordSmartNavWouldRefuseIsNeverWritten() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "abc")
        assertEquals(mapOf(SmartNavCredential.Kmm to CredentialProblem.TooShort), vm.state.value.credentialProblems)
        vm.uploadCredentials(listOf(SmartNavCredential.Kmm))
        assertTrue(scheduler.requests.isEmpty())
        assertTrue((vm.state.value.error as UiText.Resource).res == Res.string.cr_fix_first)

        // The others can still be written on their own.
        vm.uploadCredentials(listOf(SmartNavCredential.Password))
        assertEquals(1, scheduler.on("a").size)
    }

    @Test
    fun droppedFilesAreStagedInThePackageFolder() = runTest {
        val workspace = FakeWorkspace()
        val vm = viewModel(FakeDevices(emptyMap()), workspace, RecordingScheduler())
        vm.stageDroppedFiles(SmartNavPackage.Firmware, listOf(LocalPath("/home/me/fw.bin", "fw.bin"), LocalPath("/home/me/notes.txt", "notes.txt")))
        assertEquals(listOf("/home/me/fw.bin" to "/ws/firmwareUpgrade", "/home/me/notes.txt" to "/ws/firmwareUpgrade"), workspace.copies)
    }

    @Test
    fun removingAStagedFileDeletesOnlyTheStagingCopy() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(updateFolder)), scheduler)
        val file = updateFolder.files.single()
        vm.removePackageFile(file)
        assertTrue(file.path in NoLocalFiles.deleted)
        assertTrue(scheduler.requests.isEmpty(), "nothing is sent to or deleted from the device")
    }

    @Test
    fun leavingCredentialsDropsWhatWasNotWritten() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "newSecret_1")
        vm.uploadCredentials(listOf(SmartNavCredential.Kmm))
        scheduler.finishAll()
        vm.updateCredential(SmartNavCredential.Kmm, "abc")
        vm.updateCredential(SmartNavCredential.Password, "654321")

        vm.discardCredentialEdits()
        val state = vm.state.value
        assertEquals("newSecret_1", state.credentials[SmartNavCredential.Kmm], "back to what was written")
        assertEquals(SmartNavCredential.Password.defaultValue, state.credentials[SmartNavCredential.Password])
        assertTrue(state.unwrittenCredentials.isEmpty())
        assertTrue(state.credentialProblems.isEmpty())
    }

    @Test
    fun typingACharacterSmartNavDoesNotAllowIsIgnored() = runTest {
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), RecordingScheduler())
        vm.updateCredential(SmartNavCredential.Kmm, "kmm@1234")
        vm.updateCredential(SmartNavCredential.Kmm, "kmm@1234 ")
        assertEquals("kmm@1234", vm.state.value.credentials[SmartNavCredential.Kmm])
        vm.updateCredential(SmartNavCredential.Kmm, "k".repeat(20))
        assertEquals("k".repeat(15), vm.state.value.credentials[SmartNavCredential.Kmm])
    }

    @Test
    fun blankCredentialIsRejectedBeforeAnythingIsQueued() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Password, "")
        vm.uploadCredentials()
        assertTrue(scheduler.requests.isEmpty())
        assertEquals(uiText(Res.string.smartnav_enter_value, UiText.Joined(listOf(uiText(Res.string.credential_password)), ", ")), vm.state.value.error)
    }

    @Test
    fun logsFromSeveralDevicesGoIntoOneFolderPerDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler, SmartNavConnections("a", "b"))
        vm.downloadLogs(SmartNavLog.Dev)
        assertEquals(
            listOf<TransferRequest>(TransferRequest.FetchDirectory(SmartNavLog.Dev.remotePath, "/save/Device_a", "devLogs")),
            scheduler.on("a"),
        )
        assertEquals("/save/Device_b", (scheduler.on("b").single() as TransferRequest.FetchDirectory).localDirectory)
    }

    @Test
    fun logsFromOneDeviceGoStraightIntoTheChosenFolder() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.downloadLogs(SmartNavLog.Gnss)
        assertEquals("/save", (scheduler.on("a").single() as TransferRequest.FetchDirectory).localDirectory)
    }

    @Test
    fun generatingOverExistingFilesAsksFirst() = runTest {
        val workspace = FakeWorkspace(present = listOf("password/password.txt"))
        val vm = viewModel(FakeDevices(emptyMap()), workspace, RecordingScheduler())
        vm.generateBaseStructure()
        assertIs<SmartNavConfirmation.ReplaceLocalFiles>(vm.state.value.confirmation)
        assertTrue(workspace.writes.isEmpty())
        vm.resolveLocalConflict(ConflictChoice.Skip)
        assertEquals(listOf(false), workspace.writes)
    }

    @Test
    fun storageAddsUpNestedFoldersLargestFirst() = runTest {
        val tree = mapOf(
            ROOT to listOf(remote(ROOT, "maps", dir = true), remote(ROOT, "password", dir = true), remote(ROOT, "loose.txt", 5)),
            "$ROOT/maps" to listOf(remote("$ROOT/maps", "vector", dir = true), remote("$ROOT/maps", "x", 100)),
            "$ROOT/maps/vector" to listOf(remote("$ROOT/maps/vector", "y", 400)),
            "$ROOT/password" to listOf(remote("$ROOT/password", "p", 7)),
        )
        val report = CalculateRemoteStorageUseCase(FakeDevices(mapOf("a" to tree)))("a", ROOT).getOrThrow()
        assertEquals(listOf("maps" to 500L, "password" to 7L), report.folders.map { it.name to it.sizeBytes })
        assertEquals(512L, report.totalBytes)
    }

    @Test
    fun aTaskIsRunningUntilItsTransfersFinishThenDone() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(mapsFolder)), scheduler, SmartNavConnections("a", "b"))
        assertEquals(TaskState.NotRun, vm.state.value.task(SmartNavTask.Clone))
        vm.cloneSelected()
        assertEquals(TaskState.Running(0, 2), vm.state.value.task(SmartNavTask.Clone))
        scheduler.finishAll(finishedAt = 42)
        assertEquals(TaskState.Done(42), vm.state.value.task(SmartNavTask.Clone))
        assertEquals(2, vm.state.value.recentActivity.size)
    }

    @Test
    fun aTaskWithAFailedTransferIsReportedAsFailed() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(mapsFolder)), scheduler)
        vm.cloneSelected()
        scheduler.finishAll(TransferStatus.Failed("boom".asUiText()))
        assertEquals(TaskState.Failed(1, 1), vm.state.value.task(SmartNavTask.Clone))
    }

    @Test
    fun checkingFirstReportsConflictsWithoutQueueingAnything() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(mapOf("a" to hasPassword)), FakeWorkspace(listOf(passwordFolder)), scheduler)
        vm.checkCloneConflicts()
        assertTrue(scheduler.requests.isEmpty())
        assertNull(vm.state.value.confirmation)
        assertEquals(uiPlural(Res.plurals.smartnav_dry_run_found, 1, 1, uiPlural(Res.plurals.count_device, 1)), vm.state.value.message)
    }

    @Test
    fun checkingRemembersWhatEachDeviceWouldReplaceUntilTheTickedFoldersChange() = runTest {
        val vm = viewModel(FakeDevices(mapOf("a" to hasPassword)), FakeWorkspace(listOf(mapsFolder, passwordFolder)), RecordingScheduler(), SmartNavConnections("a", "b"))
        assertNull(vm.state.value.cloneCheckFor("a"), "nothing is known before a check")
        vm.checkCloneConflicts()
        assertEquals(CloneCheck(1, setOf("maps", "password")), vm.state.value.cloneCheckFor("a"))
        assertEquals(0, vm.state.value.cloneCheckFor("b")?.replacing)

        // A different selection could replace different files, so the check no longer holds.
        vm.toggleFolder("maps")
        assertNull(vm.state.value.cloneCheckFor("a"))
        vm.toggleFolder("maps")
        assertEquals(1, vm.state.value.cloneCheckFor("a")?.replacing)

        // Once the clone is queued, the devices are about to change.
        vm.cloneSelected()
        vm.resolveDeviceConflict(ConflictChoice.Replace)
        assertNull(vm.state.value.cloneCheckFor("a"))
        assertNull(vm.state.value.cloneCheckFor("b"))
    }

    @Test
    fun droppedFoldersAreStagedAndTickedButLooseFilesAreRefused() = runTest {
        val workspace = FakeWorkspace(listOf(mapsFolder))
        val vm = viewModel(FakeDevices(emptyMap()), workspace, RecordingScheduler())
        vm.clearFolderSelection()
        vm.stageDroppedFolders(listOf(LocalPath("/home/me/maps", "maps", isDirectory = true), LocalPath("/home/me/notes.txt", "notes.txt")))
        assertEquals(listOf("/home/me/maps" to "/ws"), workspace.copies, "only the folder is staged, at the top of the staging folder")
        assertEquals(setOf("maps"), vm.state.value.selectedFolders)

        vm.stageDroppedFolders(listOf(LocalPath("/home/me/notes.txt", "notes.txt")))
        assertEquals(1, workspace.copies.size)
        assertEquals(uiText(Res.string.smartnav_drop_folders_only), vm.state.value.error)
    }

    @Test
    fun aFoldersSubfoldersCountTheirFilesAtAnyDepthButNotKeepMarkers() {
        assertEquals(listOf("raster" to 3, "vector" to 6), smartNavMaps.subfolders.toList())
        assertTrue(passwordFolder.subfolders.isEmpty())
    }

    @Test
    fun mapSetsAreTheFoldersUnderVectorAndRasterAndKeepFilesDontCount() = runTest {
        val maps = LocalFolder(
            "maps", "/ws/maps",
            listOf(
                LocalFile("vector", ".keep", "/ws/maps/vector/.keep"),
                LocalFile("vector/north", "a.map", "/ws/maps/vector/north/a.map", 10),
                LocalFile("vector/north/z1", "b.map", "/ws/maps/vector/north/z1/b.map", 5),
                LocalFile("raster/sat", "c.png", "/ws/maps/raster/sat/c.png", 7),
            ),
        )
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(maps)), RecordingScheduler())
        val sets = vm.state.value.mapSets
        assertEquals(listOf("vector/north", "raster/sat"), sets.map { it.key })
        assertEquals(2, sets.first().fileCount)
        assertEquals(15L, sets.first().sizeBytes)
        assertNull(sets.first().mapFile)
        assertEquals(emptySet<String>(), vm.state.value.selectedMapSets, "new sets start unticked")
    }

    @Test
    fun selectAllTicksAndUnticksTheGivenSets() = runTest {
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(smartNavMaps)), RecordingScheduler())
        vm.setMapSetsSelected(smartNavMapsKeys, selected = true)
        assertEquals(smartNavMapsKeys.toSet(), vm.state.value.selectedMapSets)
        vm.setMapSetsSelected(listOf("vector/India_latest"), selected = false)
        assertEquals(smartNavMapsKeys.toSet() - "vector/India_latest", vm.state.value.selectedMapSets)
        vm.setMapSetsSelected(smartNavMapsKeys, selected = false)
        assertEquals(emptySet<String>(), vm.state.value.selectedMapSets)
    }

    @Test
    fun aMapFileIsListedWithTheFilesAndFoldersNamedAfterIt() = runTest {
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(smartNavMaps)), RecordingScheduler())
        val sets = vm.state.value.mapSets.associateBy { it.key }
        // Maps come before folders of their own.
        assertEquals(listOf("vector/India_latest", "vector/symbols", "raster/Delhi", "raster/SOUTH_AF_raster"), vm.state.value.mapSets.map { it.key })

        val india = sets.getValue("vector/India_latest")
        assertEquals("India_latest.map", india.mapFile)
        assertEquals(
            listOf("India_latest-gh" to true, "India_latest.map" to false, "India_latest.sqlite" to false, "India_latest.xml" to false),
            india.entries.map { it.name to it.isFolder },
        )
        assertEquals(5, india.fileCount)
        assertEquals(100L + 30 + 20 + 1 + 2, india.sizeBytes)

        assertEquals(listOf("Delhi.json", "Delhi.mbtiles"), sets.getValue("raster/Delhi").entries.map { it.name })
        assertEquals("SOUTH_AF_raster.mbtiles", sets.getValue("raster/SOUTH_AF_raster").mapFile)
        assertNull(sets.getValue("vector/symbols").mapFile)
    }

    @Test
    fun companionFilesJoinTheLongestMatchingMapName() {
        val entries = listOf("coast.map", "coast_v2.map", "coast_v2.xml", "coast.xml", "coastline.txt", "coast-gh").map { MapEntry(it, it == "coast-gh") }
        val groups = groupMapEntries(MapType.Vector, entries).mapValues { (_, parts) -> parts.map { it.name } }
        assertEquals(listOf("coast-gh", "coast.map", "coast.xml"), groups["coast"])
        assertEquals(listOf("coast_v2.map", "coast_v2.xml"), groups["coast_v2"])
        assertEquals(listOf("coastline.txt"), groups["coastline.txt"], "a name that merely starts the same isn't a companion")
        assertEquals(listOf("sea.shp.map", "sea.shp.xml"), groupMapEntries(MapType.Vector, listOf(MapEntry("sea.shp.xml", false), MapEntry("sea.shp.map", false)))["sea.shp"]!!.map { it.name })
    }

    @Test
    fun deviceMapsComeFromTheFirstTargetAndAMissingFolderMeansNoSets() = runTest {
        val vectorDir = MapType.Vector.remoteDirectory
        val devices = FakeDevices(
            mapOf("a" to mapOf(vectorDir to listOf(remote(vectorDir, "north", dir = true)), "$vectorDir/north" to listOf(remote("$vectorDir/north", "a.map", 10)))),
        )
        val vm = viewModel(devices, FakeWorkspace(), RecordingScheduler())
        vm.checkDeviceMaps()
        assertEquals(mapOf("vector/north" to 10L), vm.state.value.deviceMaps!!.sets)
    }

    @Test
    fun aMapOnTheDeviceWithoutItsThemeIsOnlyPartlyThere() = runTest {
        val vectorDir = MapType.Vector.remoteDirectory
        val rasterDir = MapType.Raster.remoteDirectory
        val devices = FakeDevices(
            mapOf(
                "a" to mapOf(
                    vectorDir to listOf(remote(vectorDir, "India_latest.map", 100), remote(vectorDir, "symbols", dir = true)),
                    "$vectorDir/symbols" to listOf(remote("$vectorDir/symbols", "bank.svg", 1)),
                    rasterDir to listOf(remote(rasterDir, "Delhi.mbtiles", 40), remote(rasterDir, "Delhi.json", 1)),
                ),
            ),
        )
        val vm = viewModel(devices, FakeWorkspace(listOf(smartNavMaps)), RecordingScheduler())
        vm.checkDeviceMaps()
        val device = vm.state.value.deviceMaps!!
        assertEquals(mapOf("vector/India_latest" to 100L, "vector/symbols" to 1L, "raster/Delhi" to 41L), device.sets)
        val presence = vm.state.value.mapSets.associate { it.key to device.presence(it) }
        assertEquals(MapPresence.Partly, presence["vector/India_latest"])
        assertEquals(MapPresence.OnDevice, presence["vector/symbols"])
        assertEquals(MapPresence.OnDevice, presence["raster/Delhi"])
        assertEquals(MapPresence.Missing, presence["raster/SOUTH_AF_raster"])
    }

    @Test
    fun uploadingAMapSendsItsFileAndCompanionsToTheSamePlacesOnTheDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(smartNavMaps)), scheduler)
        vm.toggleMapSet("vector/India_latest")
        vm.uploadMapSets()
        val vectorDir = MapType.Vector.remoteDirectory
        assertEquals(
            setOf(
                TransferRequest.SendFile("/ws/maps/vector/India_latest.map", vectorDir, "India_latest.map"),
                TransferRequest.SendFile("/ws/maps/vector/India_latest.xml", vectorDir, "India_latest.xml"),
                TransferRequest.SendFile("/ws/maps/vector/India_latest.sqlite", vectorDir, "India_latest.sqlite"),
                TransferRequest.SendFile("/ws/maps/vector/India_latest-gh/nodes", "$vectorDir/India_latest-gh", "nodes"),
                TransferRequest.SendFile("/ws/maps/vector/India_latest-gh/edges", "$vectorDir/India_latest-gh", "edges"),
            ),
            scheduler.on("a").toSet(),
        )
    }

    @Test
    fun onlyTickedPackagesWithStagedFilesArePushed() = runTest {
        val app = LocalFolder("updateApp", "/ws/updateApp", listOf(LocalFile("", "app.apk", "/ws/updateApp/app.apk")))
        val os = LocalFolder("updateOs", "/ws/updateOs", listOf(LocalFile("", ".keep", "/ws/updateOs/.keep")))
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(app, os)), scheduler)
        assertEquals(1, vm.state.value.stagedFiles(SmartNavPackage.App))
        assertEquals(0, vm.state.value.stagedFiles(SmartNavPackage.Os))
        vm.pushSelectedPackages()
        assertEquals(listOf<TransferRequest>(TransferRequest.SendFile("/ws/updateApp/app.apk", "/sdcard/updateApp", "app.apk")), scheduler.on("a"))
    }

    @Test
    fun pushingWithNothingStagedExplainsWhy() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.pushSelectedPackages()
        assertTrue(scheduler.requests.isEmpty())
        assertEquals(uiText(Res.string.smartnav_nothing_staged), vm.state.value.error)
    }

    @Test
    fun addingAPackageFileCopiesItIntoThatPackagesWorkspaceFolder() = runTest {
        val workspace = FakeWorkspace()
        val vm = viewModel(FakeDevices(emptyMap()), workspace, RecordingScheduler())
        vm.addPackageFile(SmartNavPackage.App)
        assertEquals(listOf("/picked/app.apk" to "/ws/updateApp"), workspace.copies)
    }

    @Test
    fun credentialsKnowWhenTheyStillHoldTheDefaults() = runTest {
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), RecordingScheduler())
        assertTrue(vm.state.value.credentialsAreDefaults)
        vm.updateCredential(SmartNavCredential.Password, "s3cret")
        assertTrue(!vm.state.value.credentialsAreDefaults)
        vm.resetCredentials()
        assertTrue(vm.state.value.credentialsAreDefaults)
    }

    @Test
    fun aMapUploadToADeviceThatIsTransferringAsksToQueueOrClose() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(smartNavMaps)), scheduler)
        // Something is already running on the device.
        scheduler.enqueue("a", TransferRequest.SendFile("/l/big", "/r", "big"))
        vm.toggleMapSet("vector/India_latest")

        vm.uploadMapSets()
        val alert = assertIs<SmartNavConfirmation.TransferInProgress>(vm.state.value.confirmation)
        assertEquals(Res.string.smartnav_action_map_upload, alert.action)
        assertEquals(1, scheduler.requests.size, "nothing is queued until a choice is made")

        vm.resolveTransferInProgress(addToQueue = false)
        assertNull(vm.state.value.confirmation)
        assertEquals(1, scheduler.requests.size)

        vm.uploadMapSets()
        vm.resolveTransferInProgress(addToQueue = true)
        assertTrue(scheduler.on("a").any { it is TransferRequest.SendFile && it.fileName == "India_latest.map" })
    }

    @Test
    fun aMapUploadDoesntAskOnceTheEarlierTransferHasFinished() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(listOf(smartNavMaps)), scheduler)
        scheduler.enqueue("a", TransferRequest.SendFile("/l/big", "/r", "big"))
        scheduler.finishAll()
        vm.toggleMapSet("vector/India_latest")
        vm.uploadMapSets()
        assertNull(vm.state.value.confirmation)
        assertTrue(scheduler.on("a").any { it is TransferRequest.SendFile && it.fileName == "India_latest.map" })
    }
}
