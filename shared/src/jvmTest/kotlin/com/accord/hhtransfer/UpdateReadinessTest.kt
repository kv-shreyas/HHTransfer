package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import com.accord.hhtransfer.domain.model.UpdateRules
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.updates.AppUpdateUiState
import com.accord.hhtransfer.presentation.updates.DeviceReadiness
import com.accord.hhtransfer.presentation.updates.DeviceUpdate
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.presentation.updates.UpdateStage
import com.accord.hhtransfer.presentation.updates.readinessOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the App & firmware page says each device is ready for, before an update starts. */
class UpdateReadinessTest {
    private val none = AppUpdateUiState()

    @Test
    fun `firmware and OS need ten percent of battery, the app does not`() {
        assertEquals(DeviceReadiness.LowBattery, none.readinessOf(UpdateKind.Firmware, "a", 8))
        assertEquals(DeviceReadiness.LowBattery, none.readinessOf(UpdateKind.Os, "a", 9))
        assertEquals(DeviceReadiness.Ready, none.readinessOf(UpdateKind.Firmware, "a", UpdateRules.MIN_BATTERY_PERCENT))
        assertEquals(DeviceReadiness.Ready, none.readinessOf(UpdateKind.App, "a", 3))
        // Not read yet: the device checks it itself.
        assertEquals(DeviceReadiness.Ready, none.readinessOf(UpdateKind.Os, "a", null))
        assertFalse(DeviceReadiness.LowBattery.canStart)
    }

    @Test
    fun `the app installs where SmartNav is missing`() {
        val state = AppUpdateUiState(installed = mapOf("a" to InstalledApp("pkg", installed = false)))
        assertEquals(DeviceReadiness.NotInstalled, state.readinessOf(UpdateKind.App, "a", 80))
        assertTrue(DeviceReadiness.NotInstalled.canStart)
    }

    @Test
    fun `an OS update waits for a restart, and needs the device to answer`() {
        val pending = AppUpdateUiState(osChecks = mapOf("a" to OsUpdateCheck(true, "14", pendingRestart = true, message = "")))
        assertEquals(DeviceReadiness.RestartPending, pending.readinessOf(UpdateKind.Os, "a", 80))
        val unreachable = AppUpdateUiState(osChecks = mapOf("a" to OsUpdateCheck(false, "", pendingRestart = false, message = "no")))
        assertEquals(DeviceReadiness.Unreachable, unreachable.readinessOf(UpdateKind.Os, "a", 80))
        assertFalse(DeviceReadiness.RestartPending.canStart)
    }

    @Test
    fun `a running update comes first, and a finished or failed one can run again`() {
        val running = AppUpdateUiState(firmwareProgress = mapOf("a" to DeviceUpdate.Installing()))
        assertEquals(DeviceReadiness.Running, running.readinessOf(UpdateKind.Firmware, "a", 5))
        val failed = AppUpdateUiState(progress = mapOf("a" to DeviceUpdate.Failed(UiText.Raw("x"), UpdateStage.Send)))
        assertEquals(DeviceReadiness.Failed, failed.readinessOf(UpdateKind.App, "a", 80))
        assertTrue(DeviceReadiness.Failed.canStart)
        assertTrue(DeviceReadiness.Updated.canStart)
    }
}
