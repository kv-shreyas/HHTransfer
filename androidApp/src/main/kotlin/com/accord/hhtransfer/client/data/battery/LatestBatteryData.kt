package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.model.battery.BatteryData
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import com.accord.hhtransfer.client.domain.repo.BatteryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The battery as SmartNav_V3 takes it, from the ROM battery service alone ([BatteryDataHelper]), never
 * Android's battery broadcast or BatteryManager: what the service's callback last sent to
 * [BatteryRepository], or, before the first one, read now. Null (or unknown) on a ROM without the service.
 */
@Singleton
class LatestBatteryData @Inject constructor(
    private val batteries: BatteryRepository,
    private val helper: BatteryDataHelper,
) {
    fun read(): BatteryData? = batteries.battery.value ?: helper.getCurrentBatteryData()

    /** The charge in percent, as SmartNav shows it: the service's `capacity`. */
    fun percent(): Int? = percentOf(read())

    /** Charge, status, health and capacity, as Device info shows them. */
    fun summary(): BatteryInfo = summaryOf(read())

    companion object {
        fun percentOf(data: BatteryData?): Int? = data?.capacity?.takeIf { it in 0..100 }

        /** [data] as Device info's battery; the capacity is the full charge the service measures. */
        fun summaryOf(data: BatteryData?): BatteryInfo = BatteryInfo(
            levelPercent = percentOf(data),
            status = statusOf(data),
            health = healthOf(data),
            capacityMah = data?.chargeFull?.takeIf { it > 0 },
        )

        /**
         * The service's status, the word SmartNav shows ("Charging", "Not charging"…), as a [BatteryStatus];
         * Unknown for a word it doesn't use, or without the service.
         */
        fun statusOf(data: BatteryData?): BatteryStatus = when (word(data?.status)) {
            "charging" -> BatteryStatus.Charging
            "discharging" -> BatteryStatus.Discharging
            "notcharging" -> BatteryStatus.NotCharging
            "full" -> BatteryStatus.Full
            else -> BatteryStatus.Unknown
        }

        /** The service's health ("Good", "Over voltage"…) as a [BatteryHealth], likewise. */
        fun healthOf(data: BatteryData?): BatteryHealth = when (word(data?.health)) {
            "good" -> BatteryHealth.Good
            "overheat" -> BatteryHealth.Overheat
            "dead" -> BatteryHealth.Dead
            "overvoltage" -> BatteryHealth.OverVoltage
            "failure", "unspecifiedfailure" -> BatteryHealth.Failure
            "cold" -> BatteryHealth.Cold
            else -> BatteryHealth.Unknown
        }

        /** "Not charging", "NOT_CHARGING" and "not-charging" alike. */
        private fun word(text: String?): String? = text?.lowercase()?.filter { it.isLetter() }
    }
}
