package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BistCheck
import com.accord.hhtransfer.domain.model.BistOutcome
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.BistResult
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.BoundingBox
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.DatabaseReadFailure
import com.accord.hhtransfer.domain.model.DatabaseReadStep
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.ExpectedVersions
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.StagedFileIssue
import com.accord.hhtransfer.domain.model.StagedGroup
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.VerificationSources
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.VerificationExportMode
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.domain.model.VerificationRecord
import com.accord.hhtransfer.domain.model.VerificationSheet
import com.accord.hhtransfer.domain.model.VersionCheck
import com.accord.hhtransfer.domain.model.BistVerification
import com.accord.hhtransfer.domain.model.DeviceVerification
import com.accord.hhtransfer.domain.model.VersionField
import com.accord.hhtransfer.domain.model.ZoneParameters
import com.accord.hhtransfer.domain.repository.BistRepository
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository
import com.accord.hhtransfer.domain.repository.VerificationPreferencesRepository
import com.accord.hhtransfer.domain.repository.VerificationWorkbookRepository
import com.accord.hhtransfer.domain.usecase.CheckStagedDatabaseOnDeviceUseCase
import com.accord.hhtransfer.domain.usecase.ExportVerificationUseCase
import com.accord.hhtransfer.domain.usecase.CheckStagedFilesOnDeviceUseCase
import com.accord.hhtransfer.domain.usecase.FetchDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.FindStagedFilesUseCase
import com.accord.hhtransfer.domain.usecase.LoadVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.LoadVerificationRunningFileUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationRunningFileUseCase
import com.accord.hhtransfer.domain.usecase.VerifyDeviceUseCase
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.tools.LiveRead
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private fun info(os: String? = "SN.2026.06", smartNav: String? = "3.1.0", firmware: String? = "4.0.7") = DeviceInfo(
    smartNavVersion = smartNav,
    osVersion = os,
    firmwareVersion = firmware,
    serialNumber = "SN123",
    battery = BatteryInfo(82, BatteryStatus.Charging, BatteryHealth.Good, 10_000),
)

private class DeviceVersions(val replies: Map<String, Result<DeviceInfo>>) : DeviceInfoRepository {
    val asked = mutableListOf<String>()
    override suspend fun deviceInfo(deviceId: String): Result<DeviceInfo> {
        asked += deviceId
        return replies[deviceId] ?: Result.failure(HostError.ConnectionLost())
    }
}

private class SavedPlan(var saved: VerificationPlan? = null, var running: String? = null) : VerificationPreferencesRepository {
    override fun plan() = saved
    override fun savePlan(plan: VerificationPlan) {
        saved = plan
    }
    override fun runningFile() = running
    override fun saveRunningFile(path: String) {
        running = path
    }
}

/** A workbook on disk by path: its rows, header first. */
private class Workbooks(val files: MutableMap<String, List<List<String>>> = mutableMapOf()) : VerificationWorkbookRepository {
    var unreadable: String? = null
    override suspend fun read(path: String): Result<List<List<String>>?> =
        if (path == unreadable) Result.failure(HostError.Invalid(ValidationProblem.WorkbookUnreadable(path))) else Result.success(files[path])
    override suspend fun write(path: String, rows: List<List<String>>): Result<Unit> {
        files[path] = rows
        return Result.success(Unit)
    }
}

/** A device's folders: the files in each with their sizes, by path. A folder not in it isn't on the device; [lost] the device gone. */
private class DeviceFolders(val folders: Map<String, Map<String, Long>> = emptyMap()) : RemoteFileRepository {
    var lost = false
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> = when {
        lost -> Result.failure(HostError.ConnectionLost())
        path !in folders -> Result.failure(HostError.Unexpected(IllegalStateException("no folder $path")))
        else -> Result.success(folders.getValue(path).map { (name, size) -> RemoteFile(name, "$path/$name", false, size, 0) })
    }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}

/** This computer's folders: the ones directly inside each root. A root not in it is empty. */
private class Staging(val roots: Map<String, List<LocalFolder>> = emptyMap()) : LocalWorkspaceRepository {
    override suspend fun listFolders(root: String) = Result.success(roots[root].orEmpty())
    override suspend fun readFolder(path: String): Result<LocalFolder> = Result.failure(HostError.Unexpected(IllegalStateException(path)))
    override suspend fun existing(root: String, files: List<WorkspaceFile>) = emptyList<String>()
    override suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean) = Result.success(Unit)
    override suspend fun writeTemporary(fileName: String, contents: String) = Result.success(fileName)
    override suspend fun copyInto(sourcePath: String, directory: String) = Result.success(Unit)
}

private val SOURCES = VerificationSources("/ws", "/work")

private fun verifier(
    devices: DeviceInfoRepository,
    bist: BistRepository,
    staging: Staging = Staging(),
    folders: DeviceFolders = DeviceFolders(),
    databases: Databases = Databases(),
    fetches: DatabaseFetches = DatabaseFetches(),
    cache: CacheFiles = CacheFiles(),
) = VerifyDeviceUseCase(
    devices, bist, FindStagedFilesUseCase(staging), CheckStagedFilesOnDeviceUseCase(folders),
    CheckStagedDatabaseOnDeviceUseCase(FetchDeviceDatabaseUseCase(fetches, cache), databases, databases, cache, CACHE),
)

private const val CACHE = "/cache"

/** What each database holds, by path; one [failing] fails so, and a path in neither can't be read. Nothing is written. */
private class Databases(
    val byPath: Map<String, Pair<NavigationData, SmartNavExtras>> = emptyMap(),
    val failing: Map<String, Throwable> = emptyMap(),
) : NavigationDataRepository, SmartNavExtrasRepository {
    private fun <T> read(path: String, part: (Pair<NavigationData, SmartNavExtras>) -> T): Result<T> =
        failing[path]?.let { Result.failure(it) } ?: byPath[path]?.let { Result.success(part(it)) } ?: Result.failure(HostError.NoDatabase(path))

    override suspend fun load(dbPath: String) = read(dbPath) { it.first }
    override suspend fun loadExtras(dbPath: String) = read(dbPath) { it.second }

    override suspend fun createEmpty(dbPath: String): Result<Unit> = error("read only")
    override suspend fun saveWaypoint(dbPath: String, waypoint: Waypoint): Result<Waypoint> = error("read only")
    override suspend fun deleteWaypoints(dbPath: String, ids: Collection<Long>): Result<Unit> = error("read only")
    override suspend fun saveRoute(dbPath: String, route: NavRoute, stops: List<RouteStop>): Result<NavRoute> = error("read only")
    override suspend fun deleteRoutes(dbPath: String, ids: Collection<Long>): Result<Unit> = error("read only")
    override suspend fun importDatabase(sourcePath: String, dbPath: String, deleteSource: Boolean): Result<Unit> = error("read only")
    override suspend fun prepareForDevice(dbPath: String): Result<String> = error("read only")
    override suspend fun mergeInto(sourcePath: String, targetPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long>): Result<MergeSummary> =
        error("read only")
    override suspend fun saveZone(dbPath: String, zone: ProjectionZone): Result<ProjectionZone> = error("read only")
    override suspend fun deleteZones(dbPath: String, ids: Collection<Long>): Result<Unit> = error("read only")
    override suspend fun saveIgrsZone(dbPath: String, zone: IgrsZone): Result<IgrsZone> = error("read only")
    override suspend fun deleteIgrsZones(dbPath: String, ids: Collection<Long>): Result<Unit> = error("read only")
    override suspend fun deleteMessages(dbPath: String, textIds: Collection<Long>): Result<Unit> = error("read only")
}

/** A database holding [waypoints], [routes], [zones] and [igrs], by name. */
private fun database(waypoints: List<String> = emptyList(), routes: List<String> = emptyList(), zones: List<String> = emptyList(), igrs: List<String> = emptyList()) =
    NavigationData(waypoints.map { Waypoint(name = it, latitude = 0.0, longitude = 0.0) }, routes.map { NavRoute(name = it, waypointIds = emptyList()) }) to
        SmartNavExtras(zones.map { ProjectionZone(name = it, parameters = ZoneParameters()) }, igrs.map { IgrsZone(name = it, parameters = ZoneParameters(), bounds = BoundingBox(0.0, 0.0, 1.0, 1.0)) })

/** Fetches every device's database, or none when [failing]; [fetched] are the devices asked. */
private class DatabaseFetches(var failing: Boolean = false) : FileTransferRepository {
    val fetched = mutableListOf<String>()
    override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        fetched += deviceId
        return if (failing) Result.failure(HostError.ConnectionLost()) else Result.success(Unit)
    }
    override fun cancelActive(deviceId: String) = Unit
}

/** This computer's temporary files: only what is deleted. */
private class CacheFiles : LocalFileRepository {
    val deleted = mutableListOf<String>()
    override suspend fun list(directory: String) = Result.success(emptyList<FileEntry>())
    override suspend fun createFolder(path: String) = Result.success(Unit)
    override suspend fun rename(path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(path: String): Result<Unit> { deleted += path; return Result.success(Unit) }
}

/** Every save dialog answers with the name typed: [typed], or the one suggested. */
private class Picker(var typed: String? = null) : LocalPathPicker {
    val asked = mutableListOf<String>()
    override suspend fun pickFile(): LocalPath? = null
    override suspend fun pickDirectory(): LocalPath? = null
    override suspend fun pickSaveLocation(suggestedName: String): LocalPath {
        asked += "save"
        return at(typed ?: suggestedName)
    }
    override suspend fun pickFileToAddTo(suggestedName: String): LocalPath {
        asked += "addTo"
        return at(typed ?: suggestedName)
    }
    private fun at(name: String) = LocalPath("/home/me/$name", name)
}

private object Clock : DisplayFormatter {
    override fun size(bytes: Long) = "$bytes B"
    override fun duration(millis: Long) = "$millis ms"
    override fun date(epochMs: Long) = "t$epochMs"
}

private val healthy = BistReport(listOf(BistResult(BistCheck.GnssReceiver, BistOutcome.Healthy), BistResult(BistCheck.Ram, BistOutcome.Unknown)))
private val faulty = BistReport(listOf(BistResult(BistCheck.AntennaStatus, BistOutcome.Short)))

/** BIST on each device: [reports] by device id; a device not in it can't run BIST. */
private class VerifyBist(val reports: Map<String, BistReport> = emptyMap()) : BistRepository {
    val runs = mutableListOf<String>()
    override suspend fun runBist(deviceId: String): Result<BistReport> {
        runs += deviceId
        return reports[deviceId]?.let { Result.success(it) } ?: Result.failure(HostError.ConnectionLost())
    }
}

/** Versions only, as the version checks are tested on their own. */
private fun versions(expected: ExpectedVersions) = VerificationPlan(expected, stagedFiles = false, bist = false)

private fun device(id: String) = UsbDevice(id, "Device $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class VerificationToolTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        devices: DeviceInfoRepository,
        saved: SavedPlan = SavedPlan(VerificationPlan(stagedFiles = false, bist = false)),
        bist: VerifyBist = VerifyBist(),
        workbooks: Workbooks = Workbooks(),
        picker: Picker = Picker(),
    ) = VerificationToolViewModel(
        verifier(devices, bist), LoadVerificationPlanUseCase(saved), SaveVerificationPlanUseCase(saved),
        ExportVerificationUseCase(workbooks), LoadVerificationRunningFileUseCase(saved), SaveVerificationRunningFileUseCase(saved),
        picker, Clock,
    ) { 5_000L }

    @Test
    fun aDevicePassesWhenEveryVersionGivenMatchesSpacesAndCaseAside() = runTest {
        val verify = verifier(DeviceVersions(mapOf("a" to Result.success(info()))), VerifyBist())
        val result = verify("a", versions(ExpectedVersions(os = " sn.2026.06 ", smartNav = "3.1.0", firmware = "4.0.7")), SOURCES).getOrThrow()
        assertTrue(result.passed)
        assertEquals("SN123", result.serialNumber)
        assertEquals(VersionField.entries, result.checks.map { it.field })
    }

    @Test
    fun aBlankVersionIsNotCheckedAndAMismatchOrUnreadVersionFails() = runTest {
        val verify = verifier(DeviceVersions(mapOf("a" to Result.success(info(firmware = null)))), VerifyBist())

        val onlyApp = verify("a", versions(ExpectedVersions(smartNav = "3.1.0")), SOURCES).getOrThrow()
        assertEquals(listOf(VersionField.SmartNav), onlyApp.checks.map { it.field })
        assertTrue(onlyApp.passed)

        val wrong = verify("a", versions(ExpectedVersions(smartNav = "3.2.0", firmware = "4.0.7")), SOURCES).getOrThrow()
        assertFalse(wrong.passed)
        assertEquals(2, wrong.failures)
        assertNull(wrong.checks.single { it.field == VersionField.Firmware }.actual)
    }

    @Test
    fun withNoVersionGivenAndBistOffNothingIsAsked() = runTest {
        val devices = DeviceVersions(mapOf("a" to Result.success(info())))
        val bist = VerifyBist()
        val error = verifier(devices, bist)("a", versions(ExpectedVersions(os = "  ")), SOURCES).exceptionOrNull()
        assertEquals(ValidationProblem.NoExpectedVersions, assertIs<HostError.Invalid>(error).problem)
        assertTrue(devices.asked.isEmpty())
        assertTrue(bist.runs.isEmpty())
    }

    @Test
    fun bistHasNoExpectedValueAndPassesOnlyWithNoFault() = runTest {
        val devices = DeviceVersions(mapOf("a" to Result.success(info()), "b" to Result.success(info()), "c" to Result.success(info())))
        val verify = verifier(devices, VerifyBist(mapOf("a" to healthy, "b" to faulty)))
        val bistOnly = VerificationPlan(stagedFiles = false, bist = true)

        val a = verify("a", bistOnly, SOURCES).getOrThrow()
        assertTrue(a.passed, "an Unknown check isn't a fault")
        assertTrue(a.checks.isEmpty())
        assertEquals("SN123", a.serialNumber, "the serial is read even with BIST alone")

        val b = verify("b", VerificationPlan(ExpectedVersions(smartNav = "3.1.0"), stagedFiles = false, bist = true), SOURCES).getOrThrow()
        assertTrue(b.checks.single().passed)
        assertEquals(false, b.bist?.passed)
        assertFalse(b.passed, "an unhealthy BIST fails the device even when its versions match")
        assertEquals(1, b.failures)

        val c = verify("c", bistOnly, SOURCES).getOrThrow()
        assertNull(c.bist?.report, "a BIST that can't run fails just that check")
        assertFalse(c.passed)
    }

    @Test
    fun verifyChecksEachDeviceSavesTheVersionsAndCountsPassedAndFailed() = runTest {
        val saved = SavedPlan(VerificationPlan(stagedFiles = false, bist = false))
        val devices = DeviceVersions(
            mapOf(
                "a" to Result.success(info()),
                "b" to Result.success(info(smartNav = "3.0.9")),
                "c" to Result.failure(HostError.ConnectionLost()),
            ),
        )
        val vm = viewModel(devices, saved)
        val targets = listOf(device("a"), device("b"), device("c"))

        vm.verify(targets, SOURCES)
        assertTrue(devices.asked.isEmpty(), "nothing is checked before a version is entered (BIST off)")

        vm.setExpected(VersionField.SmartNav, "3.1.0")
        vm.verify(targets, SOURCES)

        val ui = vm.state.value
        assertEquals(versions(ExpectedVersions(smartNav = "3.1.0")), saved.saved)
        assertEquals(true, ui.resultOf("a")?.passed)
        assertEquals(false, ui.resultOf("b")?.passed)
        assertIs<LiveRead.Failed>(ui.runs["c"])
        assertEquals(1, ui.passedOf(targets))
        assertEquals(2, ui.failedOf(targets))
        assertFalse(ui.isOutdated)

        vm.setExpected(VersionField.SmartNav, "3.2.0")
        assertTrue(vm.state.value.isOutdated)
    }

    @Test
    fun theSavedVersionsAreLoadedAndADeviceTickedLaterIsCheckedAgainstTheLastVerify() = runTest {
        val devices = DeviceVersions(mapOf("a" to Result.success(info()), "b" to Result.success(info())))
        val vm = viewModel(devices, SavedPlan(versions(ExpectedVersions(os = "SN.2026.06"))))
        assertEquals("SN.2026.06", vm.state.value.plan.versions.os)

        vm.verifyNew(listOf(device("a")), SOURCES)
        assertTrue(devices.asked.isEmpty(), "ticking checks nothing before the first Verify")

        vm.verify(listOf(device("a")), SOURCES)
        vm.verifyNew(listOf(device("a"), device("b")), SOURCES)
        assertEquals(listOf("a", "b"), devices.asked)
        assertEquals(true, vm.state.value.resultOf("b")?.passed)
    }

    @Test
    fun bistIsOnAtFirstAndTurningItOffIsSaved() = runTest {
        val saved = SavedPlan()
        val bist = VerifyBist(mapOf("a" to healthy))
        val vm = viewModel(DeviceVersions(emptyMap()), saved, bist)
        assertTrue(vm.state.value.plan.bist)
        assertTrue(vm.state.value.canVerify, "BIST alone is something to check")

        vm.verify(listOf(device("a")), SOURCES)
        val a = vm.state.value.resultOf("a")
        assertEquals(true, a?.passed, "with BIST alone, a device whose details can't be read is still tested")
        assertNull(a?.serialNumber)

        vm.setBist(false)
        assertTrue(vm.state.value.canVerify, "staged files are still checked")
        vm.setStagedFiles(false)
        assertFalse(vm.state.value.canVerify)
        vm.setExpected(VersionField.Os, "SN.2026.06")
        vm.verify(emptyList(), SOURCES)
        assertEquals(VerificationPlan(), saved.saved, "only Verify saves")
    }

    @Test
    fun theSheetHasARowPerSerialWithFailuresMarkedFirstAndHighlighted() {
        val good = VerificationRecord("Unit 1", "t1", DeviceVerification(listOf(VersionCheck(VersionField.SmartNav, "3.1.0", "3.1.0")), BistVerification(healthy), "SN1"))
        val bad = VerificationRecord(
            "Unit 2", "t2",
            DeviceVerification(listOf(VersionCheck(VersionField.SmartNav, "3.1.0", "3.0.9")), BistVerification(faulty), "SN2"),
        )
        val rows = VerificationSheet.rowsOf(listOf(good, bad))

        assertEquals(VerificationSheet.HEADER, rows.first())
        assertEquals(listOf("SN2", "SN1"), rows.drop(1).map { it[0] }, "failed rows first")
        assertEquals(
            listOf("SN2", "Unit 2", "t2", "FAILED", "SmartNav app version, BIST", "Not checked", "FAILED: 3.0.9 (expected 3.1.0)", "Not checked", "Not checked", "Not checked", "Not checked", "FAILED: Unhealthy (1 problem)"),
            rows[1],
        )
        assertEquals(listOf("SN1", "Unit 1", "t1", "PASSED", "", "Not checked", "3.1.0", "Not checked", "Not checked", "Not checked", "Not checked", "Healthy"), rows[2])
        val highlighted = rows[1].withIndex().filter { (c, text) -> VerificationSheet.isFailed(c, text) }.map { it.index }
        assertEquals(listOf(3, 4, 6, 11), highlighted)
        assertTrue(rows[2].withIndex().none { (c, text) -> VerificationSheet.isFailed(c, text) })
    }

    @Test
    fun theRunningFileIsChosenOnceAndKeepsEveryDeviceUpdatingOnesVerifiedAgain() = runTest {
        val saved = SavedPlan(VerificationPlan(ExpectedVersions(smartNav = "3.1.0"), stagedFiles = false, bist = false))
        val workbooks = Workbooks()
        val picker = Picker(typed = "results")
        val devices = DeviceVersions(mapOf("a" to Result.success(info()), "b" to Result.success(info().copy(serialNumber = "SN456", smartNavVersion = "3.0.9"))))
        val vm = viewModel(devices, saved, workbooks = workbooks, picker = picker)

        vm.verify(listOf(device("a")), SOURCES)
        vm.exportToRunningFile(listOf(device("a")))
        assertEquals("/home/me/results.xlsx", saved.running, "the name typed gets .xlsx")
        assertEquals("results.xlsx", vm.state.value.runningFileName)

        vm.verify(listOf(device("a"), device("b")), SOURCES)
        vm.exportToRunningFile(listOf(device("a"), device("b")))
        assertEquals(listOf("addTo"), picker.asked, "the running file is asked for only the first time")

        val rows = workbooks.files.getValue("/home/me/results.xlsx")
        assertEquals(listOf("SN456", "SN123"), rows.drop(1).map { it[0] }, "one row per serial, SN123 not repeated")
        assertEquals(2, VerificationSheet.deviceCount(rows))
        assertTrue(vm.state.value.message != null)
    }

    @Test
    fun aNewFileHoldsOnlyTheseResultsAndAnUnreadableRunningFileIsLeftAlone() = runTest {
        val workbooks = Workbooks(mutableMapOf("/home/me/old.xlsx" to listOf(VerificationSheet.HEADER, listOf("SN9", "Unit 9"))))
        val export = ExportVerificationUseCase(workbooks)
        val record = VerificationRecord("Unit 1", "t1", DeviceVerification(emptyList(), BistVerification(healthy), "SN1"))

        assertEquals(2, export("/home/me/old.xlsx", listOf(record), VerificationExportMode.AddToRunningFile).getOrThrow())
        assertEquals(1, export("/home/me/new.xlsx", listOf(record), VerificationExportMode.NewFile).getOrThrow())

        workbooks.unreadable = "/home/me/old.xlsx"
        val before = workbooks.files.getValue("/home/me/old.xlsx")
        assertTrue(export("/home/me/old.xlsx", listOf(record), VerificationExportMode.AddToRunningFile).isFailure)
        assertEquals(before, workbooks.files.getValue("/home/me/old.xlsx"))
    }

    @Test
    fun theStagedDatabaseMapsAndPasswordsMustBeOnTheDeviceAtTheSameSize() = runTest {
        val app = SmartNavLayout.APP_ROOT
        val staging = Staging(
            mapOf(
                "/ws" to listOf(
                    LocalFolder("maps", "/ws/maps", listOf(LocalFile("vector", "india.map", "/ws/maps/vector/india.map", 500), LocalFile("raster", ".keep", "/ws/maps/raster/.keep"))),
                    LocalFolder("password", "/ws/password", listOf(LocalFile("", "password.txt", "/ws/password/password.txt", 6))),
                    LocalFolder("updateApp", "/ws/updateApp", listOf(LocalFile("", "smartnav_update.apk", "/ws/updateApp/smartnav_update.apk", 9000))),
                ),
                "/work" to listOf(LocalFolder("database", "/work/database", listOf(LocalFile("", "smartnav.db", "/work/database/smartnav.db", 4096)))),
            ),
        )
        val folders = DeviceFolders(
            mapOf(
                SmartNavDatabase.REMOTE_DIRECTORY to mapOf("smartnav.db" to 4096L),
                "$app/maps/vector" to mapOf("india.map" to 499L),
                "$app/password" to emptyMap(),
            ),
        )
        val data = database(waypoints = listOf("Alpha", "Bravo"), routes = listOf("Patrol"))
        val databases = Databases(mapOf("/work/database/smartnav.db" to data, DeviceDataLayout.deviceCopy(CACHE, "a") to data))
        val verify = verifier(DeviceVersions(mapOf("a" to Result.success(info()))), VerifyBist(), staging, folders, databases)
        val stagedOnly = VerificationPlan(stagedFiles = true, bist = false)

        val result = verify("a", stagedOnly, VerificationSources("/ws", "/work")).getOrThrow()
        val staged = assertNotNull(result.staged)
        assertEquals(listOf(StagedGroup.Database, StagedGroup.Maps, StagedGroup.Password), staged.files.map { it.group }, "no keep markers, no update packages")
        assertTrue(staged.passed(StagedGroup.Database))
        assertEquals(499L, staged.problemsIn(StagedGroup.Maps)?.single()?.deviceSizeBytes, "a map of another size doesn't match")
        assertTrue(staged.problemsIn(StagedGroup.Password)?.single()?.isMissing == true)
        assertFalse(result.passed)
        assertEquals(1, result.failures, "the staged files are one check")

        val row = VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", result)))[1]
        assertEquals("Maps, Password", row[4])
        assertEquals("All 3 present (waypoints 2, routes 1, grid zones 0, IGRS zones 0)", row[8])
        assertEquals("FAILED: 1 of 1 not matching (india.map: 499 bytes on device, 500 staged)", row[9])
        assertEquals("FAILED: 1 of 1 not matching (password.txt: missing)", row[10])

        assertTrue(verify("a", stagedOnly, VerificationSources("/empty", "/none")).getOrThrow().passed, "nothing staged is nothing missing")

        folders.lost = true
        val lost = verify("a", stagedOnly, VerificationSources("/ws", "/work")).getOrThrow()
        assertNull(lost.staged?.problems, "a device that stops answering can't be checked")
        assertFalse(lost.passed)
    }

    @Test
    fun anEmptyFileNeverPassesEvenWhenTheStagedOneIsEmptyToo() = runTest {
        val app = SmartNavLayout.APP_ROOT
        val staging = Staging(
            mapOf(
                "/ws" to listOf(
                    LocalFolder(
                        "maps", "/ws/maps",
                        listOf(LocalFile("vector", "india.map", "/ws/maps/vector/india.map", 500), LocalFile("vector", "blank.map", "/ws/maps/vector/blank.map", 0)),
                    ),
                ),
            ),
        )
        val folders = DeviceFolders(mapOf("$app/maps/vector" to mapOf("india.map" to 0L, "blank.map" to 0L)))
        val verify = verifier(DeviceVersions(mapOf("a" to Result.success(info()))), VerifyBist(), staging, folders)

        val result = verify("a", VerificationPlan(stagedFiles = true, bist = false), SOURCES).getOrThrow()
        val problems = assertNotNull(result.staged?.problemsIn(StagedGroup.Maps))
        assertEquals(listOf("india.map", "blank.map"), problems.map { it.file.fileName })
        assertTrue(problems.all { it.issue == StagedFileIssue.Empty })
        assertFalse(result.passed)
        assertEquals(
            "FAILED: 2 of 2 not matching (india.map: empty (0 bytes on device, 500 staged); blank.map: empty (0 bytes on device, 0 staged))",
            VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", result)))[1][9],
        )
    }

    @Test
    fun everyStagedWaypointRouteAndZoneMustBeInTheDevicesDatabaseWhateverItsSize() = runTest {
        val staging = Staging(mapOf("/work" to listOf(LocalFolder("database", "/work/database", listOf(LocalFile("", "smartnav.db", "/work/database/smartnav.db", 4096))))))
        val folders = DeviceFolders(mapOf(SmartNavDatabase.REMOTE_DIRECTORY to mapOf("smartnav.db" to 8192L)))
        val deviceCopy = DeviceDataLayout.deviceCopy(CACHE, "a")
        val staged = database(waypoints = listOf("Alpha", "Bravo", " alpha ", ""), routes = listOf("Patrol"), zones = listOf("Grid 43"), igrs = listOf("IGRS North"))
        val stagedOnly = VerificationPlan(stagedFiles = true, bist = false)
        val devices = DeviceVersions(mapOf("a" to Result.success(info())))

        val more = database(waypoints = listOf("ALPHA", "Bravo", "Charlie"), routes = listOf("Patrol", "Return"), zones = listOf("grid 43"), igrs = listOf("IGRS North"))
        val cache = CacheFiles()
        val present = verifier(devices, VerifyBist(), staging, folders, Databases(mapOf("/work/database/smartnav.db" to staged, deviceCopy to more)), cache = cache)
        val passing = present("a", stagedOnly, SOURCES).getOrThrow()
        assertTrue(passing.passed, "another size and more on the device, but every staged item is there, by name in any case")
        assertEquals(listOf(2, 1, 1, 1), passing.staged?.database?.items?.map { it.staged }, "a repeat or a blank name is left out")
        assertTrue(DeviceDataLayout.deviceFolder(CACHE, "a") in cache.deleted, "the fetched copy is deleted once read")

        val fewer = database(waypoints = listOf("Alpha"), routes = listOf("Patrol"), igrs = listOf("IGRS North"))
        val result = verifier(devices, VerifyBist(), staging, folders, Databases(mapOf("/work/database/smartnav.db" to staged, deviceCopy to fewer)))("a", stagedOnly, SOURCES).getOrThrow()
        val check = assertNotNull(result.staged?.database)
        assertEquals(listOf(listOf("Bravo"), emptyList(), listOf("Grid 43"), emptyList()), check.items?.map { it.missing })
        assertEquals(2, check.missing)
        assertFalse(result.staged!!.passed(StagedGroup.Database), "the database itself doesn't match")
        assertTrue(result.passed, "but the database doesn't count toward the result")
        assertEquals(
            "FAILED: 2 of 5 missing (waypoints: Bravo; grid zones: Grid 43)",
            VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", result)))[1][8],
        )
        val row = VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", result)))[1]
        assertEquals(listOf("PASSED", ""), row.subList(3, 5), "the export reports the database, but doesn't count it either")
        assertEquals(0, result.failures)

        val both = Databases(mapOf("/work/database/smartnav.db" to staged, deviceCopy to more))
        val unfetched = verifier(devices, VerifyBist(), staging, folders, both, DatabaseFetches(failing = true))("a", stagedOnly, SOURCES).getOrThrow()
        assertNull(unfetched.staged?.database?.items, "a database that can't be fetched can't be compared")
        assertTrue(unfetched.passed, "a database that couldn't be compared doesn't count either")
        assertEquals(DatabaseReadStep.FetchDevice, unfetched.staged?.database?.failure?.step)
        assertTrue(VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", unfetched)))[1][8].startsWith("FAILED: couldn't copy the device's database"))

        val unsupported = HostError.Invalid(ValidationProblem.DatabaseUnsupported("smartnav.db", 4, listOf(2, 3)))
        val newer = Databases(mapOf("/work/database/smartnav.db" to staged), failing = mapOf(deviceCopy to unsupported))
        val unread = verifier(devices, VerifyBist(), staging, folders, newer)("a", stagedOnly, SOURCES).getOrThrow()
        assertEquals(DatabaseReadFailure(DatabaseReadStep.ReadDevice, unsupported), unread.staged?.database?.failure)
        assertEquals(
            "FAILED: couldn't read the device's database: it is SmartNav database version 4, HHTransfer reads versions 2, 3",
            VerificationSheet.rowsOf(listOf(VerificationRecord("Unit 1", "t1", unread)))[1][8],
        )

        val missing = DatabaseFetches()
        val gone = verifier(devices, VerifyBist(), staging, DeviceFolders(mapOf(SmartNavDatabase.REMOTE_DIRECTORY to emptyMap())), both, missing)("a", stagedOnly, SOURCES).getOrThrow()
        assertTrue(gone.staged!!.problemsIn(StagedGroup.Database)!!.single().isMissing)
        assertTrue(missing.fetched.isEmpty(), "no database on the device: nothing to fetch")
    }
}
