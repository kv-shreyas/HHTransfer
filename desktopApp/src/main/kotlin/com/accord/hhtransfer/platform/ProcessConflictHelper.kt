package com.accord.hhtransfer.platform

import java.io.File
import java.util.concurrent.TimeUnit

object ProcessConflictHelper {
    /**
     * Terminates processes that hold exclusive handles to USB devices on Windows (adb.exe and HandHeldManager.exe).
     * This prevents Error -3 (Access denied / insufficient permissions) when opening WinUSB handles.
     */
    fun killConflictingUsbProcesses() {
        if (!System.getProperty("os.name", "").lowercase().contains("win")) return

        try {
            val localAppData = System.getenv("LOCALAPPDATA")
            val adbFile = if (localAppData != null) File(localAppData, "Android\\Sdk\\platform-tools\\adb.exe") else null
            if (adbFile != null && adbFile.exists()) {
                ProcessBuilder(adbFile.absolutePath, "kill-server").start().waitFor(2, TimeUnit.SECONDS)
            } else {
                ProcessBuilder("taskkill", "/F", "/IM", "adb.exe").start().waitFor(2, TimeUnit.SECONDS)
            }
        } catch (_: Exception) {}

        try {
            // Terminate legacy HandHeldManager which claims exclusive WinUSB handle on Handheld / SmartNav
            ProcessBuilder("taskkill", "/F", "/IM", "HandHeldManager.exe").start().waitFor(2, TimeUnit.SECONDS)
        } catch (_: Exception) {}
    }
}
