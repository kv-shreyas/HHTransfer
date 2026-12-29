package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.AntennaUsed
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.BatteryReportCsv
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.NamedBatteryReport
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AntennaInfoRepository
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import com.accord.hhtransfer.domain.repository.RefreshRatePreferencesRepository
import com.accord.hhtransfer.domain.repository.TextFileWriter
import com.accord.hhtransfer.domain.usecase.ExportBatteryReportUseCase
import com.accord.hhtransfer.domain.usecase.LoadRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.SaveRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.WatchAntennaInfoUseCase
import com.accord.hhtransfer.domain.usecase.WatchBatteryReportUseCase
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.tools.AntennaInfoField
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.BatteryInfoField
import com.accord.hhtransfer.presentation.tools.BatteryInfoFormat
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import com.accord.hhtransfer.presentation.tools.LiveRead
import com.accord.hhtransfer.presentation.tools.antennaInfoItems
import com.accord.hhtransfer.presentation.tools.batteryInfoItems
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.flow.toList

private fun report(
    percent: Int?,
    health: BatteryHealth = BatteryHealth.Good,
    serviceHealth: String? = null,
) = BatteryReport(
    summary = BatteryInfo(percent, BatteryStatus.Discharging, PowerSource.None, health, 10_000),
    temperatureC = 31.2, voltageMv = 3_900, currentMa = -850, averageCurrentMa = null,
    fullChargeMah = 9_400, remainingChargeMah = 7_300, secondsToFull = null, secondsToEmpty = 21_600,
    emptyVoltageMv = 3_300, processorTemperatureC = 45.0,
    serviceStatus = "Discharging", serviceHealth = serviceHealth,
)

private class Batteries(val reports: MutableMap<String, BatteryReport>) : BatteryReportRepository {
    val asked = mutableListOf<String>()
    override suspend fun report(deviceId: String): Result<BatteryReport> {
        asked += deviceId
        return reports[deviceId]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("The device isn't answering."))
    }
}

private class Antennas(val infos: MutableMap<String, AntennaInfo> = mutableMapOf()) : AntennaInfoRepository {
    override suspend fun antennaInfo(deviceId: String): Result<AntennaInfo> =
        infos[deviceId]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("No antenna service."))
}

private class Written : TextFileWriter {
    val files = mutableMapOf<String, String>()
    override suspend fun writeText(path: String, text: String) = Result.success(Unit).also { files[path] = text }
}

private class RatePreferences(val saved: MutableMap<Tool, RefreshRate> = mutableMapOf()) : RefreshRatePreferencesRepository {
    override fun refreshRate(tool: Tool) = saved[tool]
    override fun saveRefreshRate(tool: Tool, rate: RefreshRate) {
        saved[tool] = rate
    }
}

private class SaveHere : LocalPathPicker {
    override suspend fun pickFile(): LocalPath? = null
    override suspend fun pickDirectory(): LocalPath? = null
    override suspend fun pickSaveLocation(suggestedName: String) = LocalPath("/home/me/$suggestedName", suggestedName)
}

private fun handheld(id: String) = UsbDevice(id, "Unit $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class BatteryReportTest {
    private val main = UnconfinedTestDispatcher()
    private var now = 5_000L

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun tool(
        batteries: Batteries,
        workspace: Written = Written(),
        preferences: RatePreferences = RatePreferences(),
    ) =
        BatteryReportViewModel(
            WatchBatteryReportUseCase(batteries), LoadRefreshRateUseCase(preferences), SaveRefreshRateUseCase(preferences),
            ExportBatteryReportUseCase(workspace), SaveHere(),
        ) { now }

    private fun antennaTool(antennas: Antennas, preferences: RatePreferences = RatePreferences()) =
        AntennaInfoViewModel(WatchAntennaInfoUseCase(antennas), LoadRefreshRateUseCase(preferences), SaveRefreshRateUseCase(preferences)) { now }

    @Test
    fun belowFifteenPercentIsLowAndAnUnwellBatteryNeedsAttention() {
        assertTrue(report(9).isLow)
        assertFalse(report(15).isLow)
        assertFalse(report(null).isLow)
        assertFalse(report(80).needsAttention)
        assertTrue(report(80, BatteryHealth.Overheat).needsAttention)
        assertTrue(report(80, BatteryHealth.Unknown, serviceHealth = "Dead").needsAttention)
        assertFalse(report(80, BatteryHealth.Unknown, serviceHealth = "good").needsAttention)
    }

    @Test
    fun watchingAsksOnceThenAgainEveryFewSecondsAndShowsEachChange() {
        val batteries = Batteries(mutableMapOf("a" to report(78)))
        val tool = tool(batteries)
        tool.watch(listOf(handheld("a")))
        tool.watch(listOf(handheld("a")))
        assertEquals(listOf("a"), batteries.asked, "ticking again doesn't start a second watch")
        assertEquals(5_000L, assertIs<LiveRead.Read<BatteryReport>>(tool.state.value.live.reads["a"]).atEpochMs)
        assertTrue(tool.state.value.live.isLive("a"))

        now = 6_000L
        main.scheduler.advanceTimeBy(1_001)
        assertEquals(listOf("a", "a"), batteries.asked)
        assertEquals(5_000L, assertIs<LiveRead.Read<BatteryReport>>(tool.state.value.live.reads["a"]).atEpochMs, "nothing changed")

        batteries.reports["a"] = report(77)
        now = 7_000L
        main.scheduler.advanceTimeBy(1_000)
        val read = assertIs<LiveRead.Read<BatteryReport>>(tool.state.value.live.reads["a"])
        assertEquals(77, read.value.summary.levelPercent)
        assertEquals(7_000L, read.atEpochMs)

        tool.stopWatching()
        main.scheduler.advanceTimeBy(30_000)
        assertEquals(3, batteries.asked.size, "leaving the tool stops asking")
        assertFalse(tool.state.value.live.isLive("a"))
        assertEquals(77, tool.state.value.live.valueOf("a")?.summary?.levelPercent, "what was read stays")
    }

    @Test
    fun everySecondUnlessAnotherRateWasChosenWhichIsKeptAndUsedAtOnce() {
        assertEquals(RefreshRate.OneSecond, tool(Batteries(mutableMapOf())).state.value.live.refreshRate)
        assertEquals(
            RefreshRate.TenSeconds,
            tool(Batteries(mutableMapOf()), preferences = RatePreferences(mutableMapOf(Tool.BatteryReport to RefreshRate.TenSeconds)))
                .state.value.live.refreshRate,
        )

        val preferences = RatePreferences()
        val batteries = Batteries(mutableMapOf("a" to report(78)))
        val tool = tool(batteries, preferences = preferences)
        tool.watch(listOf(handheld("a")))
        now = 9_000L
        tool.setRefreshRate(RefreshRate.FiveSeconds)
        assertEquals(mapOf(Tool.BatteryReport to RefreshRate.FiveSeconds), preferences.saved, "kept for this tool alone")
        assertEquals(RefreshRate.FiveSeconds, tool.state.value.live.refreshRate)
        assertEquals(listOf("a", "a"), batteries.asked, "the watch starts again at the new rate")
        assertEquals(5_000L, assertIs<LiveRead.Read<BatteryReport>>(tool.state.value.live.reads["a"]).atEpochMs, "unchanged, so not updated")

        main.scheduler.advanceTimeBy(4_000)
        assertEquals(2, batteries.asked.size, "nothing before five seconds")
        main.scheduler.advanceTimeBy(1_001)
        assertEquals(3, batteries.asked.size)
        tool.stopWatching()
    }

    @Test
    fun untickingStopsADevicesWatchAndAFailedOneWaitsForTryAgain() {
        val batteries = Batteries(mutableMapOf("a" to report(78)))
        val tool = tool(batteries)
        tool.watch(listOf(handheld("a"), handheld("b")))
        assertIs<LiveRead.Failed>(tool.state.value.live.reads["b"])
        assertFalse(tool.state.value.live.isLive("b"))

        tool.watch(listOf(handheld("b")))
        assertFalse("a" in tool.state.value.live.watching)
        assertEquals(listOf("a", "b"), batteries.asked, "a failed device isn't asked again by itself")

        batteries.reports["b"] = report(40)
        tool.read(handheld("b"))
        assertEquals(40, tool.state.value.live.valueOf("b")?.summary?.levelPercent)
        assertTrue(tool.state.value.live.isLive("b"))
        tool.stopWatching()
    }

    @Test
    fun theAntennaToolWatchesEachDeviceAtItsOwnRate() {
        val antennas = Antennas(mutableMapOf("a" to AntennaInfo(AntennaUsed.Internal, internalShorted = false, externalShorted = false)))
        val preferences = RatePreferences(mutableMapOf(Tool.BatteryReport to RefreshRate.TenSeconds))
        val tool = antennaTool(antennas, preferences)
        assertEquals(RefreshRate.OneSecond, tool.state.value.refreshRate, "the battery's rate is its own")
        tool.watch(listOf(handheld("a"), handheld("b")))
        assertEquals(AntennaUsed.Internal, tool.state.value.valueOf("a")?.antennaUsed)
        assertIs<LiveRead.Failed>(tool.state.value.reads["b"])
        assertTrue(tool.state.value.isLive("a"))

        antennas.infos["a"] = AntennaInfo(AntennaUsed.External, internalShorted = false, externalShorted = true)
        now = 6_000L
        main.scheduler.advanceTimeBy(1_001)
        assertTrue(tool.state.value.valueOf("a")?.anyShorted == true)
        assertEquals(6_000L, assertIs<LiveRead.Read<AntennaInfo>>(tool.state.value.reads["a"]).atEpochMs)

        tool.setRefreshRate(RefreshRate.TwoSeconds)
        assertEquals(RefreshRate.TwoSeconds, preferences.saved[Tool.AntennaInfo])
        assertEquals(RefreshRate.TenSeconds, preferences.saved[Tool.BatteryReport])
        tool.stopWatching()
    }

    @Test
    fun theAntennaSectionIsWrittenAsSmartNavWritesIt() {
        assertEquals(
            listOf("external", "true", null),
            antennaInfoItems(AntennaInfo(AntennaUsed.External, internalShorted = true, externalShorted = null)).map { it.value },
        )
        assertEquals(AntennaInfoField.entries, antennaInfoItems(AntennaInfo(AntennaUsed.Unknown, null, null)).map { it.field })
    }

    @Test
    fun theWatchGivesOnlyChangesAndEndsOnAFailedRead() = runTest {
        val answers = ArrayDeque(listOf(report(50), report(50), report(49)))
        val repository = object : BatteryReportRepository {
            override suspend fun report(deviceId: String): Result<BatteryReport> =
                answers.removeFirstOrNull()?.let { Result.success(it) } ?: Result.failure(IllegalStateException("gone"))
        }
        val seen = WatchBatteryReportUseCase(repository)("a", intervalMs = 1_000).toList()
        assertEquals(listOf(50, 49), seen.mapNotNull { it.getOrNull()?.summary?.levelPercent })
        assertTrue(seen.last().isFailure)
    }

    @Test
    fun exportingSavesWhatWasReadAsCsvWhereChosen() = runTest {
        val workspace = Written()
        val tool = tool(Batteries(mutableMapOf("a" to report(78))), workspace)
        tool.watch(listOf(handheld("a"), handheld("b")))
        tool.export(listOf(handheld("a"), handheld("b")))
        tool.stopWatching()

        val (path, text) = workspace.files.entries.single()
        assertEquals("/home/me/battery-report.csv", path)
        val lines = text.lines()
        assertTrue(lines[0].startsWith("Device,Read at (epoch ms),Charge (%),Status"))
        assertEquals("Unit a,5000,78,Discharging,None,Good,10000,9400,7300,31.2,3900,-850,,,21600,3300,45.0,Discharging,", lines[1])
        assertEquals(2, lines.count { it.isNotEmpty() }, "the heading and one device")
        assertTrue(lines.none { it.startsWith("Unit b") }, "a device that wasn't read isn't exported")
        assertNotNull(tool.state.value.message)
    }

    @Test
    fun csvQuotesValuesHoldingCommasOrQuotes() {
        val csv = BatteryReportCsv.write(listOf(NamedBatteryReport("Unit \"7\", bay 2", 1, report(50))))
        assertTrue(csv.lines()[1].startsWith("\"Unit \"\"7\"\", bay 2\",1,50,"))
    }

    @Test
    fun theCardListsSmartNavsBatterySectionInItsOrderAndUnits() {
        val items = batteryInfoItems(report(78))
        assertEquals(BatteryInfoField.entries, items.map { it.field })
        assertEquals(
            listOf(
                "Discharging", "78%", "31.2 °C", null, "3.90 V", "-0.85 A",
                "9400 mAh", "7300 mAh", null, "360.0 min", null, "3.30 V",
            ),
            items.map { it.value },
        )
    }

    @Test
    fun smartNavsFormats() {
        assertEquals("4.11 V", BatteryInfoFormat.volts(4_106))
        assertEquals("0.00 A", BatteryInfoFormat.amps(-2))
        assertEquals("-1.25 A", BatteryInfoFormat.amps(-1_250))
        assertEquals("12.5 min", BatteryInfoFormat.minutes(750))
        assertEquals("31 °C", BatteryInfoFormat.celsius(31.0))
    }
}
