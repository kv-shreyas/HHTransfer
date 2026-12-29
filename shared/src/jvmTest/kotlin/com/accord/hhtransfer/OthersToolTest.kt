package com.accord.hhtransfer

import com.accord.hhtransfer.domain.usecase.SetDeviceAppScreenUseCase
import com.accord.hhtransfer.domain.usecase.RestartDeviceUseCase
import com.accord.hhtransfer.domain.repository.DeviceRestarter
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceControlsRepository
import com.accord.hhtransfer.domain.usecase.GetDeviceControlsUseCase
import com.accord.hhtransfer.domain.usecase.SetDeviceControlUseCase
import com.accord.hhtransfer.presentation.tools.LiveRead
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Devices whose controls switch as asked, except where [refuses] says the ROM can't. */
private class Controls(
    val devices: MutableMap<String, DeviceControls>,
    val refuses: Set<DeviceControl> = emptySet(),
    /** Whether each device opens or closes its app's screen when asked; a device not here doesn't answer. */
    val screens: Map<String, Boolean> = emptyMap(),
) : DeviceControlsRepository {
    val asked = mutableListOf<String>()
    val screenAsks = mutableListOf<String>()

    override suspend fun setAppScreen(deviceId: String, open: Boolean): Result<Boolean> {
        screenAsks += "${if (open) "open" else "close"} $deviceId"
        return screens[deviceId]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("The device isn't answering."))
    }

    override suspend fun controls(deviceId: String): Result<DeviceControls> {
        asked += deviceId
        return devices[deviceId]?.let { Result.success(it) } ?: Result.failure(IllegalStateException("The device isn't answering."))
    }

    override suspend fun setControl(deviceId: String, control: DeviceControl, enabled: Boolean): Result<DeviceControls> {
        val now = devices[deviceId] ?: return Result.failure(IllegalStateException("The device isn't answering."))
        if (control in refuses) return Result.success(now)
        val after = when (control) {
            DeviceControl.Kiosk -> now.copy(kioskEnabled = enabled)
            DeviceControl.UsbDebugging -> now.copy(usbDebuggingEnabled = enabled)
        }
        devices[deviceId] = after
        return Result.success(after)
    }
}

private fun handheld(id: String) = UsbDevice(id, "Unit $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class OthersToolTest {
    private val main = UnconfinedTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun tool(
        controls: Controls,
        restarter: DeviceRestarter = DeviceRestarter { Result.success(Unit) },
    ) = OthersToolViewModel(
        SetDeviceAppScreenUseCase(controls), GetDeviceControlsUseCase(controls), SetDeviceControlUseCase(controls),
        RestartDeviceUseCase(restarter),
    ) { 5_000L }

    @Test
    fun restartingAsksTheDeviceAndForgetsWhatWasReadOrSaysWhyNot() {
        val restarted = mutableListOf<String>()
        val controls = Controls(mutableMapOf("a" to DeviceControls(kioskEnabled = false, usbDebuggingEnabled = true)))
        val tool = tool(controls, restarter = { id -> Result.success(Unit).also { restarted += id } })
        tool.readNew(listOf(handheld("a")))
        tool.restart(handheld("a"))
        assertEquals(listOf("a"), restarted)
        assertNull(tool.state.value.reads["a"], "read afresh when it's back")
        assertEquals(emptySet(), tool.state.value.restarting)
        assertNotNull(tool.state.value.message)

        val refusing = tool(controls, restarter = { Result.failure(IllegalStateException("The device can't be restarted from here.")) })
        refusing.readNew(listOf(handheld("a")))
        refusing.restart(handheld("a"))
        assertIs<LiveRead.Read<DeviceControls>>(refusing.state.value.reads["a"], "nothing restarted, so nothing forgotten")
        assertNotNull(refusing.state.value.message)
    }

    @Test
    fun openingAndClosingTheAppOnAConnectedDeviceSaysHowItWent() = runTest {
        val controls = Controls(mutableMapOf(), screens = mapOf("a" to true, "b" to false))
        val tool = tool(controls)
        tool.setAppScreen(handheld("a"), open = true)
        tool.setAppScreen(handheld("a"), open = false)
        assertEquals(listOf("open a", "close a"), controls.screenAsks)
        assertEquals(emptySet(), tool.state.value.appScreen)
        assertNotNull(tool.state.value.message, "says it closed")

        val error = SetDeviceAppScreenUseCase(controls)("b", open = false).exceptionOrNull()
        assertEquals(ValidationProblem.DeviceAppScreenNotChanged, assertIs<HostError.Invalid>(error).problem)
        assertNotNull(SetDeviceAppScreenUseCase(controls)("gone", open = true).exceptionOrNull(), "a device that doesn't answer fails")
    }

    @Test
    fun eachTickedDeviceIsReadOnceUntilReadAgain() {
        val controls = Controls(mutableMapOf("a" to DeviceControls(kioskEnabled = false, usbDebuggingEnabled = true)))
        val tool = tool(controls)
        tool.readNew(listOf(handheld("a"), handheld("b")))
        tool.readNew(listOf(handheld("a"), handheld("b")))
        assertEquals(listOf("a", "b"), controls.asked, "ticking again doesn't read again")
        assertEquals(false, assertIs<LiveRead.Read<DeviceControls>>(tool.state.value.reads["a"]).value.kioskEnabled)
        assertIs<LiveRead.Failed>(tool.state.value.reads["b"])

        tool.read(listOf(handheld("a")))
        assertEquals(listOf("a", "b", "a"), controls.asked)
    }

    @Test
    fun switchingShowsTheDevicesAnswer() {
        val controls = Controls(mutableMapOf("a" to DeviceControls(kioskEnabled = false, usbDebuggingEnabled = true)))
        val tool = tool(controls)
        tool.readNew(listOf(handheld("a")))
        tool.set(handheld("a"), DeviceControl.Kiosk, enabled = true)
        tool.set(handheld("a"), DeviceControl.UsbDebugging, enabled = false)
        val shown = assertIs<LiveRead.Read<DeviceControls>>(tool.state.value.reads["a"]).value
        assertEquals(DeviceControls(kioskEnabled = true, usbDebuggingEnabled = false), shown)
        assertEquals(emptySet(), tool.state.value.pending)
        assertNull(tool.state.value.message)
    }

    @Test
    fun aDeviceThatDoesntChangeSaysSo() = runTest {
        val controls = Controls(mutableMapOf("a" to DeviceControls(kioskEnabled = null, usbDebuggingEnabled = true)), refuses = setOf(DeviceControl.Kiosk))
        val error = SetDeviceControlUseCase(controls)("a", DeviceControl.Kiosk, enabled = true).exceptionOrNull()
        assertEquals(ValidationProblem.DeviceControlNotChanged, assertIs<HostError.Invalid>(error).problem)

        val tool = tool(controls)
        tool.set(handheld("a"), DeviceControl.Kiosk, enabled = true)
        assertNotNull(tool.state.value.message)
        assertNull(assertIs<LiveRead.Read<DeviceControls>>(tool.state.value.reads["a"]).value.kioskEnabled, "the card shows the device as it is")
    }
}
