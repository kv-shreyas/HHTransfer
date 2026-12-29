package com.accord.hhtransfer.client.domain.model.bist

/**
 * SmartNav_V3's built-in self-test checks, in the order its BIST screen lists them. In the host's order
 * (the codec sends ordinals): only ever add at the end.
 */
enum class BistCheck { GnssReceiver, AntennaMode, AntennaStatus, MotionSensors, Barometer, Battery, Ram, Storage, Processor }
