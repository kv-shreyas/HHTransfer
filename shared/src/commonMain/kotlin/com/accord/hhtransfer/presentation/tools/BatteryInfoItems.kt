package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BatteryReport

/** SmartNav_V3's Battery section for [report], in its order and its units. */
fun batteryInfoItems(report: BatteryReport): List<InfoItem<BatteryInfoField>> = with(report) {
    listOf(
        InfoItem(BatteryInfoField.Status, serviceStatus),
        InfoItem(BatteryInfoField.Capacity, summary.levelPercent?.let { "$it%" }),
        InfoItem(BatteryInfoField.Temperature, temperatureC?.let(BatteryInfoFormat::celsius)),
        InfoItem(BatteryInfoField.Health, serviceHealth),
        InfoItem(BatteryInfoField.Voltage, voltageMv?.let(BatteryInfoFormat::volts)),
        InfoItem(BatteryInfoField.Current, currentMa?.let(BatteryInfoFormat::amps)),
        InfoItem(BatteryInfoField.FullCapacity, fullChargeMah?.let(BatteryInfoFormat::milliampHours)),
        InfoItem(BatteryInfoField.RemainingCapacity, remainingChargeMah?.let(BatteryInfoFormat::milliampHours)),
        InfoItem(BatteryInfoField.TimeToFull, secondsToFull?.let(BatteryInfoFormat::minutes)),
        InfoItem(BatteryInfoField.TimeToEmpty, secondsToEmpty?.let(BatteryInfoFormat::minutes)),
        InfoItem(BatteryInfoField.AverageCurrent, averageCurrentMa?.let(BatteryInfoFormat::amps)),
        InfoItem(BatteryInfoField.EmptyVoltage, emptyVoltageMv?.let(BatteryInfoFormat::volts)),
    )
}
