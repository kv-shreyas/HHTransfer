package com.accord.hhtransfer.data

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.data.map.FileOfflineMapRepository
import com.accord.hhtransfer.data.map.MapsforgeMap
import com.accord.hhtransfer.data.map.SidecarInfo
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import java.io.File
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class OfflineMapRepositoryTest {

    private val repository = FileOfflineMapRepository()
    private val root = createTempDirectory("hhtransfer-maps").toFile()

    /** An MBTiles file with one tile per entry of [tiles], keyed by zoom, column and TMS row. */
    private fun mbtiles(name: String, tiles: Map<Triple<Int, Int, Int>, ByteArray>, metadata: Map<String, String> = emptyMap()): File {
        val file = File(root, name)
        DriverManager.getConnection("jdbc:sqlite:${file.path}").use { db ->
            db.createStatement().use {
                it.execute("CREATE TABLE metadata (name TEXT, value TEXT)")
                it.execute("CREATE TABLE tiles (zoom_level INTEGER, tile_column INTEGER, tile_row INTEGER, tile_data BLOB)")
                it.execute("CREATE UNIQUE INDEX tile_index ON tiles (zoom_level, tile_column, tile_row)")
            }
            metadata.forEach { (key, value) ->
                db.prepareStatement("INSERT INTO metadata VALUES (?, ?)").use { it.setString(1, key); it.setString(2, value); it.executeUpdate() }
            }
            tiles.forEach { (key, data) ->
                db.prepareStatement("INSERT INTO tiles VALUES (?, ?, ?, ?)").use {
                    it.setInt(1, key.first); it.setInt(2, key.second); it.setInt(3, key.third); it.setBytes(4, data); it.executeUpdate()
                }
            }
        }
        return file
    }

    private fun raster(file: File) = OfflineMapFile(file.name, file.path, OfflineMapKind.Raster)

    @Test
    fun rasterTilesAreReadWithRowsFlippedFromTms() = runBlocking<Unit> {
        // At zoom 3 there are 8 rows, so XYZ row 2 is TMS row 5.
        val tile = byteArrayOf(1, 2, 3)
        val file = mbtiles("city.mbtiles", mapOf(Triple(3, 4, 5) to tile, Triple(5, 0, 0) to byteArrayOf(9)), mapOf("bounds" to "76.9,28.7,77.3,29.0", "format" to "jpg"))
        val map = repository.open(raster(file)).getOrThrow()
        assertContentEquals(tile, map.tile(3, 4, 2))
        assertNull(map.tile(3, 4, 5))
        assertEquals(3, map.info.minZoom)
        assertEquals(5, map.info.maxZoom)
        assertEquals(GeoBounds(28.7, 76.9, 29.0, 77.3), map.info.bounds)
        assertEquals("JPG tiles", map.info.style)

        map.close()
        assertNull(map.tile(3, 4, 2), "a closed map gives no tiles")
    }

    @Test
    fun smartNavsJsonNextToARasterMapGivesItsAreaAndCentre() = runBlocking<Unit> {
        val file = mbtiles("Delhi.mbtiles", mapOf(Triple(10, 1, 1) to byteArrayOf(1)))
        File(root, "Delhi.json").writeText(
            """{"zoom_min":10,"zoom_max":15,"center_latitude":28.87,"center_longitude":77.10,"min_latitude":28.73,"min_longitude":76.93,"max_latitude":29.0,"max_longitude":77.26}""",
        )
        val info = repository.open(raster(file)).getOrThrow().info
        assertEquals(GeoBounds(28.73, 76.93, 29.0, 77.26), info.bounds)
        assertEquals(GeoPoint(28.87, 77.10), info.start)
        assertEquals(15, info.maxViewZoom, "SmartNav stops zooming in at the .json's zoom_max")
    }

    @Test
    fun withoutAJsonARasterMapHasNoZoomLimitOfItsOwn() = runBlocking<Unit> {
        assertNull(repository.open(raster(mbtiles("plain.mbtiles", mapOf(Triple(3, 1, 1) to byteArrayOf(1))))).getOrThrow().info.maxViewZoom)
    }

    @Test
    fun vectorThemesAreFoundTheWaySmartNavFindsThem() {
        val vector = File(root, "vector").apply { mkdirs() }
        val india = File(vector, "India_latest.map").apply { writeText("") }
        val coast = File(vector, "coast.shp.map").apply { writeText("") }
        val bare = File(vector, "bare.map").apply { writeText("") }
        File(vector, "India_latest.xml").writeText("")
        File(vector, "coast.shp.xml").writeText("")
        assertEquals("India_latest.xml", MapsforgeMap.themeFileFor(india)?.name)
        assertEquals("coast.shp.xml", MapsforgeMap.themeFileFor(coast)?.name)
        assertNull(MapsforgeMap.themeFileFor(bare), "no theme means Mapsforge's default, as in SmartNav")

        // SmartNav's base map is styled by base_config.xml, not a same-named file.
        val base = File(root, "base_world.map").apply { writeText("") }
        assertNull(MapsforgeMap.themeFileFor(base))
        File(root, "base_config.xml").writeText("")
        assertEquals("base_config.xml", MapsforgeMap.themeFileFor(base)?.name)
    }

    @Test
    fun withoutAnyBoundsTheAreaComesFromTheTiles() = runBlocking<Unit> {
        // The single tile at zoom 1, column 1, TMS row 1 is the north-east quarter of the world.
        val info = repository.open(raster(mbtiles("quarter.mbtiles", mapOf(Triple(1, 1, 1) to byteArrayOf(1))))).getOrThrow().info
        val bounds = info.bounds!!
        assertEquals(0.0, bounds.west, 1e-9)
        assertEquals(180.0, bounds.east, 1e-9)
        assertEquals(0.0, bounds.south, 1e-9)
        assertTrue(bounds.north > 85)
    }

    @Test
    fun filesThatAreNotMapsAreRefusedWithAReason() = runBlocking<Unit> {
        val empty = repository.open(raster(mbtiles("empty.mbtiles", emptyMap()))).exceptionOrNull()
        assertIs<HostError.InvalidInput>(empty)
        assertEquals(ValidationProblem.MbTilesNoTiles("empty.mbtiles"), (empty as HostError.Invalid).problem)

        val text = File(root, "notes.mbtiles").apply { writeText("not a database") }
        assertIs<HostError.InvalidInput>(repository.open(raster(text)).exceptionOrNull())

        val half = File(root, "copying.map").apply { writeBytes(ByteArray(64)) }
        val vector = repository.open(OfflineMapFile(half.name, half.path, OfflineMapKind.Vector)).exceptionOrNull()
        assertIs<HostError.InvalidInput>(vector)
        assertEquals(ValidationProblem.NotMapsforgeMap("copying.map"), (vector as HostError.Invalid).problem)

        val gone = repository.open(OfflineMapFile("gone.map", File(root, "gone.map").path, OfflineMapKind.Vector)).exceptionOrNull()
        assertIs<HostError.InvalidInput>(gone)
    }

    @Test
    fun sidecarFieldsAreReadWhateverTheirOrderOrSpacing() {
        val info = SidecarInfo.parse("{ \"max_longitude\" : 1.5e2, \"min_latitude\":-10, \"max_latitude\": 10.25,\n \"min_longitude\": -20 }")
        assertEquals(GeoBounds(-10.0, -20.0, 10.25, 150.0), info.bounds)
        assertNull(info.center)
    }
}
