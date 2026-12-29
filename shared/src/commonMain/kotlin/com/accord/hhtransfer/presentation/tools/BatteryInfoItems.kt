package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BatteryReport

/** SmartNav_V3's Battery section for [report], in its order and its units. */
fun batteryInfoItems(report: BatteryReport): List<BatteryInfoItem> = with(report) {
    listOf(
        BatteryInfoItem(BatteryInfoField.Status, serviceStatus),
        BatteryInfoItem(BatteryInfoField.Capacity, summary.levelPercent?.let { "$it%" }),
        BatteryInfoItem(BatteryInfoField.Temperature, temperatureC?.let(BatteryInfoFormat::celsius)),
        BatteryInfoItem(BatteryInfoField.Health, serviceHealth),
        BatteryInfoItem(BatteryInfoField.Voltage, voltageMv?.let(BatteryInfoFormat::volts)),
        BatteryInfoItem(BatteryInfoField.Current, currentMa?.let(BatteryInfoFormat::amps)),
        BatteryInfoItem(BatteryInfoField.FullCapacity, fullChargeMah?.let(BatteryInfoFormat::milliampHours)),
        BatteryInfoItem(BatteryInfoField.RemainingCapacity, remainingChargeMah?.let(BatteryInfoFormat::milliampHours)),
        BatteryInfoItem(BatteryInfoField.TimeToFull, secondsToFull?.let(BatteryInfoFormat::minutes)),
        BatteryInfoItem(BatteryInfoField.TimeToEmpty, secondsToEmpty?.let(BatteryInfoFormat::minutes)),
        BatteryInfoItem(BatteryInfoField.AverageCurrent, averageCurrentMa?.let(BatteryInfoFormat::amps)),
        BatteryInfoItem(BatteryInfoField.EmptyVoltage, emptyVoltageMv?.let(BatteryInfoFormat::volts)),
    )
}
