package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.battery.BatteryData
import kotlinx.coroutines.flow.StateFlow

/**
 * The ROM battery service's readings as they change, as SmartNav_V3's BatteryRepository gives them:
 * [battery] holds the latest from the moment [start] is called (null before, or on a ROM without it).
 */
interface BatteryRepository {
    val battery: StateFlow<BatteryData?>
    fun start()
    fun isAvailable(): Boolean
}
