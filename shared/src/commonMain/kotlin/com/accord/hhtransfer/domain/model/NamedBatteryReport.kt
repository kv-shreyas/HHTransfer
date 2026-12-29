package com.accord.hhtransfer.domain.model

/** A battery report read from one device, under its name and with when it was read. */
data class NamedBatteryReport(val deviceName: String, val readAtEpochMs: Long, val report: BatteryReport)
