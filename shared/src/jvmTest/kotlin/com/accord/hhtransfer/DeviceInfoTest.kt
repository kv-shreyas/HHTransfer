package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import com.accord.hhtransfer.domain.usecase.GetDeviceInfoUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private val sampleInfo = DeviceInfo(
    smartNavVersion = "3.1.0",
    osVersion = "SN.2026.06",
    firmwareVersion = "4.0.7",
    serialNumber = "SN123",
    battery = BatteryInfo(82, BatteryStatus.Charging, PowerSource.Usb, BatteryHealth.Good, 10_000),
)

private class FakeDeviceInfo(var reply: Result<DeviceInfo> = Result.success(sampleInfo)) : DeviceInfoRepository {
    var asked = 0
    override suspend fun deviceInfo(deviceId: String): Result<DeviceInfo> {
        asked++
        return reply
    }
}

private class Devices(vararg ids: String) : ConnectionRepository {
    override val devices = MutableStateFlow(ids.map { UsbDevice(it, "Device $it", false, ConnectionState.Connected) })
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceInfoTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aDeviceIsReadOnceUntilRefreshed() = runTest {
        val repository = FakeDeviceInfo()
        val vm = DeviceInfoViewModel(GetDeviceInfoUseCase(repository), ObserveConnectedDevicesUseCase(Devices("a")))
        vm.load("a")
        vm.load("a")
        assertEquals(1, repository.asked)
        assertEquals(sampleInfo, vm.state.value.devices.getValue("a").info)
        vm.refresh("a")
        assertEquals(2, repository.asked)
    }

    @Test
    fun aFailedRefreshKeepsWhatWasShown() = runTest {
        val repository = FakeDeviceInfo()
        val vm = DeviceInfoViewModel(GetDeviceInfoUseCase(repository), ObserveConnectedDevicesUseCase(Devices("a")))
        vm.load("a")
        repository.reply = Result.failure(HostError.ConnectionLost())
        vm.refresh("a")
        val device = vm.state.value.devices.getValue("a")
        assertEquals(sampleInfo, device.info)
        assertNotNull(device.error)
        assertFalse(device.isLoading)
    }

    @Test
    fun aDeviceThatDisconnectsIsForgotten() = runTest {
        val connections = Devices("a")
        val vm = DeviceInfoViewModel(GetDeviceInfoUseCase(FakeDeviceInfo()), ObserveConnectedDevicesUseCase(connections))
        vm.load("a")
        connections.devices.value = emptyList()
        assertNull(vm.state.value.devices["a"])
    }
}
