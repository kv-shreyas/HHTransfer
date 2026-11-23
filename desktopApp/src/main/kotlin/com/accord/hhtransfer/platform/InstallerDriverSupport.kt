package com.accord.hhtransfer.platform

import com.example.secureqt.sdk.host.UsbDriverSupport
import com.example.usbdriverinstaller.api.DriverInstallState
import com.example.usbdriverinstaller.api.IUsbDriverInstallManager

/**
 * Connects the SDK's driver hook to the Zadig-backed [IUsbDriverInstallManager].
 */
class InstallerDriverSupport(
    private val installManager: IUsbDriverInstallManager,
) : UsbDriverSupport {
    override fun onDeviceNeedsDriver(vendorId: Int, productId: Int, deviceName: String) {
        if (isInstalling()) return

        val isAoa = productId in 0x2D00..0x2D05
        if (isAoa) {
            // For AOA mode devices (e.g. 0x2D00 pure AOA or 0x2D01 AOA+ADB),
            // force a retry/re-prompt rather than skipping if an attempt was previously recorded.
            installManager.retryInstall(vendorId, productId, deviceName)
        } else {
            installManager.onDeviceNeedsDriver(vendorId, productId, deviceName)
        }
    }

    override fun isInstalling(): Boolean =
        installManager.driverInstallState.value is DriverInstallState.Installing

    override suspend fun waitForInstall(timeoutMs: Long): Boolean =
        installManager.waitForInstall(timeoutMs)
}
