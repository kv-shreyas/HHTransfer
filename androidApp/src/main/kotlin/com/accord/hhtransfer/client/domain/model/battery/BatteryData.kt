package com.accord.hhtransfer.client.domain.model.battery

/**
 * The handheld ROM's battery service's reading, as SmartNav_V3's BatteryData holds it (its
 * BatteryDataHelper fills it from android.hardware.batterydata.BatteryData).
 */
data class BatteryData(
    val capacity: Int,              // 0-100 %
    val temperature: Int,           // °C
    val voltage: Int,               // mV
    val current: Int,               // mA
    val status: String = "",        // The service's word for the status
    val health: String = "",        // The service's word for the health
    val currentAvg: Int = 0,        // Average current (mA)
    val voltageMinDesign: Int = 0,  // Minimum design voltage (mV)
    val procTemp: Int = 0,          // Processor temperature (°C)
    val chargeFull: Int = 0,        // Full charge capacity (mAh)
    val chargeNow: Int = 0,         // Charge now (mAh)
    val timeToEmpty: Int = -1,      // Seconds to empty; -1 when not known
    val timeToFull: Int = -1,       // Seconds to full; -1 when not known
)
