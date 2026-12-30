package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.model.battery.BatteryData
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LatestBatteryDataTest {

    private fun reading(capacity: Int = 80, status: String = "", health: String = "", chargeFull: Int = 0) =
        BatteryData(capacity, temperature = 30, voltage = 3900, current = -200, status = status, health = health, chargeFull = chargeFull)

    @Test
    fun theStatusIsTheServicesWord() {
        assertEquals(BatteryStatus.Charging, LatestBatteryData.statusOf(reading(status = "Charging")))
        assertEquals(BatteryStatus.Discharging, LatestBatteryData.statusOf(reading(status = "discharging")))
        assertEquals(BatteryStatus.NotCharging, LatestBatteryData.statusOf(reading(status = "Not charging")))
        assertEquals(BatteryStatus.NotCharging, LatestBatteryData.statusOf(reading(status = "NOT_CHARGING")))
        assertEquals(BatteryStatus.Full, LatestBatteryData.statusOf(reading(status = "Full")))
        assertEquals(BatteryStatus.Unknown, LatestBatteryData.statusOf(reading(status = "")))
        assertEquals(BatteryStatus.Unknown, LatestBatteryData.statusOf(null))
    }

    @Test
    fun theHealthIsTheServicesWord() {
        assertEquals(BatteryHealth.Good, LatestBatteryData.healthOf(reading(health = "Good")))
        assertEquals(BatteryHealth.OverVoltage, LatestBatteryData.healthOf(reading(health = "Over voltage")))
        assertEquals(BatteryHealth.Failure, LatestBatteryData.healthOf(reading(health = "Unspecified failure")))
        assertEquals(BatteryHealth.Unknown, LatestBatteryData.healthOf(null))
    }

    @Test
    fun theSummaryIsTheServicesAlone() {
        assertEquals(
            BatteryInfo(64, BatteryStatus.Charging, BatteryHealth.Good, 9800),
            LatestBatteryData.summaryOf(reading(capacity = 64, status = "Charging", health = "Good", chargeFull = 9800)),
        )
        assertEquals(BatteryInfo(null, BatteryStatus.Unknown, BatteryHealth.Unknown, null), LatestBatteryData.summaryOf(null))
    }

    @Test
    fun thePercentIsTheServicesCapacity() {
        assertEquals(80, LatestBatteryData.percentOf(reading(capacity = 80)))
        assertNull(LatestBatteryData.percentOf(reading(capacity = 140)))
        assertNull(LatestBatteryData.percentOf(null))
    }
}
