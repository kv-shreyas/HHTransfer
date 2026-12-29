package com.accord.hhtransfer.presentation.tools

/**
 * One line of SmartNav_V3's Battery test: [value] written as SmartNav writes it, or null where the
 * device couldn't read it. Status and health are the battery service's own words; null there means
 * it had none, and the UI names Android's reading instead.
 */
data class BatteryInfoItem(val field: BatteryInfoField, val value: String?)
