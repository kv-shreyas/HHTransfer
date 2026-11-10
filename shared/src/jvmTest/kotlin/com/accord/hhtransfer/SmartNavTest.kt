package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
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
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.smartnav.ConflictChoice
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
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

/** Phones whose file trees map a folder path to the entries in it, one tree per device. */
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
        items.value = items.value + TransferItem(id, deviceId, "Phone $deviceId", request)
        return id
    }
    fun on(deviceId: String) = requests.filter { it.first == deviceId }.map { it.second }

    /** Marks every queued transfer as finished, at [finishedAt]. */
    fun finishAll(status: TransferStatus = TransferStatus.Completed(1), finishedAt: Long = 1_000) {
        items.value = items.value.map { it.copy(status = status, finishedAtEpochMs = finishedAt) }
    }
}

private class SmartNavConnections(vararg connectedIds: String) : ConnectionRepository {
    override val devices = MutableStateFlow(connectedIds.map(::connectedPhone))
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

private fun connectedPhone(id: String) = UsbDevice(id, "Phone $id", false, ConnectionState.Connected)

private val passwordFolder = LocalFolder(
    "password",
    "/ws/password",
    listOf(LocalFile("", "password.txt", "/ws/password/password.txt"), LocalFile("", "kmmpassword.txt", "/ws/password/kmmpassword.txt")),
)
private val mapsFolder = LocalFolder("maps", "/ws/maps", listOf(LocalFile("vector", "a.map", "/ws/maps/vector/a.map")))
private val updateFolder = LocalFolder("updateApp", "/ws/updateApp", listOf(LocalFile("", "app.apk", "/ws/updateApp/app.apk")))

/** A phone that already has password.txt. */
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
        FolderPicker(), scheduler, connections,
    )

    @Test
    fun updateFoldersGoToSdcardAndEverythingElseToTheAppRoot() {
        assertEquals("/sdcard", SmartNavLayout.remoteParentFor("updateApp"))
        assertEquals("/sdcard", SmartNavLayout.remoteParentFor("updateOs"))
        assertEquals(ROOT, SmartNavLayout.remoteParentFor("maps"))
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
        connections.devices.value = listOf(connectedPhone("a"), connectedPhone("b"), connectedPhone("c"))
        assertEquals(setOf("a", "c"), vm.state.value.targetDeviceIds)

        connections.devices.value = listOf(connectedPhone("b"), connectedPhone("c"))
        assertEquals(setOf("c"), vm.state.value.targetDeviceIds, "an unplugged phone stops being a target")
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
        assertEquals(mapOf("Phone a" to mapOf("$ROOT/password" to listOf("password.txt"))), confirmation.conflicts)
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
        assertTrue(vm.state.value.error!!.contains("Phone b"))
    }

    @Test
    fun editedCredentialIsUploadedToThePasswordFolder() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Kmm, "new-secret")
        vm.uploadCredentials(listOf(SmartNavCredential.Kmm))
        assertEquals(
            listOf<TransferRequest>(TransferRequest.SendFile("/tmp/kmmpassword.txt", SmartNavCredential.REMOTE_DIRECTORY, "kmmpassword.txt")),
            scheduler.on("a"),
        )
    }

    @Test
    fun blankCredentialIsRejectedBeforeAnythingIsQueued() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler)
        vm.updateCredential(SmartNavCredential.Password, "")
        vm.uploadCredentials()
        assertTrue(scheduler.requests.isEmpty())
        assertTrue(vm.state.value.error!!.contains("Password"))
    }

    @Test
    fun logsFromSeveralDevicesGoIntoOneFolderPerDevice() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(emptyMap()), FakeWorkspace(), scheduler, SmartNavConnections("a", "b"))
        vm.downloadLogs(SmartNavLog.Dev)
        assertEquals(
            listOf<TransferRequest>(TransferRequest.FetchDirectory(SmartNavLog.Dev.remotePath, "/save/Phone_a", "devLogs")),
            scheduler.on("a"),
        )
        assertEquals("/save/Phone_b", (scheduler.on("b").single() as TransferRequest.FetchDirectory).localDirectory)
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
    fun storageIsReportedPerDeviceIncludingOnesThatFail() = runTest {
        val devices = FakeDevices(mapOf("a" to mapOf(ROOT to listOf(remote(ROOT, "f.txt", 9))))).apply {
            failing["b"] = HostError.ConnectionLost()
        }
        val vm = viewModel(devices, FakeWorkspace(), RecordingScheduler(), SmartNavConnections("a", "b"))
        vm.calculateStorage()
        val storage = vm.state.value.storage
        assertEquals(9L, storage.getValue("a").report!!.totalBytes)
        assertNull(storage.getValue("b").report)
        assertEquals("The connection to the device was lost.", storage.getValue("b").error)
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
        scheduler.finishAll(TransferStatus.Failed("boom"))
        assertEquals(TaskState.Failed(1, 1), vm.state.value.task(SmartNavTask.Clone))
    }

    @Test
    fun checkingFirstReportsConflictsWithoutQueueingAnything() = runTest {
        val scheduler = RecordingScheduler()
        val vm = viewModel(FakeDevices(mapOf("a" to hasPassword)), FakeWorkspace(listOf(passwordFolder)), scheduler)
        vm.checkCloneConflicts()
        assertTrue(scheduler.requests.isEmpty())
        assertNull(vm.state.value.confirmation)
        assertTrue(vm.state.value.message!!.startsWith("1 file already exists"))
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
        assertEquals(setOf("vector/north", "raster/sat"), vm.state.value.selectedMapSets, "new sets start ticked")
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
        assertTrue(vm.state.value.error!!.contains("staged"))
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
}
