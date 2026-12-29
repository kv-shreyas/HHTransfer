package com.accord.hhtransfer.client.data.usb.protocol

import com.example.secureqt.sdk.protocol.StandardCommandIds

/**
 * Single source of truth for all application-level command byte identifiers.
 *
 * **Architecture separation:**
 * - Core file-management command constants delegate to [StandardCommandIds] defined in the SDK.
 * - Application-level custom extensions (e.g. `CMD_GET_APP_VERSION = 0x10`) are defined directly here.
 *
 * **Adding a new custom command:**
 * 1. Define its ID here (e.g. `const val CMD_GET_APP_VERSION: Byte = 0x10`).
 * 2. Add its name in [AppCommandRegistry].
 * 3. Android (client): implement [com.accord.hhtransfer.client.data.usb.command.ICommandHandler]
 *    and register in [com.accord.hhtransfer.client.di.CommandHandlerModule].
 * 4. Desktop (host): call `repo.executeCustomCommand(CMD_GET_APP_VERSION, payload)` on the desktop's DeviceCommandRepository.
 */
object AppCommandIds {

    // ── Core file-management commands (standard SDK protocol) ─────────────────
    /** Request a directory listing from the remote device. */
    const val CMD_LIST_DIR: Byte = StandardCommandIds.CMD_LIST_DIR

    /** Initiate sending a file TO the remote device (host → client). */
    const val CMD_SEND_FILE_START: Byte = StandardCommandIds.CMD_SEND_FILE_START

    /** Request the remote device to send a file back (host pulls from client). */
    const val CMD_FETCH_FILE_START: Byte = StandardCommandIds.CMD_FETCH_FILE_START

    /** Request the remote device to zip and stream a directory back. */
    const val CMD_FETCH_DIR_ZIP_START: Byte = StandardCommandIds.CMD_FETCH_DIR_ZIP_START

    /** Cleanly terminate the session. */
    const val CMD_DISCONNECT: Byte = StandardCommandIds.CMD_DISCONNECT

    /** Initiate sending a directory (as ZIP stream) TO the remote device. */
    const val CMD_SEND_DIR_ZIP_START: Byte = StandardCommandIds.CMD_SEND_DIR_ZIP_START

    /** Delete a file or directory tree on the remote device. */
    const val CMD_DELETE_FILE: Byte = StandardCommandIds.CMD_DELETE_FILE

    /** Rename a file or directory on the remote device. */
    const val CMD_RENAME_FILE: Byte = StandardCommandIds.CMD_RENAME_FILE

    /** Create a new directory on the remote device. */
    const val CMD_CREATE_FOLDER: Byte = StandardCommandIds.CMD_CREATE_FOLDER

    /** Push the host-assigned device identifier string to the client. */
    const val CMD_SET_DEVICE_ID: Byte = StandardCommandIds.CMD_SET_DEVICE_ID

    // ── Application-specific custom extensions (0x10–0x1F) ────────────────────
    /** Retrieve application version information from client. */
    const val CMD_GET_APP_VERSION: Byte = 0x10

    /** Retrieve detailed application metadata and cache information from client. */
    const val CMD_GET_APP_DETAILS: Byte = 0x11

    /**
     * Is a package installed, and which version? Request `[4: len][packageName]`; reply in
     * [PackageCommandCodec]. Lets the host check an app before and after updating it.
     */
    const val CMD_GET_PACKAGE_INFO: Byte = 0x12

    /**
     * Install or update an app from an APK already sent to the client, with no prompt on the device.
     * Request `[4: len][apkPath][4: len][expectedPackageName]`; reply in [PackageCommandCodec].
     * Works because the client is signed with the handheld's platform key (INSTALL_PACKAGES).
     */
    const val CMD_INSTALL_PACKAGE: Byte = 0x13

    /**
     * Update the GNSS receiver firmware from a file already sent to the client, with no taps on the
     * device, using SmartNav_V3's own SWUG protocol. Request `[4: len][firmwarePath]`; reply in
     * [FirmwareCommandCodec], sent once the update has finished.
     */
    const val CMD_UPDATE_FIRMWARE: Byte = 0x14

    /**
     * Start a receiver firmware update in the background and answer at once, so the host can follow
     * it with [CMD_GET_FIRMWARE_STATUS]. Request `[4: len][firmwarePath]`; reply
     * [FirmwareCommandCodec.encodeStart]. Hosts that don't know it keep using [CMD_UPDATE_FIRMWARE].
     */
    const val CMD_START_FIRMWARE_UPDATE: Byte = 0x15

    /**
     * Where the update started by [CMD_START_FIRMWARE_UPDATE] has got to: step, percentage and, once
     * finished, its outcome. No request payload; reply [FirmwareCommandCodec.encodeStatus].
     */
    const val CMD_GET_FIRMWARE_STATUS: Byte = 0x16

    /**
     * Start an A/B OS update ("OS Update on the Go") in the background from `payload.bin` and
     * `payload_properties.txt` already sent to the client, through Android's update_engine, and
     * answer at once. Request `[4: len][directory]`; reply [OsUpdateCommandCodec.encodeStart].
     */
    const val CMD_START_OS_UPDATE: Byte = 0x17

    /**
     * Where the OS update has got to, and whether update_engine is reachable at all (so the host can
     * check before sending a large payload). No request payload; reply [OsUpdateCommandCodec.encodeStatus].
     */
    const val CMD_GET_OS_UPDATE_STATUS: Byte = 0x18

    /** Restart the device (to boot into an applied OS update). Answers first, then restarts. */
    const val CMD_REBOOT: Byte = 0x19

    /**
     * The handheld's details, as SmartNav's About screen shows them: SmartNav's version, the OS
     * version, the receiver firmware version, the serial number, and the battery. No request
     * payload; reply [DeviceInfoCommandCodec]. Can take about 2 s while the receiver answers.
     */
    const val CMD_GET_DEVICE_INFO: Byte = 0x1A

    /**
     * The battery as SmartNav_V3's Battery test shows it (the ROM's battery service, then Android's
     * readings). No request payload; reply [BatteryReportCommandCodec].
     */
    const val CMD_GET_BATTERY_REPORT: Byte = 0x1B

    /**
     * The antenna as SmartNav_V3's Battery test shows it (the ROM's antenna service): the antenna in
     * use and whether each is shorted. No request payload; reply [AntennaInfoCommandCodec].
     */
    const val CMD_GET_ANTENNA_INFO: Byte = 0x1C

    /**
     * Whether kiosk mode (the device kept in SmartNav) and USB debugging are on. No request payload;
     * reply [DeviceControlsCommandCodec].
     */
    const val CMD_GET_DEVICE_CONTROLS: Byte = 0x1D

    /**
     * Turns kiosk mode or USB debugging on or off: request `[1: control][1: enabled]`; reply both as
     * they are afterwards ([DeviceControlsCommandCodec]).
     */
    const val CMD_SET_DEVICE_CONTROL: Byte = 0x1E

    /**
     * Opens or closes the transfer app's screen on the device; the USB link stays either way. Request
     * `[1: open (1) or close (0)]` (no payload opens); reply `[1: done (0 or 1)]`.
     */
    const val CMD_APP_SCREEN: Byte = 0x1F

    // ── Past the custom range above, which is full (the SDK's own commands stop at 0x09) ──────────
    /**
     * Runs SmartNav_V3's built-in self-test (BIST) and answers with every check's outcome. No request
     * payload; reply [BistCommandCodec]. Takes up to about 10 s, while it listens to the GNSS receiver.
     */
    const val CMD_RUN_BIST: Byte = 0x20

    /**
     * The desktop's Screen mirror: starts and stops mirroring the screen, sends its pictures, and plays the
     * desktop's touches and button presses. Request `[1: operation]…`; see [ScreenMirrorCommandCodec].
     * Asked many times a second while mirroring, so it isn't logged per request ([AppCommandRegistry.isFrequent]).
     */
    const val CMD_SCREEN_MIRROR: Byte = 0x21
}
