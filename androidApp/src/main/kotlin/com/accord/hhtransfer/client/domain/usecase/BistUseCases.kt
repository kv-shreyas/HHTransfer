package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed
import com.accord.hhtransfer.client.domain.model.bist.AntennaMonitor
import com.accord.hhtransfer.client.domain.model.bist.BistCheck
import com.accord.hhtransfer.client.domain.model.bist.BistOutcome
import com.accord.hhtransfer.client.domain.model.bist.BistResult
import com.accord.hhtransfer.client.domain.repo.BistReadings
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * SmartNav_V3's built-in self-test (its BistRepositoryImpl and BistViewModel): every [BistCheck] at once,
 * answered in SmartNav's order, each judged by SmartNav's rules. A check that fails, throws or takes
 * longer than [CHECK_TIMEOUT_MS] is unhealthy, and the others carry on. In standby (SmartNav's power
 * mode) the GNSS receiver and antenna checks are off.
 */
class RunBistUseCase @Inject constructor(private val readings: BistReadings) {

    suspend operator fun invoke(): List<BistResult> = coroutineScope {
        val standby = try {
            readings.standbyEnabled()
        } catch (error: Exception) {
            false
        }
        BistCheck.entries.map { check -> async { safely(check, standby) } }.awaitAll()
    }

    private suspend fun safely(check: BistCheck, standby: Boolean): BistResult = try {
        withTimeoutOrNull(CHECK_TIMEOUT_MS) { run(check, standby) } ?: BistResult(check, BistOutcome.Unhealthy)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        BistResult(check, BistOutcome.Unhealthy)
    }

    private suspend fun run(check: BistCheck, standby: Boolean): BistResult = when (check) {
        // In standby SmartNav shows the receiver and antenna as off, without reading them.
        BistCheck.GnssReceiver -> if (standby) BistResult(check, BistOutcome.Off) else gnssReceiver()
        BistCheck.AntennaMode, BistCheck.AntennaStatus -> if (standby) BistResult(check, BistOutcome.Off) else antennaCheck(check)
        BistCheck.MotionSensors -> readings.motionSensors()
            .let { BistResult(check, healthyIf(it.accelerometer && it.magnetometer)) }
        BistCheck.Barometer -> readings.pressureHpa()
            ?.let { BistResult(check, healthyIf(it in PRESSURE_RANGE_HPA), String.format(Locale.ROOT, "%.1f hPa", it)) }
            ?: BistResult(check, BistOutcome.Unavailable)
        BistCheck.Battery -> readings.batteryHealth()
            ?.let { BistResult(check, healthyIf(it.isNotBlank()), it.ifBlank { null }) }
            ?: BistResult(check, BistOutcome.Unavailable)
        BistCheck.Ram -> size(check, readings.totalRamBytes(), MIN_RAM_GB)
        BistCheck.Storage -> size(check, readings.totalStorageBytes(), MIN_STORAGE_GB)
        // SmartNav has no processor test: reaching this far is the check.
        BistCheck.Processor -> BistResult(check, BistOutcome.Healthy)
    }

    private fun antennaCheck(check: BistCheck): BistResult {
        val monitor = readings.antenna() ?: return BistResult(check, BistOutcome.Unavailable)
        val outcome = if (check == BistCheck.AntennaStatus) antennaStatus(monitor)
        else if (monitor.used == AntennaUsed.External) BistOutcome.External else BistOutcome.Internal
        return BistResult(check, outcome)
    }

    /**
     * Healthy when both L1 and L5 are heard; unhealthy when only one is; unknown when neither is. A band
     * not heard gives SmartNav's GNSS error code (E01001 L1, E01002 L5, E01003 both).
     */
    private suspend fun gnssReceiver(): BistResult {
        val bands = readings.receiverBands(GNSS_LISTEN_MS) ?: return BistResult(BistCheck.GnssReceiver, BistOutcome.Unavailable)
        val outcome = when {
            bands.all -> BistOutcome.Healthy
            bands.l1 || bands.l5 -> BistOutcome.Unhealthy
            else -> BistOutcome.Unknown
        }
        val error = when {
            !bands.l1 && !bands.l5 -> "003"
            !bands.l1 -> "001"
            !bands.l5 -> "002"
            else -> null
        }
        return BistResult(BistCheck.GnssReceiver, outcome, error?.let { "$GNSS_ERROR_PREFIX$it" })
    }

    /** The antenna in use: shorted, else open when not detected, else connected. */
    private fun antennaStatus(monitor: AntennaMonitor): BistOutcome {
        val external = monitor.used == AntennaUsed.External
        val shorted = if (external) monitor.externalShorted else monitor.internalShorted
        val detected = if (external) monitor.externalDetected else monitor.internalDetected
        return when {
            shorted -> BistOutcome.Short
            !detected -> BistOutcome.Open
            else -> BistOutcome.Connected
        }
    }

    /** RAM and storage pass on size, as SmartNav's DiskSpaceFinder measures it (1 GB being 1024³ bytes). */
    private fun size(check: BistCheck, bytes: Long?, minGb: Double): BistResult {
        if (bytes == null) return BistResult(check, BistOutcome.Unavailable)
        val gb = bytes / BYTES_PER_GB
        return BistResult(check, healthyIf(gb > minGb), String.format(Locale.ROOT, "%.2f GB", gb))
    }

    private fun healthyIf(ok: Boolean) = if (ok) BistOutcome.Healthy else BistOutcome.Unhealthy

    private companion object {
        /** SmartNav listens about 1.1 s, then twice more 1.5 s apart: about 6 s in all. */
        const val GNSS_LISTEN_MS = 6_000L
        const val CHECK_TIMEOUT_MS = 10_000L
        /** SmartNav's BIST module code, "E" + "01", then the error. */
        const val GNSS_ERROR_PREFIX = "E01"
        val PRESSURE_RANGE_HPA = 300f..1200f
        const val MIN_RAM_GB = 3.5
        const val MIN_STORAGE_GB = 100.0
        const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
    }
}
