package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.map.FileMapThemeRepository
import com.accord.hhtransfer.data.map.ThemeXml
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeStyleKind
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** A cut-down theme with the shapes SmartNav's Elevate theme has: nested rules, qualifiers, labels. */
private val THEME = """
<?xml version="1.0" encoding="UTF-8"?>
<!-- licence header stays -->
<rendertheme xmlns="http://mapsforge.org/renderTheme" map-background="#F5F0E5" map-background-outside="#E5DDC8" version="5">
    <rule e="way" k="highway" v="*">
        <rule e="way" k="highway" v="motorway" zoom-min="8">
            <line stroke="#BF360C" stroke-width="1.5" />
            <rule e="way" k="tunnel" v="yes">
                <line stroke="#BF360C" stroke-width="1.5" />
            </rule>
            <pathText k="name" fill="#000000" stroke="#FFFFFF" stroke-width="2" font-size="11" />
        </rule>
        <rule e="way" k="highway" v="footway|path" zoom-min="13">
            <line stroke="#80FFFFFF" stroke-width="0.5" stroke-dasharray="2,2" />
        </rule>
    </rule>
    <rule e="way" k="natural" v="water">
        <area fill="#B5D0D0" />
    </rule>
    <rule e="node" k="place" v="city">
        <caption k="name" fill="#000000" stroke="#FFFFFF" stroke-width="2" font-size="14" />
    </rule>
    <rule e="node" k="amenity" v="fuel">
        <symbol src="file:ele-res/fuel.svg" />
        <circle radius="2" fill="#BF360C" />
    </rule>
</rendertheme>
""".trimIndent().toByteArray()

class ThemeXmlTest {

    @Test
    fun stylesAreGroupedByWhatTheyDraw() {
        val theme = ThemeXml.read(THEME)
        assertEquals("#FFF5F0E5", theme.background)
        assertEquals("#FFE5DDC8", theme.outsideBackground)

        val motorway = theme.features.single { it.key == "highway=motorway" }
        assertEquals("Motorway", motorway.title)
        assertEquals(ThemeCategory.Roads, motorway.category)
        // The tunnel's line looks the same as the road's, so they are one style with two rules.
        val line = motorway.styles.single { it.kind == ThemeStyleKind.Line }
        assertEquals(listOf(0, 1), line.ids)
        assertEquals(8, line.zoomMin)
        assertEquals("#FFBF360C", line.values[ThemeProperty.Stroke])
        assertEquals("1.5", line.values[ThemeProperty.StrokeWidth])
        assertTrue(motorway.hasLabels && motorway.hasShapes)

        val paths = theme.features.single { it.key == "highway=footway|path" }
        assertEquals("Footway, path", paths.title)
        assertEquals(ThemeCategory.Paths, paths.category)
        assertEquals(ThemeCategory.Water, theme.features.single { it.key == "natural=water" }.category)
        assertEquals(ThemeCategory.Places, theme.features.single { it.key == "place=city" }.category)
        // Icons are files, so a fuel station only offers its dot.
        assertEquals(listOf(ThemeStyleKind.Circle), theme.features.single { it.key == "amenity=fuel" }.styles.map { it.kind })
    }

    @Test
    fun everyColourIsCountedMostUsedFirst() {
        val colors = ThemeXml.read(THEME).colors
        assertEquals("#FFBF360C", colors.first().argb)
        assertEquals(3, colors.first().uses)
        assertTrue(colors.any { it.argb == "#80FFFFFF" }, "a see-through colour keeps its alpha")
    }

    @Test
    fun editsChangeOnlyWhatTheySay() {
        val edited = ThemeXml.apply(
            THEME,
            listOf(
                ThemeEdit.ReplaceColor("#FFBF360C", "#FF0000FF"),
                ThemeEdit.SetProperty(listOf(0, 1), ThemeProperty.StrokeWidth, "3.25"),
                ThemeEdit.ScaleText(2.0),
                ThemeEdit.Background(outside = false, color = "#FF101010"),
            ),
        )
        val theme = ThemeXml.read(edited)
        assertEquals("#FF101010", theme.background)
        assertTrue(theme.colors.none { it.argb == "#FFBF360C" })
        val motorway = theme.features.single { it.key == "highway=motorway" }
        val line = motorway.styles.single { it.kind == ThemeStyleKind.Line }
        assertEquals("#FF0000FF", line.values[ThemeProperty.Stroke])
        assertEquals("3.25", line.values[ThemeProperty.StrokeWidth])
        assertEquals("22", motorway.styles.single { it.kind == ThemeStyleKind.PathText }.values[ThemeProperty.FontSize])
        assertEquals("28", theme.features.single { it.key == "place=city" }.styles.single().values[ThemeProperty.FontSize])

        val text = edited.decodeToString()
        assertTrue("licence header stays" in text, "comments survive")
        assertTrue("stroke=\"#0000FF\"" in text, "opaque colours are written without alpha")
        assertTrue("stroke-dasharray=\"2,2\"" in text, "attributes the editor doesn't know are kept")
        assertTrue("file:ele-res/fuel.svg" in text, "icons are untouched")
    }

    @Test
    fun noEditsLeavesTheFileExactlyAsItWas() {
        assertContentEquals(THEME, ThemeXml.apply(THEME, emptyList()))
    }

    @Test
    fun onlyThemeFilesAreReadAndTheyCantPullInOtherFiles() {
        assertFailsWith<HostError.InvalidInput> { ThemeXml.read("<html/>".toByteArray()) }
        assertFailsWith<HostError.InvalidInput> { ThemeXml.read("not xml".toByteArray()) }
        val sneaky = """<?xml version="1.0"?><!DOCTYPE r [<!ENTITY x SYSTEM "file:///etc/passwd">]><rendertheme>&x;</rendertheme>"""
        assertFailsWith<HostError.InvalidInput> { ThemeXml.read(sneaky.toByteArray()) }
    }
}

class FileMapThemeRepositoryTest {

    private val repository = FileMapThemeRepository()
    private val root = createTempDirectory("hhtransfer-themes").toFile()
    private val work = File(root, "work").apply { mkdirs() }
    private val vector = File(root, "staging/maps/vector").apply { mkdirs() }
    private val mapFile = File(vector, "India_latest.map").apply { writeText("map") }
    private val map = OfflineMapFile(mapFile.name, mapFile.path, OfflineMapKind.Vector)

    @Test
    fun savedThemesAreListedByMapAndKnowWhichIsOnTheHandhelds() = runBlocking<Unit> {
        File(vector, "India_latest.xml").writeBytes(THEME)
        val night = repository.save(work.path, "India_latest", "Night", "night".toByteArray()).getOrThrow()
        assertEquals(File(work, "map-themes/India_latest/Night.xml").path, night.path)

        val before = repository.library(work.path, listOf(map)).getOrThrow()
        assertEquals(listOf("Night"), before.map { it.name })
        assertFalse(before.single().onHandhelds)

        repository.useOnHandhelds(work.path, night, map).getOrThrow()
        assertEquals("night", File(vector, "India_latest.xml").readText(), "staged next to the map, for Clone")

        val after = repository.library(work.path, listOf(map)).getOrThrow()
        // What was staged before is kept, so it can be put back.
        assertEquals(listOf("Night", "Original"), after.map { it.name })
        assertContentEquals(THEME, File(after.single { it.name == "Original" }.path).readBytes())
        assertTrue(after.single { it.name == "Night" }.onHandhelds)
        assertFalse(after.single { it.name == "Original" }.onHandhelds)
    }

    @Test
    fun thePreviousThemeIsKeptOnlyOnce() = runBlocking<Unit> {
        File(vector, "India_latest.xml").writeBytes(THEME)
        val a = repository.save(work.path, "India_latest", "A", "a".toByteArray()).getOrThrow()
        val b = repository.save(work.path, "India_latest", "B", "b".toByteArray()).getOrThrow()
        repository.useOnHandhelds(work.path, a, map).getOrThrow()
        repository.useOnHandhelds(work.path, b, map).getOrThrow()
        assertEquals(listOf("A", "B", "Original"), repository.library(work.path, listOf(map)).getOrThrow().map { it.name })
    }

    @Test
    fun aMapWithNoThemeYetGetsOne() = runBlocking<Unit> {
        val night = repository.save(work.path, "India_latest", "Night", "night".toByteArray()).getOrThrow()
        repository.useOnHandhelds(work.path, night, map).getOrThrow()
        assertEquals("night", File(vector, "India_latest.xml").readText())
        assertEquals(listOf("Night"), repository.library(work.path, listOf(map)).getOrThrow().map { it.name })
    }

    @Test
    fun savingUnderTheSameNameReplacesAndBadNamesAreRefused() = runBlocking<Unit> {
        repository.save(work.path, "India_latest", "Night", "one".toByteArray()).getOrThrow()
        val again = repository.save(work.path, "India_latest", "Night", "two".toByteArray()).getOrThrow()
        assertEquals("two", File(again.path).readText())
        assertIs<HostError.InvalidInput>(repository.save(work.path, "India_latest", "../escape", "x".toByteArray()).exceptionOrNull())
        assertIs<HostError.InvalidInput>(repository.save(work.path, "../India", "Night", "x".toByteArray()).exceptionOrNull())
    }

    @Test
    fun deletingRemovesTheThemeAndItsEmptyFolder() = runBlocking<Unit> {
        val night = repository.save(work.path, "India_latest", "Night", "night".toByteArray()).getOrThrow()
        repository.delete(night).getOrThrow()
        assertFalse(File(night.path).exists())
        assertFalse(File(work, "map-themes/India_latest").exists())
        assertTrue(repository.library(work.path, listOf(map)).getOrThrow().isEmpty())
    }

    @Test
    fun aThemeIsReadAndEditedThroughTheRepository() = runBlocking<Unit> {
        val file = File(vector, "India_latest.xml").apply { writeBytes(THEME) }
        val source = repository.read(file.path).getOrThrow()
        assertNotNull(source.theme.background)
        val edited = repository.apply(source.xml, listOf(ThemeEdit.Background(outside = true, color = "#FF000000"))).getOrThrow()
        assertEquals("#FF000000", edited.theme.outsideBackground)
        assertContentEquals(THEME, file.readBytes(), "editing never touches the file")
    }
}
