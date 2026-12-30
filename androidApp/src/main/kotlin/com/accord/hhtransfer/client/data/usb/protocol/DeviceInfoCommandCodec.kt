package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.deviceinfo.DeviceInfo
import java.nio.ByteBuffer

/**
 * The reply to [AppCommandIds.CMD_GET_DEVICE_INFO]:
 * `[4: len][smartNavVersion][4: len][osVersion][4: len][firmwareVersion][4: len][serialNumber]`
 * `[4: batteryPercent][1: status][1: unused][1: health][4: capacityMah]`
 * `[8: freeBytes][8: totalBytes]`.
 * An empty string or -1 is a value the device couldn't read. Fields are only ever added at the end,
 * so a host that knows fewer reads what it knows and ignores the rest (the storage came last). Status and health are the
 * ordinals of BatteryStatus and BatteryHealth: new values only ever go at the end. The unused byte was the power
 * source, which the battery service doesn't give; it stays so every host finds the fields after it where it looks.
 */
object DeviceInfoCommandCodec {

    /** The unused byte's value (an older host shows it as no power source). */
    const val NO_POWER_SOURCE: Byte = 0

    fun encode(info: DeviceInfo): ByteArray {
        val strings = listOf(info.smartNavVersion, info.osVersion, info.firmwareVersion, info.serialNumber)
            .map { it.orEmpty().toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(strings.sumOf { 4 + it.size } + 4 + 3 + 4 + 8 + 8)
        strings.forEach { buffer.putInt(it.size).put(it) }
        with(info.battery) {
            buffer.putInt(levelPercent ?: -1)
            buffer.put(status.ordinal.toByte())
            buffer.put(NO_POWER_SOURCE)
            buffer.put(health.ordinal.toByte())
            buffer.putInt(capacityMah ?: -1)
        }
        buffer.putLong(info.storage?.freeBytes ?: -1)
        buffer.putLong(info.storage?.totalBytes ?: -1)
        return buffer.array()
    }
}
