package com.example.secureqt.sdk.host

/** One USB interface's class, subclass and protocol, as its descriptor gives them. */
internal data class UsbInterfaceClass(val cls: Int, val subclass: Int, val protocol: Int)

/**
 * Tells Android phones apart from other USB peripherals by what they expose, without opening them.
 *
 * A phone shows up as MTP, PTP, ADB or USB tethering (RNDIS), alone or combined. Keyboards and mice
 * (HID), USB drives and card readers (mass storage), hubs, webcams and audio devices expose none of
 * these, so they are left out even when their maker is also a phone maker.
 */
internal object AndroidUsbInterfaces {

    private const val GOOGLE_VID = 0x18D1
    private val AOA_PIDS = 0x2D00..0x2D05

    private const val CLASS_STILL_IMAGE = 0x06
    private const val CLASS_COMM = 0x02
    private const val CLASS_MISC = 0xEF
    private const val CLASS_WIRELESS = 0xE0
    private const val CLASS_VENDOR = 0xFF

    /** A phone already switched to Android Open Accessory mode: Google's VID with an AOA product ID. */
    fun isAoa(vid: Int, pid: Int): Boolean = vid == GOOGLE_VID && pid in AOA_PIDS

    /**
     * True when [interfaces] include a function an Android phone provides. A configuration with no
     * interfaces at all also counts: that is a phone set to "charging only" with USB debugging off,
     * which can still be switched to accessory mode. No other peripheral enumerates that way.
     */
    fun exposesAndroidFunction(interfaces: List<UsbInterfaceClass>): Boolean =
        interfaces.isEmpty() || interfaces.any(::isAndroidFunction)

    private fun isAndroidFunction(i: UsbInterfaceClass): Boolean = when {
        // ADB (protocol 1) and fastboot (protocol 3)
        i.cls == CLASS_VENDOR && i.subclass == 0x42 -> true
        // MTP: Android's file-transfer mode
        i.cls == CLASS_VENDOR && i.subclass == 0xFF && i.protocol == 0x00 -> true
        // PTP: Android's "transfer photos" mode, and MTP on some phones (Samsung)
        i.cls == CLASS_STILL_IMAGE && i.subclass == 0x01 && i.protocol == 0x01 -> true
        // RNDIS: USB tethering, in each of the encodings phones use
        i.cls == CLASS_WIRELESS && i.subclass == 0x01 && i.protocol == 0x03 -> true
        i.cls == CLASS_MISC && i.subclass == 0x04 && i.protocol == 0x01 -> true
        i.cls == CLASS_COMM && i.subclass == 0x02 && i.protocol == 0xFF -> true
        else -> false
    }
}
