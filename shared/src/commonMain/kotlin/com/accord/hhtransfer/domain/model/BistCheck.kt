package com.accord.hhtransfer.domain.model

/**
 * SmartNav's built-in self-test checks, in the order its BIST screen lists them. In the device's order
 * (the command sends ordinals): only ever add at the end.
 */
enum class BistCheck { GnssReceiver, AntennaMode, AntennaStatus, MotionSensors, Barometer, Battery, Ram, Storage, Processor }
