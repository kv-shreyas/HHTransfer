package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.deviceinfo.PhoneDeviceInfo
import java.nio.ByteBuffer

/**
 * The reply to [AppCommandIds.CMD_GET_DEVICE_INFO]:
 * `[4: len][smartNavVersion][4: len][osVersion][4: len][firmwareVersion][4: len][serialNumber]`
 * `[4: batteryPercent][1: status][1: powerSource][1: health][4: capacityMah]`.
 * An empty string or -1 is a value the phone couldn't read. Status, power source and health are the
 * ordinals of BatteryStatus, PowerSource and BatteryHealth: new values only ever go at the end.
 */
object DeviceInfoCommandCodec {

    fun encode(info: PhoneDeviceInfo): ByteArray {
        val strings = listOf(info.smartNavVersion, info.osVersion, info.firmwareVersion, info.serialNumber)
            .map { it.orEmpty().toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(strings.sumOf { 4 + it.size } + 4 + 3 + 4)
        strings.forEach { buffer.putInt(it.size).put(it) }
        with(info.battery) {
            buffer.putInt(levelPercent ?: -1)
            buffer.put(status.ordinal.toByte())
            buffer.put(powerSource.ordinal.toByte())
            buffer.put(health.ordinal.toByte())
            buffer.putInt(capacityMah ?: -1)
        }
        return buffer.array()
    }
}
