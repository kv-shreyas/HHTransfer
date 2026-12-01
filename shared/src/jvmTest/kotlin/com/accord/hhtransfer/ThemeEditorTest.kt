package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapHitKind
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.featuresFor
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.MapTheme
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.domain.model.ThemeColors
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeNames
import com.accord.hhtransfer.domain.model.ThemeNumbers
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeSource
import com.accord.hhtransfer.domain.repository.MapThemeRepository
import com.accord.hhtransfer.domain.repository.OfflineMapRepository
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private val emptyTheme = MapTheme(null, null, emptyList(), emptyList())

private class StubMap(override val file: OfflineMapFile, val style: String?) : OfflineMap {
    override val info = OfflineMapInfo(GeoBounds(8.0, 68.0, 37.0, 97.0), 2, 20, style = style ?: "own", themePath = "/staging/maps/vector/India_latest.xml")
    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? = null
    override suspend fun featuresAt(point: GeoPoint, zoom: Int): List<MapHit> =
        listOf(MapHit(mapOf("name" to "NH 48", "highway" to "motorway"), MapHitKind.Line), MapHit(mapOf("natural" to "water"), MapHitKind.Area))
    override fun close() = Unit
}

/** Opens at once, remembering which style each map was drawn with. */
private class InstantMaps : OfflineMapRepository {
    override suspend fun open(file: OfflineMapFile): Result<OfflineMap> = Result.success(StubMap(file, null))
    override suspend fun openStyled(file: OfflineMapFile, style: MapStyle): Result<OfflineMap> = Result.success(StubMap(file, style.name))
}

/** A theme is its edits written out as text, so tests can see what was applied. */
private class FakeThemes : MapThemeRepository {
    val saved = mutableListOf<SavedTheme>()
    val staged = mutableListOf<Pair<SavedTheme, OfflineMapFile>>()
    var stagedOnHandhelds: String? = null

    override suspend fun read(path: String) = Result.success(ThemeSource(path.encodeToByteArray(), emptyTheme))
    override suspend fun apply(xml: ByteArray, edits: List<ThemeEdit>) =
        Result.success(ThemeSource((xml.decodeToString() + edits.joinToString("") { "+" + it::class.simpleName }).encodeToByteArray(), emptyTheme))
    override suspend fun library(workDirectory: String, stagedMaps: List<OfflineMapFile>) =
        Result.success(saved.map { it.copy(onHandhelds = it.path == stagedOnHandhelds) })
    override suspend fun save(workDirectory: String, mapName: String, name: String, xml: ByteArray): Result<SavedTheme> {
        val theme = SavedTheme(name, mapName, "$workDirectory/map-themes/$mapName/$name.xml")
        saved.removeAll { it.path == theme.path }
        saved += theme
        return Result.success(theme)
    }
    override suspend fun delete(theme: SavedTheme): Result<Unit> = Result.success(Unit).also { saved.removeAll { it.path == theme.path } }
    override suspend fun useOnHandhelds(workDirectory: String, theme: SavedTheme, map: OfflineMapFile): Result<Unit> {
        staged += theme to map
        stagedOnHandhelds = theme.path
        return Result.success(Unit)
    }
}

private object NoPicks : LocalPathPicker {
    override suspend fun pickFile() = null
    override suspend fun pickDirectory() = null
    override suspend fun pickSaveLocation(suggestedName: String) = null
}

private val india = OfflineMapFile("India_latest.map", "/staging/maps/vector/India_latest.map", OfflineMapKind.Vector)
private const val OWN_THEME = "/staging/maps/vector/India_latest.xml"

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeEditorTest {

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun editor(themes: FakeThemes = FakeThemes()): Triple<ThemeEditorViewModel, MapViewerViewModel, FakeThemes> {
        val viewer = MapViewerViewModel(InstantMaps(), NoPicks)
        val vm = ThemeEditorViewModel(themes, viewer)
        vm.refresh("/work", listOf(india))
        viewer.open(india)
        return Triple(vm, viewer, themes)
    }

    @Test
    fun everyChangeIsDrawnOnTheMapAndCanBeUndone() = runTest {
        val (vm, viewer) = editor()
        vm.startEditing(india, OWN_THEME)
        val session = assertNotNull(vm.state.value.session)
        assertEquals("India_latest.xml", session.baseName)
        assertFalse(session.hasUnsavedChanges)

        vm.change(ThemeEdit.Background(outside = false, color = "#FF000000"))
        advanceUntilIdle()
        assertEquals("$OWN_THEME+Background", vm.state.value.session!!.current.xml.decodeToString())
        assertTrue(vm.state.value.session!!.hasUnsavedChanges)
        assertEquals("India_latest.xml (edited)", viewer.state.value.style)

        vm.undo()
        advanceUntilIdle()
        assertEquals(OWN_THEME, vm.state.value.session!!.current.xml.decodeToString())
        assertFalse(vm.state.value.session!!.hasUnsavedChanges)
    }

    @Test
    fun savingPutsTheThemeInTheLibraryAndOffersItForTheHandhelds() = runTest {
        val (vm, viewer, themes) = editor()
        vm.startEditing(india, OWN_THEME)
        vm.change(ThemeEdit.ScaleText(1.5))
        advanceUntilIdle()
        vm.save("Big labels")
        advanceUntilIdle()

        val saved = themes.saved.single()
        assertEquals(SavedTheme("Big labels", "India_latest", "/work/map-themes/India_latest/Big labels.xml"), saved)
        val session = vm.state.value.session!!
        assertEquals(saved, session.savedAs)
        assertFalse(session.hasUnsavedChanges)
        assertEquals("Big labels", viewer.state.value.style)
        assertEquals(saved, vm.state.value.notice?.offerHandhelds)
        assertEquals(listOf(saved), vm.state.value.library)

        vm.useOnHandhelds(saved)
        advanceUntilIdle()
        assertEquals(saved to india, themes.staged.single())
        assertTrue(vm.state.value.library.single().onHandhelds)
    }

    @Test
    fun leavingWithUnsavedChangesPutsTheMapBackAsItWas() = runTest {
        val (vm, viewer) = editor()
        vm.startEditing(india, OWN_THEME)
        vm.change(ThemeEdit.ReplaceColor("#FFFFFFFF", "#FF000000"))
        advanceUntilIdle()
        assertEquals("India_latest.xml (edited)", viewer.state.value.style)

        vm.stopEditing()
        advanceUntilIdle()
        assertNull(vm.state.value.session)
        assertNull(viewer.state.value.style, "back to the map's own theme")
    }

    @Test
    fun editingASavedThemeStartsFromItAndShowsIt() = runTest {
        val themes = FakeThemes()
        val night = SavedTheme("Night", "India_latest", "/work/map-themes/India_latest/Night.xml")
        themes.saved += night
        val (vm, viewer) = editor(themes)
        advanceUntilIdle()

        vm.editSaved(night, india)
        advanceUntilIdle()
        val session = vm.state.value.session!!
        assertEquals(night, session.savedAs)
        assertEquals(night.path, session.base.xml.decodeToString())
        assertEquals("Night", viewer.state.value.style)
        assertEquals("Night", session.suggestedName)
    }

    @Test
    fun aMapWithoutAThemeFileOrNotStagedSaysWhy() = runTest {
        val (vm) = editor()
        vm.startEditing(india, themePath = null)
        assertNull(vm.state.value.session)
        assertTrue(vm.state.value.notice!!.isError)
        vm.dismissNotice()

        vm.useOnHandhelds(SavedTheme("Night", "Kerala", "/work/map-themes/Kerala/Night.xml"))
        assertTrue(vm.state.value.notice!!.isError)
    }

    @Test
    fun repeatedChangesToTheSameThingAreOneStepToUndo() {
        val width = ThemeEdit.SetProperty(listOf(1, 2), ThemeProperty.StrokeWidth, "2")
        val wider = ThemeEdit.SetProperty(listOf(1, 2), ThemeProperty.StrokeWidth, "3")
        assertEquals(listOf(wider), ThemeEditorViewModel.merge(listOf(width), wider))

        val other = ThemeEdit.SetProperty(listOf(3), ThemeProperty.StrokeWidth, "3")
        assertEquals(listOf(width, other), ThemeEditorViewModel.merge(listOf(width), other))

        val scaled = ThemeEditorViewModel.merge(listOf(ThemeEdit.ScaleText(2.0)), ThemeEdit.ScaleText(0.5))
        assertEquals(listOf(ThemeEdit.ScaleText(1.0)), scaled)

        // A saved edit is never folded into, or the save would silently change.
        assertEquals(listOf(width, wider), ThemeEditorViewModel.merge(listOf(width), wider, keepFrom = 1))
    }

    @Test
    fun coloursNumbersAndNamesAreWrittenTheWayThemesWriteThem() {
        assertEquals("#FFAABBCC", ThemeColors.normalize("#abc"))
        assertEquals("#FF6F00", ThemeColors.forTheme("#FFFF6F00"))
        assertEquals("#80FFFFFF", ThemeColors.forTheme("#80ffffff"))
        assertNull(ThemeColors.normalize("orange"))
        assertEquals("1.5", ThemeNumbers.format(1.5))
        assertEquals("2", ThemeNumbers.format(2.0))
        assertEquals("1.23", ThemeNumbers.format(1.23456))
        assertNull(ThemeNames.problem("Night"))
        assertNotNull(ThemeNames.problem("a/b"))
        assertNotNull(ThemeNames.problem("  "))
        assertNotNull(ThemeNames.problem(".hidden"))
    }

    @Test
    fun clickingTheMapFindsWhatIsThereWhileEditing() = runTest {
        val (vm) = editor()
        val here = GeoPoint(28.6, 77.2)
        vm.pickAt(here, 12.4)
        assertNull(vm.state.value.pick, "nothing to pick when no theme is being edited")

        vm.startEditing(india, OWN_THEME)
        vm.pickAt(here, 12.4)
        advanceUntilIdle()
        val pick = assertNotNull(vm.state.value.pick)
        assertEquals(here, pick.point)
        assertFalse(pick.isLooking)
        assertEquals(listOf("NH 48", null), pick.hits.map { it.name })
        assertEquals("highway=motorway", pick.hits.first().mainTag)

        vm.clearPick()
        assertNull(vm.state.value.pick)
        vm.pickAt(here, 12.0)
        advanceUntilIdle()
        vm.stopEditing()
        assertNull(vm.state.value.pick, "leaving the editor forgets the click")
    }

    @Test
    fun whatWasClickedIsMatchedToTheFeaturesThatDrawIt() {
        fun feature(key: String) = ThemeFeature(key, ThemeCategory.Other, key, emptyList())
        val theme = MapTheme(
            null, null,
            listOf(feature("highway=*"), feature("highway=motorway|trunk"), feature("natural=water"), feature("place=city"), feature("other")),
            emptyList(),
        )
        val hits = listOf(
            MapHit(mapOf("highway" to "motorway", "name" to "NH 48"), MapHitKind.Line),
            MapHit(mapOf("natural" to "water"), MapHitKind.Area),
        )
        // The motorway's own rule before the catch-all highway rule, then the lake.
        assertEquals(listOf("highway=motorway|trunk", "highway=*", "natural=water"), theme.featuresFor(hits).map { it.key })
        assertTrue(theme.featuresFor(listOf(MapHit(mapOf("name" to "Nowhere"), MapHitKind.Point))).isEmpty())
    }

    @Test
    fun coloursTriedInThePickerReplaceEachOtherAndCancelPutsThemBack() = runTest {
        val (vm, viewer) = editor()
        vm.startEditing(india, OWN_THEME)
        val before = listOf<ThemeEdit>(ThemeEdit.ScaleText(1.2))
        vm.replaceEdits(before)
        advanceUntilIdle()

        // Trying two colours leaves one change, not two.
        vm.replaceEdits(before + ThemeEdit.Background(outside = false, color = "#FF111111"))
        vm.replaceEdits(before + ThemeEdit.Background(outside = false, color = "#FF222222"))
        advanceUntilIdle()
        assertEquals(before + ThemeEdit.Background(outside = false, color = "#FF222222"), vm.state.value.session!!.edits)
        assertEquals("$OWN_THEME+ScaleText+Background", vm.state.value.session!!.current.xml.decodeToString())
        assertEquals("India_latest.xml (edited)", viewer.state.value.style)

        // Cancel.
        vm.replaceEdits(before)
        advanceUntilIdle()
        assertEquals(before, vm.state.value.session!!.edits)
        assertEquals("$OWN_THEME+ScaleText", vm.state.value.session!!.current.xml.decodeToString())
    }
}
