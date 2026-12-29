package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.PullNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.PushNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.PushSelectedNavigationUseCase
import com.accord.hhtransfer.presentation.navigation.DeviceSync
import com.accord.hhtransfer.presentation.navigation.NavigationConfirmation
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.nav_device_line
import com.accord.hhtransfer.resources.nav_deleted_local
import com.accord.hhtransfer.resources.common_x_and_y
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.count_route

private const val DIR = SmartNavDatabase.REMOTE_DIRECTORY

/** A device's database folder: records every operation, in order. */
private class FakeDevice(var files: MutableMap<String, Long> = mutableMapOf("smartnav.db" to 100L)) : RemoteFileRepository, FileTransferRepository {
    val log = mutableListOf<String>()
    var renameWorks = true

    override suspend fun list(deviceId: String, path: String) = Result.success(files.map { (name, size) -> RemoteFile(name, "$path/$name", false, size, 0) })
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit> {
        log += "rename ${path.substringAfterLast('/')} -> $newName"
        if (!renameWorks) return Result.failure(HostError.OperationFailed("rename"))
        files[newName] = files.remove(path.substringAfterLast('/'))!!
        return Result.success(Unit)
    }
    override suspend fun delete(deviceId: String, path: String): Result<Unit> {
        log += "delete ${path.substringAfterLast('/')}"
        files.remove(path.substringAfterLast('/'))
        return Result.success(Unit)
    }
    override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        when (request) {
            is TransferRequest.SendFile -> {
                log += "send ${request.localPath} -> ${request.remoteDirectory}/${request.fileName}"
                files[request.fileName] = 200L
            }
            is TransferRequest.FetchFile -> log += "fetch ${request.remotePath} -> ${request.localPath}"
            else -> error("unexpected $request")
        }
        return Result.success(Unit)
    }
    override fun cancelActive(deviceId: String) = Unit
}

/** The Transfers queue, holding whatever each test puts in it. */
private class FakeQueue(items: List<TransferItem> = emptyList()) : TransferScheduler {
    override val items = MutableStateFlow(items)
    override fun enqueue(deviceId: String, request: TransferRequest): Long = error("not used")
}

/** Keeps the data in memory and records what the view model asked for. */
private class FakeDatabase(var data: NavigationData? = NavigationData(emptyList(), emptyList())) : NavigationDataRepository {
    val calls = mutableListOf<String>()
    override suspend fun load(dbPath: String) = data?.let { Result.success(it) } ?: Result.failure(HostError.NoDatabase(dbPath))
    override suspend fun createEmpty(dbPath: String): Result<Unit> {
        calls += "create $dbPath"
        data = NavigationData(emptyList(), emptyList())
        return Result.success(Unit)
    }
    override suspend fun saveWaypoint(dbPath: String, waypoint: Waypoint): Result<Waypoint> {
        calls += "saveWaypoint ${waypoint.name} ${waypoint.latitude},${waypoint.longitude}"
        val saved = waypoint.copy(id = if (waypoint.id == 0L) 99 else waypoint.id)
        data = data!!.copy(waypoints = data!!.waypoints.filter { it.id != saved.id } + saved)
        return Result.success(saved)
    }
    override suspend fun deleteWaypoints(dbPath: String, ids: Collection<Long>): Result<Unit> {
        calls += "deleteWaypoints $ids"
        return Result.success(Unit)
    }
    override suspend fun saveRoute(dbPath: String, route: NavRoute, stops: List<RouteStop>): Result<NavRoute> {
        calls += "saveRoute ${route.name} $stops"
        return Result.success(route.copy(id = 7))
    }
    override suspend fun deleteRoutes(dbPath: String, ids: Collection<Long>): Result<Unit> {
        calls += "deleteRoutes $ids"
        return Result.success(Unit)
    }
    override suspend fun importDatabase(sourcePath: String, dbPath: String, deleteSource: Boolean): Result<Unit> {
        calls += "import $sourcePath -> $dbPath delete=$deleteSource"
        return Result.success(Unit)
    }
    override suspend fun prepareForDevice(dbPath: String): Result<String> = Result.success("$dbPath.outgoing")
    override suspend fun mergeInto(sourcePath: String, targetPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long>): Result<MergeSummary> {
        calls += "merge $sourcePath -> $targetPath waypoints=$waypointIds routes=$routeIds"
        return Result.success(MergeSummary(waypointsAdded = waypointIds.size, routesAdded = routeIds.size))
    }
}

private object NoPicker : LocalPathPicker {
    override suspend fun pickFile(): LocalPath? = null
    override suspend fun pickDirectory(): LocalPath? = null
    override suspend fun pickSaveLocation(suggestedName: String): LocalPath? = null
}

private val gate = Waypoint(1, "India Gate", 28.6129, 77.2295)
private val fort = Waypoint(2, "Red Fort", 28.6562, 77.2410)
private val tower = Waypoint(3, "Qutub", 28.5245, 77.1855)
private val tour = NavRoute(10, "Tour", listOf(1, 2, 3))
private val pair = NavRoute(11, "Pair", listOf(1, 2))
private val sample = NavigationData(listOf(gate, fort, tower), listOf(tour, pair))

@OptIn(ExperimentalCoroutinesApi::class)
class NavigationTest {

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(database: FakeDatabase, device: FakeDevice = FakeDevice(), queue: TransferScheduler? = null): NavigationDataViewModel {
        val push = PushNavigationDatabaseUseCase(database, device, device)
        return NavigationDataViewModel(database, push, PushSelectedNavigationUseCase(database, device, push), PullNavigationDatabaseUseCase(database, device), NoPicker, queue) { 1_000L }
            .also { it.load("/ws") }
    }

    // ---- Rules

    @Test
    fun distancesAreSmartNavsHaversineOnA6371KmEarth() {
        // A degree of latitude on a 6,371 km sphere.
        assertEquals(111_194.9, NavigationRules.distanceMeters(GeoPoint(0.0, 0.0), GeoPoint(1.0, 0.0)), 0.1)
        val points = listOf(gate.point, fort.point, tower.point)
        assertEquals(NavigationRules.distanceMeters(gate.point, fort.point) + NavigationRules.distanceMeters(fort.point, tower.point), NavigationRules.routeDistance(points), 1e-9)
        assertEquals(0.0, NavigationRules.routeDistance(listOf(gate.point)))
    }

    @Test
    fun namesAreUniqueIgnoringCaseAndRoutesHaveTwoToSixtyDistinctWaypoints() {
        assertNotNull(NavigationRules.nameProblem("india gate", listOf("India Gate")))
        assertNotNull(NavigationRules.nameProblem("  ", emptyList()))
        assertNotNull(NavigationRules.nameProblem("x".repeat(31), emptyList()))
        assertNull(NavigationRules.nameProblem(" Gate 2 ", listOf("India Gate")))

        assertNotNull(NavigationRules.routeProblem(listOf(RouteStop.Existing(1))))
        assertNotNull(NavigationRules.routeProblem(listOf(RouteStop.Existing(1), RouteStop.Existing(1))))
        assertNotNull(NavigationRules.routeProblem(List(61) { RouteStop.NewPoint(GeoPoint(0.0, it * 0.01)) }))
        assertNull(NavigationRules.routeProblem(listOf(RouteStop.Existing(1), RouteStop.NewPoint(GeoPoint(1.0, 1.0)))))

        assertEquals(5, NavigationRules.nextRoutePointNumber(listOf("RWP_4", "rwp_2", "RWP_x", "WP_9")))
        assertEquals(0, NavigationRules.nextRoutePointNumber(emptyList()))
        // Points placed on the map continue from the highest RWP_ in route order; saved waypoints keep their names.
        assertEquals(
            listOf("RWP_5", "Fort", "RWP_6", null),
            NavigationRules.routePointNames(
                listOf(RouteStop.NewPoint(GeoPoint(1.0, 1.0)), RouteStop.Existing(1), RouteStop.NewPoint(GeoPoint(2.0, 2.0)), RouteStop.Existing(9)),
                listOf("RWP_4", "Fort"),
            ) { id -> "Fort".takeIf { id == 1L } },
        )
        assertEquals(WaypointCategory.Worship, WaypointCategory.of(8))
        assertEquals(listOf("Worship00", "Worship01", "Worship02"), WaypointCategory.Worship.subCategories)
    }

    // ---- Push and pull

    @Test
    fun pushUploadsBesideTheLiveFileRemovesOldLogFilesThenSwapsItIn() = runTest {
        val device = FakeDevice(mutableMapOf("smartnav.db" to 100L, "smartnav.db-wal" to 8L, "smartnav.db-shm" to 32L))
        val result = PushNavigationDatabaseUseCase(FakeDatabase(), device, device)("a", "/ws/database/smartnav.db")
        assertTrue(result.isSuccess, "$result")
        assertEquals(
            listOf(
                "send /ws/database/smartnav.db.outgoing -> $DIR/smartnav.db.incoming",
                "delete smartnav.db-wal",
                "delete smartnav.db-shm",
                "rename smartnav.db.incoming -> smartnav.db",
            ),
            device.log,
        )
        assertEquals(mapOf("smartnav.db" to 200L), device.files.toMap())
    }

    @Test
    fun aSwapThatDoesNotHappenIsAFailureAndTheLiveFileIsLeftAsItWas() = runTest {
        val device = FakeDevice().apply { renameWorks = false }
        val result = PushNavigationDatabaseUseCase(FakeDatabase(), device, device)("a", "/ws/database/smartnav.db")
        assertIs<HostError.OperationFailed>(result.exceptionOrNull())
        assertEquals(100L, device.files["smartnav.db"])
    }

    @Test
    fun pullDownloadsIntoItsOwnFolderSoTheMasterIsNeverOverwrittenUnchecked() = runTest {
        val device = FakeDevice()
        val database = FakeDatabase()
        PullNavigationDatabaseUseCase(database, device)("a", "/ws/database/smartnav.db").getOrThrow()
        assertEquals(listOf("fetch $DIR/smartnav.db -> /ws/database/pulled/smartnav.db"), device.log)
        assertEquals(listOf("import /ws/database/pulled/smartnav.db -> /ws/database/smartnav.db delete=true"), database.calls)
    }

    @Test
    fun pushingSelectedItemsMergesIntoACopyOfThatDevicesDatabaseThenSwapsItIn() = runTest {
        val device = FakeDevice()
        val database = FakeDatabase()
        val push = PushNavigationDatabaseUseCase(database, device, device)
        val summary = PushSelectedNavigationUseCase(database, device, push)("bus_1_port_5", "/ws/database/smartnav.db", listOf(1L), listOf(10L)).getOrThrow()
        assertEquals(MergeSummary(waypointsAdded = 1, routesAdded = 1), summary)
        assertEquals(listOf("merge /ws/database/smartnav.db -> /ws/database/devices/bus_1_port_5/smartnav.db waypoints=[1] routes=[10]"), database.calls)
        assertEquals(
            listOf(
                "fetch $DIR/smartnav.db -> /ws/database/devices/bus_1_port_5/smartnav.db",
                "send /ws/database/devices/bus_1_port_5/smartnav.db.outgoing -> $DIR/smartnav.db.incoming",
                "rename smartnav.db.incoming -> smartnav.db",
            ),
            device.log,
        )
    }

    // ---- View model

    @Test
    fun tickedItemsArePushedOnlyAfterSayingWhatGoesIncludingARoutesWaypoints() = runTest {
        val database = FakeDatabase(sample)
        val device = FakeDevice()
        val vm = viewModel(database, device)
        vm.toggleWaypointChecked(tower.id)
        vm.selectTab(NavigationTab.Routes)
        vm.checkAllShown()
        vm.toggleRouteChecked(tour.id)
        assertEquals(setOf(pair.id), vm.state.value.checkedRoutes)
        assertEquals(2, vm.state.value.checkedCount)

        vm.askPushSelected(listOf(UsbDevice("a", "Device", isAccessoryMode = true)))
        val ask = assertIs<NavigationConfirmation.PushSelected>(vm.state.value.confirmation)
        assertEquals(listOf("Qutub"), ask.waypoints)
        assertEquals(listOf("Pair"), ask.routes)
        assertEquals(listOf("India Gate", "Red Fort"), ask.broughtAlong)
        assertTrue(device.log.isEmpty())

        vm.confirm(true)
        assertTrue(database.calls.single().endsWith("waypoints=[3] routes=[11]"))
        assertEquals(DeviceSync.Pushed(1_000L), vm.state.value.sync["a"])
        assertEquals(0, vm.state.value.checkedCount, "ticks clear once every device has them")
        assertEquals(UiText.Joined(listOf(uiText(Res.string.nav_device_line, "Device", MergeSummary(waypointsAdded = 1, routesAdded = 1).toUiText()))), vm.state.value.message)
    }

    @Test
    fun theMasterIsTheWorkspacesDatabaseAndAMissingOneOffersToStartOne() = runTest {
        val database = FakeDatabase(data = null)
        val vm = viewModel(database)
        assertEquals("/ws/database/smartnav.db", vm.state.value.dbPath)
        assertEquals(false, vm.state.value.hasDatabase)
        assertNull(vm.state.value.error, "no database yet is not an error")
        vm.createDatabase()
        assertEquals(listOf("create /ws/database/smartnav.db"), database.calls)
        assertTrue(vm.state.value.hasDatabase)
    }

    @Test
    fun aNewWaypointIsNamedLikeSmartNavsAndPlacedByClickingTheMap() = runTest {
        val database = FakeDatabase(sample.copy(waypoints = sample.waypoints + Waypoint(4, "WP_7", 1.0, 1.0)))
        val vm = viewModel(database)
        vm.newWaypoint()
        val draft = (vm.state.value.editor as NavigationEditor.EditWaypoint).draft
        assertEquals("WP_8", draft.name)
        assertNotNull(vm.waypointProblem(draft), "it has no position yet")

        vm.placeWaypoint(GeoPoint(28.61, 77.2))
        vm.updateWaypointDraft { it.copy(category = WaypointCategory.Food, subCategory = "Food02") }
        vm.saveWaypoint()
        assertEquals(listOf("saveWaypoint WP_8 28.61,77.2"), database.calls)
        assertNull(vm.state.value.editor)
        assertEquals(99L, vm.state.value.selectedWaypointId)
    }

    @Test
    fun aWaypointWithADuplicateNameOrBadCoordinatesIsNotSaved() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.editWaypoint(fort.id)
        vm.updateWaypointDraft { it.copy(name = "india gate") }
        vm.saveWaypoint()
        vm.updateWaypointDraft { it.copy(name = "Fort", latitude = "91") }
        vm.saveWaypoint()
        assertTrue(database.calls.isEmpty())
        assertNotNull(vm.state.value.error)
        assertNotNull(vm.state.value.editor, "the editor stays open to fix it")
    }

    @Test
    fun routesAreBuiltFromWaypointsAndMapPointsWithoutRepeatsAndCanBeReordered() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.newRoute()
        assertEquals("Route1", (vm.state.value.editor as NavigationEditor.EditRoute).draft.name)
        vm.addRouteStop(RouteStop.Existing(gate.id))
        vm.addRouteStop(RouteStop.Existing(gate.id))
        vm.addRouteStop(RouteStop.NewPoint(GeoPoint(28.7, 77.3)))
        vm.addRouteStop(RouteStop.Existing(fort.id))
        vm.moveRouteStop(2, -2)
        vm.moveNewRouteStop(2, GeoPoint(28.8, 77.4))
        val draft = (vm.state.value.editor as NavigationEditor.EditRoute).draft
        assertEquals(listOf(RouteStop.Existing(fort.id), RouteStop.Existing(gate.id), RouteStop.NewPoint(GeoPoint(28.8, 77.4))), draft.stops)
        assertEquals(3, vm.state.value.draftPoints(draft).size)

        vm.saveRoute()
        assertEquals(1, database.calls.size)
        assertTrue(database.calls.single().startsWith("saveRoute Route1"))
    }

    @Test
    fun deletingAWaypointSaysWhichRoutesLoseItAndWhichGo() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.askDeleteWaypoint(gate.id)
        val ask = assertIs<NavigationConfirmation.DeleteWaypoint>(vm.state.value.confirmation)
        assertEquals(listOf("Tour"), ask.shortenedRoutes)
        assertEquals(listOf("Pair"), ask.removedRoutes)
        assertTrue(database.calls.isEmpty(), "nothing happens before the answer")
        vm.confirm(true)
        assertEquals(listOf("deleteWaypoints [1]"), database.calls)
    }

    @Test
    fun deletingTickedItemsAsksFirstThenDeletesRoutesBeforeWaypoints() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.askDeleteChecked()
        assertNull(vm.state.value.confirmation, "nothing ticked, nothing to ask")

        vm.toggleWaypointChecked(fort.id)
        vm.toggleRouteChecked(tour.id)
        vm.askDeleteChecked()
        val ask = assertIs<NavigationConfirmation.DeleteChecked>(vm.state.value.confirmation)
        assertEquals(listOf("Red Fort"), ask.waypoints.map { it.name })
        assertEquals(listOf("Tour"), ask.routes.map { it.name })
        // Tour is going anyway; Pair keeps only India Gate, so it goes too.
        assertEquals(listOf("Pair"), ask.removedRoutes)
        assertEquals(emptyList(), ask.shortenedRoutes)
        assertTrue(database.calls.isEmpty(), "nothing happens before the answer")

        vm.confirm(true)
        assertEquals(listOf("deleteRoutes [10]", "deleteWaypoints [2]"), database.calls)
        assertTrue(vm.state.value.checkedWaypoints.isEmpty() && vm.state.value.checkedRoutes.isEmpty())
        assertEquals(uiText(Res.string.nav_deleted_local, uiText(Res.string.common_x_and_y, uiPlural(Res.plurals.count_waypoint, 1), uiPlural(Res.plurals.count_route, 1))), vm.state.value.message)
    }

    @Test
    fun cancellingABulkDeleteKeepsEverythingTicked() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.selectTab(NavigationTab.Routes)
        vm.checkAllShown()
        vm.askDeleteChecked()
        val ask = assertIs<NavigationConfirmation.DeleteChecked>(vm.state.value.confirmation)
        assertEquals(2, ask.count)
        vm.confirm(false)
        assertTrue(database.calls.isEmpty())
        assertEquals(setOf(tour.id, pair.id), vm.state.value.checkedRoutes)
    }

    @Test
    fun deletingOnlyWaypointsSaysWhichRoutesAreShortened() = runTest {
        val database = FakeDatabase(sample)
        val vm = viewModel(database)
        vm.toggleWaypointChecked(tower.id)
        vm.askDeleteChecked()
        val ask = assertIs<NavigationConfirmation.DeleteChecked>(vm.state.value.confirmation)
        assertEquals(listOf("Tour"), ask.shortenedRoutes)
        assertEquals(emptyList(), ask.removedRoutes)
        vm.confirm(true)
        assertEquals(listOf("deleteWaypoints [3]"), database.calls)
    }

    @Test
    fun pushingAsksFirstThenReportsEachDevice() = runTest {
        val device = FakeDevice()
        val vm = viewModel(FakeDatabase(sample), device)
        val devices = listOf(UsbDevice("a", "Device", isAccessoryMode = true))
        vm.askPush(devices)
        assertIs<NavigationConfirmation.PushToDevices>(vm.state.value.confirmation)
        assertTrue(device.log.isEmpty())
        vm.confirm(true)
        assertEquals(DeviceSync.Pushed(1_000L), vm.state.value.sync["a"])
        assertEquals("rename smartnav.db.incoming -> smartnav.db", device.log.last())
    }

    @Test
    fun pushingToADeviceThatIsTransferringAsksToQueueOrClose() = runTest {
        val device = FakeDevice()
        val running = TransferItem(1, "a", "Device", TransferRequest.SendDirectory("/l/maps", "/r", "maps"), TransferStatus.Running(TransferProgress(1, 10), 0))
        val vm = viewModel(FakeDatabase(sample), device, FakeQueue(listOf(running)))
        val devices = listOf(UsbDevice("a", "Device", isAccessoryMode = true))

        vm.askPush(devices)
        vm.confirm(true)
        val alert = assertIs<NavigationConfirmation.TransferInProgress>(vm.state.value.confirmation)
        assertEquals(listOf("Device"), alert.busy)
        assertTrue(device.log.isEmpty(), "nothing is pushed until a choice is made")

        // Close leaves it.
        vm.confirm(false)
        assertNull(vm.state.value.confirmation)
        assertTrue(device.log.isEmpty())

        // Add to queue pushes, once the device's link is free.
        vm.askPush(devices)
        vm.confirm(true)
        vm.confirm(true)
        assertEquals(DeviceSync.Pushed(1_000L), vm.state.value.sync["a"])
        assertEquals("rename smartnav.db.incoming -> smartnav.db", device.log.last())
    }

    @Test
    fun finishedTransfersDontHoldUpAPush() = runTest {
        val done = TransferItem(1, "a", "Device", TransferRequest.SendFile("/l/a", "/r", "a"), TransferStatus.Completed(5))
        val vm = viewModel(FakeDatabase(sample), FakeDevice(), FakeQueue(listOf(done)))
        vm.askPush(listOf(UsbDevice("a", "Device", isAccessoryMode = true)))
        vm.confirm(true)
        assertNull(vm.state.value.confirmation)
        assertEquals(DeviceSync.Pushed(1_000L), vm.state.value.sync["a"])
    }
}
