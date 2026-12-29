package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed
import com.accord.hhtransfer.client.domain.model.bist.AntennaMonitor
import com.accord.hhtransfer.client.domain.model.bist.BistCheck
import com.accord.hhtransfer.client.domain.model.bist.BistOutcome
import com.accord.hhtransfer.client.domain.model.bist.BistResult
import com.accord.hhtransfer.client.domain.model.bist.MotionSensorsReading
import com.accord.hhtransfer.client.domain.model.bist.ReceiverBands
import com.accord.hhtransfer.client.domain.repo.BistReadings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class RunBistUseCaseTest {

    private class Readings(
        var bands: ReceiverBands? = ReceiverBands(l1 = true, l5Sps = true, l5Rs = true),
        var monitor: AntennaMonitor? = AntennaMonitor(AntennaUsed.Internal, internalDetected = true, externalDetected = false, internalShorted = false, externalShorted = false),
        var pressure: Float? = 1013.25f,
        var health: String? = "Good",
        var standby: Boolean = false,
    ) : BistReadings {
        val windows = mutableListOf<Long>()
        override fun standbyEnabled() = standby
        override suspend fun receiverBands(windowMs: Long) = bands.also { windows += windowMs }
        override fun antenna() = monitor
        override suspend fun motionSensors() = MotionSensorsReading(accelerometer = true, magnetometer = true)
        override fun pressureHpa() = pressure
        override fun batteryHealth() = health
        override fun totalRamBytes(): Long = 4L * GB
        override fun totalStorageBytes(): Long = 50L * GB
    }

    private fun run(readings: Readings) = runBlocking { RunBistUseCase(readings)() }.associateBy(BistResult::check)

    @Test
    fun everyCheckIsAnsweredInSmartNavsOrderByItsRules() {
        val results = runBlocking { RunBistUseCase(Readings())() }
        assertEquals(BistCheck.entries, results.map { it.check })
        val byCheck = results.associateBy(BistResult::check)
        assertEquals(BistResult(BistCheck.GnssReceiver, BistOutcome.Healthy), byCheck[BistCheck.GnssReceiver])
        assertEquals(BistOutcome.Internal, byCheck.getValue(BistCheck.AntennaMode).outcome)
        assertEquals(BistOutcome.Connected, byCheck.getValue(BistCheck.AntennaStatus).outcome)
        assertEquals(BistResult(BistCheck.Barometer, BistOutcome.Healthy, "1013.3 hPa"), byCheck[BistCheck.Barometer])
        assertEquals(BistResult(BistCheck.Battery, BistOutcome.Healthy, "Good"), byCheck[BistCheck.Battery])
        assertEquals(BistResult(BistCheck.Ram, BistOutcome.Healthy, "4.00 GB"), byCheck[BistCheck.Ram])
        assertEquals(BistResult(BistCheck.Storage, BistOutcome.Unhealthy, "50.00 GB"), byCheck[BistCheck.Storage])
    }

    @Test
    fun aMissingBandGivesSmartNavsGnssErrorCode() {
        assertEquals(BistResult(BistCheck.GnssReceiver, BistOutcome.Unhealthy, "E01002"), run(Readings(bands = ReceiverBands(l1 = true, l5Sps = true)))[BistCheck.GnssReceiver])
        assertEquals(BistResult(BistCheck.GnssReceiver, BistOutcome.Unknown, "E01003"), run(Readings(bands = ReceiverBands()))[BistCheck.GnssReceiver])
        assertEquals(BistOutcome.Unavailable, run(Readings(bands = null)).getValue(BistCheck.GnssReceiver).outcome)
    }

    @Test
    fun theAntennaInUseIsShortedOpenOrConnected() {
        val external = AntennaMonitor(AntennaUsed.External, internalDetected = true, externalDetected = false, internalShorted = false, externalShorted = false)
        assertEquals(BistOutcome.External, run(Readings(monitor = external)).getValue(BistCheck.AntennaMode).outcome)
        assertEquals(BistOutcome.Open, run(Readings(monitor = external)).getValue(BistCheck.AntennaStatus).outcome)
        assertEquals(BistOutcome.Short, run(Readings(monitor = external.copy(externalShorted = true))).getValue(BistCheck.AntennaStatus).outcome)
        assertEquals(BistOutcome.Unavailable, run(Readings(monitor = null)).getValue(BistCheck.AntennaStatus).outcome)
    }

    @Test
    fun aBarometerOutOfRangeOrABlankHealthIsUnhealthy() {
        assertEquals(BistOutcome.Unhealthy, run(Readings(pressure = 0f)).getValue(BistCheck.Barometer).outcome)
        assertEquals(BistResult(BistCheck.Battery, BistOutcome.Unhealthy), run(Readings(health = " "))[BistCheck.Battery])
    }

    @Test
    fun inStandbyTheReceiverAndAntennaChecksAreOff() {
        val readings = Readings(standby = true)
        val results = run(readings)
        assertEquals(BistResult(BistCheck.GnssReceiver, BistOutcome.Off), results[BistCheck.GnssReceiver])
        assertEquals(BistOutcome.Off, results.getValue(BistCheck.AntennaMode).outcome)
        assertEquals(BistOutcome.Off, results.getValue(BistCheck.AntennaStatus).outcome)
        assertEquals(emptyList(), readings.windows, "the receiver isn't listened to")
        assertEquals(BistOutcome.Healthy, run(Readings(standby = true)).getValue(BistCheck.Barometer).outcome, "the rest run as ever")
    }

    private companion object {
        const val GB = 1024L * 1024 * 1024
    }
}
