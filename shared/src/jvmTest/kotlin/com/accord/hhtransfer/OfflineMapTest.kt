package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.offlineMaps
import com.accord.hhtransfer.domain.repository.OfflineMapRepository
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.ui.smartnav.map.MapCamera
import com.accord.hhtransfer.ui.smartnav.map.Mercator
import com.accord.hhtransfer.ui.smartnav.map.TileKey
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.smartnav.map.tileZoomFor
import com.accord.hhtransfer.ui.smartnav.map.visibleTiles
import com.accord.hhtransfer.ui.smartnav.map.zoomRange
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import com.accord.hhtransfer.presentation.common.UiText

private const val TILE = 256f

private fun near(expected: Double, actual: Double, tolerance: Double = 1e-6) =
    assertTrue(abs(expected - actual) < tolerance, "expected $expected, was $actual")

private class FakeMap(override val file: OfflineMapFile) : OfflineMap {
    override val info = OfflineMapInfo(GeoBounds(28.7, 76.9, 29.0, 77.3), 10, 15, style = "PNG tiles")
    var closed = false
    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? = null
    override fun close() {
        closed = true
    }
}

/** Opens each file when the test says so, so a slow open can be overtaken. */
private class ControlledMaps : OfflineMapRepository {
    val pending = mutableMapOf<String, CompletableDeferred<Result<OfflineMap>>>()
    override suspend fun open(file: OfflineMapFile): Result<OfflineMap> =
        pending.getOrPut(file.path) { CompletableDeferred() }.await()
    override suspend fun openStyled(file: OfflineMapFile, style: MapStyle): Result<OfflineMap> =
        pending.getOrPut(file.path + "@" + style.name) { CompletableDeferred() }.await()
    fun finish(file: OfflineMapFile, style: String, result: Result<OfflineMap>) =
        pending.getOrPut(file.path + "@" + style) { CompletableDeferred() }.complete(result)
    fun finish(file: OfflineMapFile, result: Result<OfflineMap>) = pending.getOrPut(file.path) { CompletableDeferred() }.complete(result)
}

private class OnePick(private val picked: LocalPath?) : LocalPathPicker {
    override suspend fun pickFile() = picked
    override suspend fun pickDirectory() = null
    override suspend fun pickSaveLocation(suggestedName: String) = null
}

private val delhi = OfflineMapFile("Delhi.mbtiles", "/ws/maps/raster/Delhi.mbtiles", OfflineMapKind.Raster, 10, "maps/raster")
private val india = OfflineMapFile("India_latest.map", "/ws/maps/vector/India_latest.map", OfflineMapKind.Vector, 20, "maps/vector")

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineMapTest {

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun mapFilesAreFoundAnywhereInTheMapsFolderVectorFirst() {
        val maps = LocalFolder(
            "maps", "/ws/maps",
            listOf(
                LocalFile("raster", "Delhi.mbtiles", "/ws/maps/raster/Delhi.mbtiles", 10),
                LocalFile("raster", "Delhi.json", "/ws/maps/raster/Delhi.json", 1),
                LocalFile("vector", "India_latest.map", "/ws/maps/vector/India_latest.map", 20),
                LocalFile("vector", "India_latest.xml", "/ws/maps/vector/India_latest.xml", 1),
                LocalFile("", "base_world.map", "/ws/maps/base_world.map", 5),
                LocalFile("", ".keep", "/ws/maps/.keep"),
            ),
        )
        val found = maps.offlineMaps()
        assertEquals(listOf("base_world.map", "India_latest.map", "Delhi.mbtiles"), found.map { it.name })
        assertEquals(listOf("maps", "maps/vector", "maps/raster"), found.map { it.location })
        assertEquals(OfflineMapKind.Vector, OfflineMapKind.of("coast.enc.map"))
        assertNull(OfflineMapKind.of("Delhi.json"))
    }

    @Test
    fun mercatorRoundTripsAndPutsTheEquatorInTheMiddle() {
        near(0.5, Mercator.y(0.0))
        near(0.5, Mercator.x(0.0))
        near(28.6139, Mercator.latitude(Mercator.y(28.6139)))
        near(77.209, Mercator.longitude(Mercator.x(77.209)))
    }

    @Test
    fun zoomingAroundAPointKeepsThatPointUnderThePointer() {
        val camera = MapCamera.at(GeoPoint(28.6, 77.2), 10.0)
        val before = camera.pointAt(150f, -80f, TILE)
        val zoomed = camera.zoomAround(150f, -80f, 12.5, TILE)
        val after = zoomed.pointAt(150f, -80f, TILE)
        near(before.latitude, after.latitude, 1e-9)
        near(before.longitude, after.longitude, 1e-9)
        assertEquals(12.5, zoomed.zoom)
    }

    @Test
    fun draggingRightShowsWhatIsFurtherWest() {
        val camera = MapCamera.at(GeoPoint(0.0, 0.0), 4.0)
        val moved = camera.pan(TILE, 0f, TILE)
        // One tile at zoom 4 is 1/16 of the world, 22.5 degrees of longitude.
        near(-22.5, moved.center.longitude)
        near(0.0, moved.center.latitude)
    }

    @Test
    fun fittingShowsTheWholeAreaInsideTheView() {
        val bounds = GeoBounds(28.73, 76.93, 29.01, 77.27)
        val camera = MapCamera.fitting(bounds, 800f, 500f, TILE, 0.0..22.0)
        val (left, top) = camera.offsetOf(Mercator.x(bounds.west), Mercator.y(bounds.north), TILE)
        val (right, bottom) = camera.offsetOf(Mercator.x(bounds.east), Mercator.y(bounds.south), TILE)
        assertTrue(left > -400 && right < 400 && top > -250 && bottom < 250, "bounds stick out: $left $top $right $bottom")
        // ...and doesn't leave it tiny: it fills most of one side.
        assertTrue((right - left) > 400 || (bottom - top) > 250)
        near(bounds.center.longitude, camera.center.longitude)
    }

    @Test
    fun tilesComeFromTheNearestLevelTheMapHasAndCoverTheView() {
        val info = OfflineMapInfo(null, 10, 15, style = "")
        assertEquals(10, info.tileZoomFor(8.2))
        assertEquals(12, info.tileZoomFor(11.6))
        assertEquals(15, info.tileZoomFor(18.0))
        assertEquals(8.0..18.0, info.zoomRange())
        // A raster .json's zoom_max is as far in as SmartNav goes, so the preview stops there too.
        assertEquals(8.0..15.0, info.copy(maxViewZoom = 15).zoomRange())

        val camera = MapCamera(0.5, 0.5, 2.0)
        val tiles = camera.visibleTiles(512f, 512f, TILE, 2)
        // A 512 px view at zoom 2 shows the middle two by two tiles, plus the edges it touches.
        assertTrue(tiles.containsAll(listOf(TileKey(2, 1, 1), TileKey(2, 2, 2))))
        assertTrue(tiles.all { it.x in 0..3 && it.y in 0..3 })
        // Nearest the centre first.
        val first = tiles.first()
        assertTrue(first.x in 1..2 && first.y in 1..2)
        // Scaled up from a lower level, fewer, bigger tiles are needed.
        assertTrue(MapCamera(0.5, 0.5, 3.0).visibleTiles(512f, 512f, TILE, 2).size <= tiles.size)
        assertEquals(1, MapCamera(0.5, 0.5, 0.0).visibleTiles(100f, 100f, TILE, 0).size)
    }

    @Test
    fun coordinatesReadAsDegreesWithHemispheres() {
        assertEquals("28.61390° N", formatLatitude(28.6139))
        assertEquals("33.92490° S", formatLatitude(-33.9249))
        assertEquals("77.20900° E", formatLongitude(77.209))
        assertEquals("0.00500° W", formatLongitude(-0.005))
    }

    @Test
    fun openingAMapShowsItAndClosesThePreviousOne() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(delhi)
        assertTrue(vm.state.value.isOpening)
        val first = FakeMap(delhi)
        maps.finish(delhi, Result.success(first))
        assertSame(first, vm.state.value.map)
        assertFalse(vm.state.value.isOpening)

        vm.open(india)
        assertTrue(first.closed)
        assertNull(vm.state.value.map)
        assertEquals(india, vm.state.value.file)
    }

    @Test
    fun aMapThatFinishesOpeningAfterAnotherWasChosenIsClosedNotShown() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(india)
        vm.open(delhi)
        val late = FakeMap(india)
        maps.finish(india, Result.success(late))
        assertTrue(late.closed)
        assertNull(vm.state.value.map)

        val shown = FakeMap(delhi)
        maps.finish(delhi, Result.success(shown))
        assertSame(shown, vm.state.value.map)
    }

    @Test
    fun aMapThatCannotBeOpenedSaysWhyAndCanBeTriedAgain() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(india)
        maps.finish(india, Result.failure(HostError.InvalidInput("India_latest.map isn't a Mapsforge map, or it is incomplete.")))
        assertEquals(UiText.Raw("India_latest.map isn't a Mapsforge map, or it is incomplete."), vm.state.value.error)
        assertFalse(vm.state.value.isOpening)

        maps.pending.clear()
        vm.open(india)
        assertTrue(vm.state.value.isOpening)
        assertNull(vm.state.value.error)
    }

    @Test
    fun openingFromDiskTakesOnlyMapFiles() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(LocalPath("/tmp/notes.txt", "notes.txt")))
        vm.openFromDisk()
        assertNotNull(vm.state.value.error)
        assertNull(vm.state.value.file)

        val fromDisk = MapViewerViewModel(maps, OnePick(LocalPath("/data/maps/Pune.mbtiles", "Pune.mbtiles")))
        fromDisk.openFromDisk()
        assertEquals(OfflineMapFile("Pune.mbtiles", "/data/maps/Pune.mbtiles", OfflineMapKind.Raster, location = "/data/maps"), fromDisk.state.value.file)
    }

    @Test
    fun restylingKeepsTheMapShownUntilTheNewLookIsReadyAndCanGoBackToItsOwnTheme() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(india)
        val own = FakeMap(india)
        maps.finish(india, Result.success(own))

        vm.restyle(MapStyle("Night", byteArrayOf(1)))
        assertEquals("Night", vm.state.value.style)
        assertSame(own, vm.state.value.map, "the map stays on screen while the new style draws")
        val night = FakeMap(india)
        maps.finish(india, "Night", Result.success(night))
        assertTrue(own.closed)
        assertSame(night, vm.state.value.map)

        maps.pending.remove(india.path)
        vm.restyle(null)
        assertNull(vm.state.value.style)
        val again = FakeMap(india)
        maps.finish(india, Result.success(again))
        assertTrue(night.closed)
        assertSame(again, vm.state.value.map)
    }

    @Test
    fun aStyleThatFinishesAfterANewerOneIsClosedNotShown() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(india)
        maps.finish(india, Result.success(FakeMap(india)))
        vm.restyle(MapStyle("A", byteArrayOf(1)))
        vm.restyle(MapStyle("B", byteArrayOf(2)))
        val b = FakeMap(india)
        maps.finish(india, "B", Result.success(b))
        val a = FakeMap(india)
        maps.finish(india, "A", Result.success(a))
        assertTrue(a.closed)
        assertSame(b, vm.state.value.map)
        assertEquals("B", vm.state.value.style)
    }

    @Test
    fun openingWithAStyleShowsItsName() = runTest {
        val maps = ControlledMaps()
        val vm = MapViewerViewModel(maps, OnePick(null))
        vm.open(india, MapStyle("Night", byteArrayOf(1)))
        assertEquals("Night", vm.state.value.style)
        val night = FakeMap(india)
        maps.finish(india, "Night", Result.success(night))
        assertSame(night, vm.state.value.map)

        // The same map without a style is a different look, so it opens again.
        vm.open(india)
        assertTrue(night.closed)
        assertNull(vm.state.value.style)
    }
}
