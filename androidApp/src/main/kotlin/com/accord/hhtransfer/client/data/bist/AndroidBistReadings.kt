package com.accord.hhtransfer.client.data.bist

import com.accord.hhtransfer.client.data.standby.StandbyHelper
import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Environment
import android.os.StatFs
import com.accord.hhtransfer.client.data.antenna.AntennaHelper
import com.accord.hhtransfer.client.data.battery.BatteryDataHelper
import com.accord.hhtransfer.client.data.pressure.PressureHelper
import com.accord.hhtransfer.client.data.receiver.ReceiverHelper
import com.accord.hhtransfer.client.data.receiver.ReceiverSentences
import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed
import com.accord.hhtransfer.client.domain.model.bist.AntennaMonitor
import com.accord.hhtransfer.client.domain.model.bist.MotionSensorsReading
import com.accord.hhtransfer.client.domain.model.bist.ReceiverBands
import com.accord.hhtransfer.client.domain.repo.BistReadings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/**
 * The handheld's hardware for the built-in self-test, read where SmartNav_V3's BIST reads it: the GNSS
 * receiver through [ReceiverHelper], the ROM's standby, antenna, pressure and battery services, Android's motion
 * sensors, and the RAM and storage sizes.
 */
@Singleton
class AndroidBistReadings @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val receiver: ReceiverHelper,
    private val antennaHelper: AntennaHelper,
    private val pressureHelper: PressureHelper,
    private val batteryHelper: BatteryDataHelper,
    private val standbyHelper: StandbyHelper,
) : BistReadings {

    override fun standbyEnabled(): Boolean = standbyHelper.isEnabled()

    override suspend fun receiverBands(windowMs: Long): ReceiverBands? {
        if (!receiver.isServiceAvailable()) return null
        val sentences = ReceiverSentences()
        val heardAll = CompletableDeferred<Unit>()
        if (!receiver.registerCallback { block -> if (sentences.add(block).all) heardAll.complete(Unit) }) return null
        try {
            withTimeoutOrNull(windowMs.milliseconds) { heardAll.await() }
        } finally {
            receiver.unregisterCallback()
        }
        return sentences.bands
    }

    override fun antenna(): AntennaMonitor? {
        val status = antennaHelper.getMonitorStatus() ?: return null
        return AntennaMonitor(
            used = if (antennaHelper.getAntennaState() == "external") AntennaUsed.External else AntennaUsed.Internal,
            internalDetected = antennaHelper.isInternalDetected(status),
            externalDetected = antennaHelper.isExternalDetected(status),
            internalShorted = antennaHelper.isInternalShorted(status),
            externalShorted = antennaHelper.isExternalShorted(status),
        )
    }

    override suspend fun motionSensors(): MotionSensorsReading = MotionSensorsReading(
        accelerometer = givesReading(Sensor.TYPE_ACCELEROMETER),
        magnetometer = givesReading(Sensor.TYPE_MAGNETIC_FIELD),
    )

    override fun pressureHpa(): Float? = pressureHelper.getCurrentPressureHpa()

    override fun batteryHealth(): String? = batteryHelper.getCurrentBatteryData()?.health

    override fun totalRamBytes(): Long? {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return null
        return ActivityManager.MemoryInfo().also(manager::getMemoryInfo).totalMem
    }

    override fun totalStorageBytes(): Long? {
        if (Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) return null
        return StatFs(Environment.getExternalStorageDirectory().absolutePath).let { it.blockCountLong * it.blockSizeLong }
    }

    /** Whether the sensor of [type] gives a reading that isn't all zeros within [SENSOR_WAIT_MS]. */
    private suspend fun givesReading(type: Int): Boolean {
        val manager = context.getSystemService(SensorManager::class.java) ?: return false
        val sensor = manager.getDefaultSensor(type) ?: return false
        val values = withTimeoutOrNull(SENSOR_WAIT_MS) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        manager.unregisterListener(this)
                        if (continuation.isActive) continuation.resume(event.values.copyOf())
                    }

                    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
                }
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                continuation.invokeOnCancellation { manager.unregisterListener(listener) }
            }
        }
        return values?.any { it != 0f } == true
    }

    private companion object {
        const val SENSOR_WAIT_MS = 3_000L
    }
}
