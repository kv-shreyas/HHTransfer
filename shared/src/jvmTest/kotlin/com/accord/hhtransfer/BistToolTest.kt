package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.BistCheck
import com.accord.hhtransfer.domain.model.BistOutcome
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.BistResult
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.BistRepository
import com.accord.hhtransfer.domain.usecase.RunBistUseCase
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.presentation.tools.LiveRead
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Answers each device's self-test from [reports]; a device not there doesn't answer. Counts the runs. */
private class Bist(val reports: Map<String, BistReport>) : BistRepository {
    val runs = mutableListOf<String>()

    override suspend fun runBist(deviceId: String): Result<BistReport> {
        runs += deviceId
        return reports[deviceId]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("The device isn't answering."))
    }
}

private fun unit(id: String) = UsbDevice(id, "Unit $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class BistToolTest {
    private val main = UnconfinedTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val faulty = BistReport(
        listOf(
            BistResult(BistCheck.GnssReceiver, BistOutcome.Unhealthy, "E01002"),
            BistResult(BistCheck.AntennaStatus, BistOutcome.Short),
            BistResult(BistCheck.Ram, BistOutcome.Unavailable),
            BistResult(BistCheck.Processor, BistOutcome.Healthy),
        ),
    )

    @Test
    fun eachTickedDeviceIsTestedOnceUntilRunAgain() {
        val bist = Bist(mapOf("a" to faulty))
        val tool = BistToolViewModel(RunBistUseCase(bist)) { 5_000L }
        tool.runNew(listOf(unit("a"), unit("b")))
        tool.runNew(listOf(unit("a"), unit("b")))
        assertEquals(listOf("a", "b"), bist.runs)
        assertEquals(faulty, tool.state.value.reportOf("a"))
        assertIs<LiveRead.Failed>(tool.state.value.runs["b"], "a device that doesn't answer says so")

        tool.run(listOf(unit("a")))
        assertEquals(listOf("a", "b", "a"), bist.runs)
    }

    @Test
    fun aReportCountsItsFaultsAndGivesTheGnssErrorCode() {
        assertEquals(2, faulty.problems, "unhealthy and short; not available isn't a fault")
        assertEquals("E01002", faulty.gnssErrorCode)
        assertEquals(null, BistReport(listOf(BistResult(BistCheck.GnssReceiver, BistOutcome.Healthy))).gnssErrorCode)
        assertEquals(false, faulty.inStandby)
    }

    @Test
    fun aDeviceInStandbyHasItsChecksOffWithoutFaults() {
        val standby = BistReport(
            listOf(
                BistResult(BistCheck.GnssReceiver, BistOutcome.Off),
                BistResult(BistCheck.AntennaMode, BistOutcome.Off),
                BistResult(BistCheck.AntennaStatus, BistOutcome.Off),
            ),
        )
        assertEquals(true, standby.inStandby)
        assertEquals(0, standby.problems)
        assertEquals(null, standby.gnssErrorCode, "off says nothing about the receiver")
    }
}
