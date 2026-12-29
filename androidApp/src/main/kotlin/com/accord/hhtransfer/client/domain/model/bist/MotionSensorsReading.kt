package com.accord.hhtransfer.client.domain.model.bist

/** Whether the accelerometer and the magnetometer each gave a reading that isn't all zeros (false when one gave none). */
data class MotionSensorsReading(val accelerometer: Boolean, val magnetometer: Boolean)
