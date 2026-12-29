package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.bist.AntennaMonitor
import com.accord.hhtransfer.client.domain.model.bist.MotionSensorsReading
import com.accord.hhtransfer.client.domain.model.bist.ReceiverBands

/** The handheld's hardware as the built-in self-test reads it. Null wherever the device has no way to say. */
interface BistReadings {
    /** Whether the device is in standby (SmartNav's power mode); false without the standby service. */
    fun standbyEnabled(): Boolean

    /** The receiver bands heard from within [windowMs] (sooner once all are); null without the receiver service. */
    suspend fun receiverBands(windowMs: Long): ReceiverBands?

    /** Null without the antenna service. */
    fun antenna(): AntennaMonitor?

    suspend fun motionSensors(): MotionSensorsReading

    /** The barometer's pressure in hPa; null without the pressure service. */
    fun pressureHpa(): Float?

    /** The battery service's word for the battery's health; null without the service. */
    fun batteryHealth(): String?

    fun totalRamBytes(): Long?

    /** The size of the shared storage; null when it isn't mounted. */
    fun totalStorageBytes(): Long?
}
