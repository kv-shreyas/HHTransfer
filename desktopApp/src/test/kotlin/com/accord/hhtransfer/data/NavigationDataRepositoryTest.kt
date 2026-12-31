package com.accord.hhtransfer.data

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.data.navigation.SqliteNavigationDataRepository
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import java.io.File
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class NavigationDataRepositoryTest {

    private val repository = SqliteNavigationDataRepository(now = { 1_700_000_000_000 })
    private val root = createTempDirectory("hhtransfer-nav").toFile()
    private val db = File(root, "database/smartnav.db").path

    private fun empty() = runBlocking { repository.createEmpty(db).getOrThrow() }

    private fun pragma(path: String, sql: String) = DriverManager.getConnection("jdbc:sqlite:$path").use { c ->
        c.createStatement().use { s -> s.executeQuery(sql).use { it.next(); it.getString(1) } }
    }

    private fun save(name: String, lat: Double, lon: Double) = runBlocking { repository.saveWaypoint(db, Waypoint(name = name, latitude = lat, longitude = lon)).getOrThrow() }

    @Test
    fun anEmptyDatabaseIsOneSmartNavRecognises() = runBlocking<Unit> {
        empty()
        assertEquals("3", pragma(db, "PRAGMA user_version"))
        assertEquals("81a05cf5203d69275e351c956280dd9b", pragma(db, "SELECT identity_hash FROM room_master_table WHERE id = 42"))
        assertEquals("0", pragma(db, "SELECT COUNT(*) FROM Note"), "SmartNav's notes table is there")
        assertEquals("en_US", pragma(db, "SELECT locale FROM android_metadata"))
        val data = repository.load(db).getOrThrow()
        assertTrue(data.waypoints.isEmpty() && data.routes.isEmpty())
        assertIs<HostError.InvalidInput>(repository.createEmpty(db).exceptionOrNull(), "never overwrites")
    }

    @Test
    fun waypointsAreSavedUpdatedAndNamesAreUniqueIgnoringCase() = runBlocking<Unit> {
        empty()
        val gate = repository.saveWaypoint(db, Waypoint(name = " India Gate ", latitude = 28.6129, longitude = 77.2295, altitude = 216.0, category = WaypointCategory.Civic, subCategory = "Civic03", note = "n")).getOrThrow()
        assertEquals("India Gate", gate.name)
        assertEquals(1_700_000_000_000, gate.timeStamp)
        assertTrue(gate.id > 0)

        assertIs<HostError.InvalidInput>(repository.saveWaypoint(db, Waypoint(name = "india gate", latitude = 1.0, longitude = 1.0)).exceptionOrNull())
        assertIs<HostError.InvalidInput>(repository.saveWaypoint(db, Waypoint(name = "North", latitude = 95.0, longitude = 1.0)).exceptionOrNull())

        repository.saveWaypoint(db, gate.copy(name = "India Gate", latitude = 28.6, isOnMap = true)).getOrThrow()
        val loaded = repository.load(db).getOrThrow().waypoints.single()
        assertEquals(28.6, loaded.latitude)
        assertTrue(loaded.isOnMap)
        assertEquals(WaypointCategory.Civic, loaded.category)
        assertEquals("Civic03", loaded.subCategory)
    }

    @Test
    fun aRouteIsMeasuredAndItsMapPointsBecomeRwpWaypoints() = runBlocking<Unit> {
        empty()
        val a = save("A", 28.0, 77.0)
        val b = save("B", 28.1, 77.1)
        save("RWP_4", 0.0, 0.0)
        val route = repository.saveRoute(
            db, NavRoute(name = "Patrol", waypointIds = emptyList()),
            listOf(RouteStop.Existing(a.id), RouteStop.NewPoint(GeoPoint(28.05, 77.2)), RouteStop.Existing(b.id)),
        ).getOrThrow()

        val data = repository.load(db).getOrThrow()
        val points = data.pointsOf(data.routes.single())
        assertEquals(listOf("A", "RWP_5", "B"), points.map { it.name })
        assertEquals(WaypointCategory.Building, points[1].category)
        assertEquals("Building01", points[1].subCategory)
        assertEquals(NavigationRules.routeDistance(points.map { it.point }), route.distanceMeters, 1e-6)
        assertEquals(route.distanceMeters, data.routes.single().distanceMeters, 1e-6)
    }

    @Test
    fun routesAreCheckedReorderedAndDeleted() = runBlocking<Unit> {
        empty()
        val a = save("A", 28.0, 77.0)
        val b = save("B", 28.1, 77.1)
        val c = save("C", 28.2, 77.2)
        assertIs<HostError.InvalidInput>(repository.saveRoute(db, NavRoute(name = "Short", waypointIds = emptyList()), listOf(RouteStop.Existing(a.id))).exceptionOrNull())
        assertIs<HostError.InvalidInput>(
            repository.saveRoute(db, NavRoute(name = "Twice", waypointIds = emptyList()), listOf(RouteStop.Existing(a.id), RouteStop.Existing(a.id))).exceptionOrNull(),
        )
        val route = repository.saveRoute(db, NavRoute(name = "R", waypointIds = emptyList()), listOf(a, b, c).map { RouteStop.Existing(it.id) }).getOrThrow()
        repository.saveRoute(db, route.copy(name = "R2"), listOf(c, a).map { RouteStop.Existing(it.id) }).getOrThrow()
        val saved = repository.load(db).getOrThrow().routes.single()
        assertEquals("R2", saved.name)
        assertEquals(listOf(c.id, a.id), saved.waypointIds)

        assertIs<HostError.InvalidInput>(repository.saveRoute(db, NavRoute(name = "r2", waypointIds = emptyList()), listOf(a, b).map { RouteStop.Existing(it.id) }).exceptionOrNull())
        repository.deleteRoutes(db, listOf(saved.id)).getOrThrow()
        val after = repository.load(db).getOrThrow()
        assertTrue(after.routes.isEmpty())
        assertEquals(3, after.waypoints.size, "deleting a route keeps its waypoints")
    }

    @Test
    fun deletingAWaypointShortensItsRoutesAndRemovesRoutesLeftWithOnePoint() = runBlocking<Unit> {
        empty()
        val a = save("A", 28.0, 77.0)
        val b = save("B", 28.1, 77.1)
        val c = save("C", 28.2, 77.2)
        repository.saveRoute(db, NavRoute(name = "Long", waypointIds = emptyList()), listOf(a, b, c).map { RouteStop.Existing(it.id) }).getOrThrow()
        repository.saveRoute(db, NavRoute(name = "Pair", waypointIds = emptyList()), listOf(a, b).map { RouteStop.Existing(it.id) }).getOrThrow()

        repository.deleteWaypoints(db, listOf(b.id)).getOrThrow()
        val data = repository.load(db).getOrThrow()
        val long = data.routes.single()
        assertEquals("Long", long.name)
        assertEquals(listOf(a.id, c.id), long.waypointIds)
        assertEquals(NavigationRules.distanceMeters(a.point, c.point), long.distanceMeters, 1e-6)
        assertEquals("1", pragma(db, "SELECT MAX(WaypointOrder) FROM RouteWaypointMapping"), "orders are renumbered")
    }

    @Test
    fun movingAWaypointRemeasuresItsRoutes() = runBlocking<Unit> {
        empty()
        val a = save("A", 28.0, 77.0)
        val b = save("B", 28.1, 77.1)
        repository.saveRoute(db, NavRoute(name = "R", waypointIds = emptyList()), listOf(a, b).map { RouteStop.Existing(it.id) }).getOrThrow()
        repository.saveWaypoint(db, b.copy(latitude = 29.0)).getOrThrow()
        assertEquals(NavigationRules.distanceMeters(a.point, GeoPoint(29.0, 77.1)), repository.load(db).getOrThrow().routes.single().distanceMeters, 1e-6)
    }

    @Test
    fun theCopyForADeviceAndAnImportAreCompactRollbackJournalFilesWithABackup() = runBlocking<Unit> {
        empty()
        save("A", 28.0, 77.0)
        // A file in write-ahead-log mode, as an older SmartNav left them.
        val legacy = File(root, "legacy.db").path
        repository.createEmpty(legacy).getOrThrow()
        DriverManager.getConnection("jdbc:sqlite:$legacy").use { c -> c.createStatement().use { it.execute("PRAGMA journal_mode = WAL") } }
        assertEquals(2, File(legacy).inputStream().use { it.readNBytes(20)[18].toInt() })

        val outgoing = repository.prepareForDevice(legacy).getOrThrow()
        assertEquals(1, File(outgoing).inputStream().use { it.readNBytes(20)[18].toInt() }, "not write-ahead-log mode")
        assertEquals("3", pragma(outgoing, "PRAGMA user_version"))

        repository.importDatabase(legacy, db).getOrThrow()
        assertTrue(File(legacy).exists(), "a file picked from disk is left where it was")
        repository.importDatabase(outgoing, db, deleteSource = true).getOrThrow()
        assertTrue(repository.load(db).getOrThrow().waypoints.isEmpty(), "the import replaced the workspace copy")
        assertFalse(File(outgoing).exists(), "the imported file is cleaned up")
        val backups = File(root, "database/backups").listFiles().orEmpty()
        assertTrue(backups.isNotEmpty())
        assertTrue(backups.any { repository.load(it.path).getOrThrow().waypoints.size == 1 }, "the old copy was kept")
    }

    @Test
    fun aVersion2DatabaseFromAnOlderSmartNavStillOpensAndIsEditedAsItIs() = runBlocking<Unit> {
        empty()
        DriverManager.getConnection("jdbc:sqlite:$db").use { c ->
            c.createStatement().use {
                it.execute("DROP TABLE Note")
                it.execute("UPDATE room_master_table SET identity_hash = 'fab77aa1337fcc77bed1fae42e74899e' WHERE id = 42")
                it.execute("PRAGMA user_version = 2")
            }
        }
        save("Alpha", 12.0, 77.0)
        assertEquals(listOf("Alpha"), repository.load(db).getOrThrow().waypoints.map { it.name })
        assertEquals("2", pragma(db, "PRAGMA user_version"), "left at its version: SmartNav moves it on itself")

        DriverManager.getConnection("jdbc:sqlite:$db").use { c -> c.createStatement().use { it.execute("PRAGMA user_version = 3") } }
        assertIs<HostError.InvalidInput>(repository.load(db).exceptionOrNull(), "version 3 with version 2's hash is neither")
    }

    @Test
    fun aDatabaseFromAnotherSmartNavVersionIsLeftAlone() = runBlocking<Unit> {
        empty()
        DriverManager.getConnection("jdbc:sqlite:$db").use { c -> c.createStatement().use { it.execute("PRAGMA user_version = 4") } }
        val error = repository.load(db).exceptionOrNull()
        assertIs<HostError.InvalidInput>(error)
        val problem = (error as HostError.Invalid).problem as ValidationProblem.DatabaseUnsupported
        assertEquals(4, problem.version)
        assertEquals(listOf(2, 3), problem.supported)
        assertIs<HostError.InvalidInput>(repository.saveWaypoint(db, Waypoint(name = "X", latitude = 1.0, longitude = 1.0)).exceptionOrNull())
        assertIs<HostError.InvalidInput>(repository.load(File(root, "missing.db").path).exceptionOrNull())
    }

    @Test
    fun pushingSelectedItemsAddsOrUpdatesThemByNameAndKeepsEverythingElseOnTheDevice() = runBlocking<Unit> {
        // The desktop master.
        empty()
        val gate = save("India Gate", 28.6129, 77.2295)
        val fort = save("Red Fort", 28.6562, 77.2410)
        val qutub = save("Qutub", 28.5245, 77.1855)
        save("Not ticked", 1.0, 1.0)
        val tour = repository.saveRoute(db, NavRoute(name = "Tour", waypointIds = emptyList()), listOf(fort, qutub).map { RouteStop.Existing(it.id) }).getOrThrow()

        // The device: its own waypoint and route, and an older "india gate" in a route of its own.
        val device = File(root, "device/smartnav.db").path
        repository.createEmpty(device).getOrThrow()
        val oldGate = repository.saveWaypoint(device, Waypoint(name = "india gate", latitude = 10.0, longitude = 10.0)).getOrThrow()
        val camp = repository.saveWaypoint(device, Waypoint(name = "Camp", latitude = 11.0, longitude = 11.0)).getOrThrow()
        repository.saveRoute(device, NavRoute(name = "Patrol", waypointIds = emptyList()), listOf(oldGate, camp).map { RouteStop.Existing(it.id) }).getOrThrow()

        val summary = repository.mergeInto(db, device, waypointIds = listOf(gate.id), routeIds = listOf(tour.id)).getOrThrow()
        assertEquals(MergeSummary(waypointsAdded = 2, waypointsUpdated = 1, routesAdded = 1), summary)
        assertEquals("2 waypoints added, 1 waypoint updated, 1 route added", summary.toString())

        val after = repository.load(device).getOrThrow()
        assertEquals(setOf("Camp", "India Gate", "Qutub", "Red Fort"), after.waypoints.map { it.name }.toSet(), "the untouched one stays; the unticked one doesn't come")
        val updatedGate = after.waypoints.single { it.name == "India Gate" }
        assertEquals(oldGate.id, updatedGate.id, "updated in place, so the device's routes keep it")
        assertEquals(28.6129, updatedGate.latitude)
        val patrol = after.routes.single { it.name == "Patrol" }
        assertEquals(NavigationRules.distanceMeters(updatedGate.point, camp.point), patrol.distanceMeters, 1e-6, "the device's own route is re-measured")
        val newTour = after.routes.single { it.name == "Tour" }
        assertEquals(listOf("Red Fort", "Qutub"), after.pointsOf(newTour).map { it.name })
        assertEquals(NavigationRules.distanceMeters(fort.point, qutub.point), newTour.distanceMeters, 1e-6)

        // Pushing the same again changes nothing new: everything is now matched by name.
        val again = repository.mergeInto(db, device, waypointIds = listOf(gate.id), routeIds = listOf(tour.id)).getOrThrow()
        assertEquals(MergeSummary(waypointsUpdated = 3, routesUpdated = 1), again)
        assertEquals(4, repository.load(device).getOrThrow().waypoints.size)
    }
}

class SmartNavExtrasRepositoryTest {
    private val repository = com.accord.hhtransfer.data.navigation.SqliteNavigationDataRepository(now = { 1_700_000_000_000 })
    private val db = java.io.File(createTempDirectory("hhtransfer-extras").toFile(), "database/smartnav.db").path
    private val params = com.accord.hhtransfer.domain.model.ZoneParameters(12.0, 77.0, 10.0, 14.0, 500_000.0, 0.0, 0.9996)

    @Test
    fun zonesAreSavedAndOnlyOneIsSelected() = runBlocking<Unit> {
        repository.createEmpty(db).getOrThrow()
        val a = repository.saveZone(db, com.accord.hhtransfer.domain.model.ProjectionZone(name = " Zone A ", parameters = params, isSelected = true)).getOrThrow()
        assertEquals("Zone A", a.name)
        val b = repository.saveZone(db, com.accord.hhtransfer.domain.model.ProjectionZone(name = "Zone B", parameters = params, isSelected = true)).getOrThrow()
        val zones = repository.loadExtras(db).getOrThrow().zones
        assertEquals(listOf("Zone A" to false, "Zone B" to true), zones.map { it.name to it.isSelected })
        assertEquals(params, zones.first().parameters)

        assertIs<HostError.InvalidInput>(repository.saveZone(db, com.accord.hhtransfer.domain.model.ProjectionZone(name = "zone a", parameters = params)).exceptionOrNull())
        assertIs<HostError.InvalidInput>(repository.saveZone(db, com.accord.hhtransfer.domain.model.ProjectionZone(name = "C", parameters = params.copy(scalingFactor = 0.0))).exceptionOrNull())

        repository.deleteZones(db, listOf(b.id)).getOrThrow()
        assertEquals(listOf(a.id), repository.loadExtras(db).getOrThrow().zones.map { it.id })
    }

    @Test
    fun igrsZonesNeedAValidArea() = runBlocking<Unit> {
        repository.createEmpty(db).getOrThrow()
        val box = com.accord.hhtransfer.domain.model.BoundingBox(8.0, 68.0, 37.0, 97.0)
        val zone = repository.saveIgrsZone(db, com.accord.hhtransfer.domain.model.IgrsZone(name = "India", parameters = params, bounds = box)).getOrThrow()
        repository.saveIgrsZone(db, zone.copy(bounds = box.copy(latitudeMax = 36.0))).getOrThrow()
        assertEquals(36.0, repository.loadExtras(db).getOrThrow().igrsZones.single().bounds.latitudeMax)
        assertIs<HostError.InvalidInput>(repository.saveIgrsZone(db, zone.copy(bounds = box.copy(latitudeMin = 40.0))).exceptionOrNull())
        repository.deleteIgrsZones(db, listOf(zone.id)).getOrThrow()
        assertTrue(repository.loadExtras(db).getOrThrow().igrsZones.isEmpty())
    }

    @Test
    fun messagesAreReadNewestFirstAndCanBeDeleted() = runBlocking<Unit> {
        repository.createEmpty(db).getOrThrow()
        DriverManager.getConnection("jdbc:sqlite:$db").use { c ->
            c.createStatement().use {
                it.execute("INSERT INTO Type18Message VALUES (1, 'Old', 1000, 3, 2, 2)")
                it.execute("INSERT INTO Type18Message VALUES (2, 'New', 2000, 5, 1, 3)")
            }
        }
        val messages = repository.loadExtras(db).getOrThrow().messages
        assertEquals(listOf("New", "Old"), messages.map { it.content })
        assertFalse(messages.first().isComplete)
        repository.deleteMessages(db, listOf(2L)).getOrThrow()
        assertEquals(listOf(1L), repository.loadExtras(db).getOrThrow().messages.map { it.textId })
    }
}

class LocalFileRepositoryTest {
    private val files = com.accord.hhtransfer.data.repository.FileLocalFileRepository()
    private val root = createTempDirectory("hhtransfer-files").toFile()

    @Test
    fun foldersComeFirstAndRenameAndDeleteWork() = runBlocking<Unit> {
        File(root, "b.txt").writeText("x")
        files.createFolder(File(root, "maps").path).getOrThrow()
        File(root, "maps/a.map").writeText("m")
        assertEquals(listOf("maps", "b.txt"), files.list(root.path).getOrThrow().map { it.name })
        assertIs<HostError.InvalidInput>(files.createFolder(File(root, "maps").path).exceptionOrNull())

        files.rename(File(root, "b.txt").path, "c.txt").getOrThrow()
        assertIs<HostError.InvalidInput>(files.rename(File(root, "c.txt").path, "maps").exceptionOrNull())
        files.delete(File(root, "maps").path).getOrThrow()
        files.delete(File(root, "gone").path).getOrThrow()
        assertEquals(listOf("c.txt"), files.list(root.path).getOrThrow().map { it.name })
        assertTrue(files.list(File(root, "missing").path).getOrThrow().isEmpty())
    }
}

class UsbPositionTest {
    @Test
    fun devicesAreNamedWithTheirBusAndPort() {
        val direct = com.accord.hhtransfer.domain.model.UsbDevice("bus_1_port_3", "Device 18d1:4ee7", false, busNumber = 1, portPath = "3")
        assertEquals("Bus 1 · Port 3", direct.usbPosition)
        assertEquals("Device 18d1:4ee7 · Bus 1 · Port 3", direct.label)
        val unknown = com.accord.hhtransfer.domain.model.UsbDevice("x", "Device", false)
        assertEquals("Device", unknown.label)
    }

    @Test
    fun aDeviceBehindAHubShowsTheWholePortChain() {
        val sessions = com.accord.hhtransfer.data.repository.SdkConnectionRepository(
            com.example.secureqt.sdk.SecureQtSdk.run { com.example.secureqt.sdk.host.DesktopUsbSessionManager<com.example.secureqt.sdk.host.DesktopUsbSession, com.example.secureqt.sdk.host.DesktopSessionState>(com.example.secureqt.sdk.host.DesktopUsbDeviceManager()) { error("unused") } },
        )
        assertEquals("1.4", sessions.portPath("bus_2_port_1.4", 4))
        assertEquals("4", sessions.portPath("odd-id", 4))
    }
}

class WorkDirectorySetupTest {
    private val root = createTempDirectory("hhtransfer-workdir").toFile()
    private val staging = File(root, "SmartNavStaging")
    private val work = File(root, "HHTransfer")
    private val logger = object : com.accord.hhtransfer.domain.logging.AppLogger {
        override fun d(tag: String, message: String) = Unit
        override fun i(tag: String, message: String) = Unit
        override fun w(tag: String, message: String, throwable: Throwable?) = Unit
        override fun e(tag: String, message: String, throwable: Throwable?) = Unit
    }
    private class Memory(var stored: com.accord.hhtransfer.domain.model.AppSettings = com.accord.hhtransfer.domain.model.AppSettings()) :
        com.accord.hhtransfer.domain.repository.SettingsRepository {
        override fun load() = stored
        override fun save(settings: com.accord.hhtransfer.domain.model.AppSettings) { stored = settings }
    }

    private fun prepare(settings: Memory) =
        com.accord.hhtransfer.platform.WorkDirectorySetup.prepare(settings, staging.path, work.path, logger)

    @Test
    fun theFirstRunMovesTheDatabaseAndTracksOutOfStagingOnce() {
        File(staging, "database/backups").mkdirs()
        File(staging, "database/smartnav.db").writeText("db")
        File(staging, "tracks/Device_a").mkdirs()
        File(staging, "tracks/Device_a/t.atf").writeText("t")
        File(staging, "maps/vector").mkdirs()
        val settings = Memory()

        prepare(settings)
        assertEquals("db", File(work, "database/smartnav.db").readText())
        assertEquals("t", File(work, "tracks/Device_a/t.atf").readText())
        assertFalse(File(staging, "database").exists())
        assertFalse(File(staging, "tracks").exists())
        assertTrue(File(staging, "maps/vector").isDirectory, "what Clone sends stays in staging")
        assertEquals(work.path, settings.stored.workDirectory)

        // Later runs never move again, even if staging gets a database folder back.
        File(staging, "database").mkdirs()
        prepare(settings)
        assertTrue(File(staging, "database").isDirectory)
    }

    @Test
    fun nothingIsMergedOrOverwritten() {
        File(staging, "database").mkdirs()
        File(staging, "database/smartnav.db").writeText("staging")
        File(work, "database").mkdirs()
        File(work, "database/smartnav.db").writeText("work")

        prepare(Memory())
        assertEquals("work", File(work, "database/smartnav.db").readText())
        assertEquals("staging", File(staging, "database/smartnav.db").readText())
    }

    @Test
    fun aChosenWorkDirectoryIsCreatedWhenMissing() {
        val chosen = File(root, "Elsewhere")
        prepare(Memory(com.accord.hhtransfer.domain.model.AppSettings(workDirectory = chosen.path)))
        assertTrue(chosen.isDirectory)
    }
}
