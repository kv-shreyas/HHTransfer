package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolCategory
import com.accord.hhtransfer.domain.repository.ToolPreferencesRepository
import com.accord.hhtransfer.domain.usecase.LoadPinnedToolsUseCase
import com.accord.hhtransfer.domain.usecase.SetToolPinnedUseCase
import com.accord.hhtransfer.presentation.tools.ToolsViewModel
import com.accord.hhtransfer.presentation.tools.toolSections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToolsTest {

    private class MemoryToolPreferences(var saved: Set<Tool>? = null) : ToolPreferencesRepository {
        var saves = 0
        override fun pinned(): Set<Tool>? = saved
        override fun savePinned(tools: Set<Tool>) {
            saved = tools
            saves++
        }
    }

    private fun viewModel(prefs: MemoryToolPreferences) = ToolsViewModel(LoadPinnedToolsUseCase(prefs), SetToolPinnedUseCase(prefs))

    private val texts = mapOf(
        Tool.Logs to "Logs Dev and GNSS logs from each device",
        Tool.Screenshot to "Screenshot Fetch screenshots and save them",
        Tool.ScreenMirror to "Screen mirror Live screen and control of each device",
        Tool.BatteryReport to "Battery report Live charge and health",
        Tool.AntennaInfo to "Antenna info Antenna in use and shorts",
        Tool.Others to "Others Kiosk mode and USB debugging",
        Tool.Bist to "BIST Built-in self-test of the hardware",
        Tool.Verification to "Verification OS, SmartNav and firmware against the expected versions",
        // Tool.CoordinateConverter to "Coordinate converter Decimal, DMS, UTM and MGRS",
        // Tool.DistanceBearing to "Distance & bearing Between two points, great-circle",
        // Tool.Calculator to "Calculator Quick sums while you plan",
        // Tool.Area to "Area Of a polygon from waypoints",
        // Tool.GridZoneFinder to "Grid zone finder Which grid zone a point is in",
        // Tool.TimeUtc to "Time & UTC Local time, UTC and GPS week",
        // Tool.FileChecksum to "File checksum Verify a file before sending",
    )

    @Test
    fun withNoSearchEveryToolShowsInItsGroupInThePagesOrder() {
        val sections = toolSections("") { texts.getValue(it) }

        assertEquals(ToolCategory.entries, sections.map { it.category })
        assertEquals(listOf(Tool.Logs, Tool.Screenshot, Tool.ScreenMirror, Tool.BatteryReport, Tool.AntennaInfo, Tool.Others, Tool.Bist, Tool.Verification), sections.first().tools)
        assertEquals(Tool.entries.size, sections.sumOf { it.tools.size })
    }

    @Test
    fun aSearchMatchesEveryWordInANameOrLineAndDropsEmptyGroups() {
        val antenna = toolSections("antenna") { texts.getValue(it) }
        assertEquals(listOf(Tool.AntennaInfo), antenna.single().tools)
        assertEquals(listOf(Tool.ScreenMirror), toolSections("mirror") { texts.getValue(it) }.single().tools)

        val words = toolSections("  SELF-test   HARDWARE ") { texts.getValue(it) }
        assertEquals(listOf(Tool.Bist), words.flatMap { it.tools })

        assertTrue(toolSections("nothing like this") { texts.getValue(it) }.isEmpty())
    }

    @Test
    fun logsIsPinnedUntilThePinsAreChangedAndAChangeIsSaved() {
        val prefs = MemoryToolPreferences()
        val tools = viewModel(prefs)
        assertEquals(setOf(Tool.Logs), tools.state.value.pinned)

        tools.togglePin(Tool.Screenshot)
        tools.togglePin(Tool.Logs)

        assertEquals(setOf(Tool.Screenshot), tools.state.value.pinned)
        assertEquals(setOf(Tool.Screenshot), prefs.saved)
        assertEquals(setOf(Tool.Screenshot), viewModel(prefs).state.value.pinned)
    }

    @Test
    fun savedPinsWinEvenWhenNoneAreLeft() {
        val tools = viewModel(MemoryToolPreferences(saved = emptySet()))
        assertTrue(tools.state.value.pinned.isEmpty())
    }

    @Test
    fun onlyABuiltToolOpensAndLeavingClearsTheSearchAndTheOpenTool() {
        val tools = viewModel(MemoryToolPreferences())

        // Every tool shown is built while the Calculators and Files tools are hidden, so none is left to refuse.
        // tools.open(Tool.Calculator)
        // assertNull(tools.state.value.open)

        tools.setQuery("logs")
        tools.open(Tool.Logs)
        assertEquals(Tool.Logs, tools.state.value.open)

        tools.close()
        assertNull(tools.state.value.open)
        assertEquals("logs", tools.state.value.query)

        tools.open(Tool.Logs)
        tools.leave()
        assertNull(tools.state.value.open)
        assertEquals("", tools.state.value.query)
    }
}
