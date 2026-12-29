package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CalculateDeviceStorageUseCase
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.error_connection_lost
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private const val ROOT = SmartNavLayout.APP_ROOT

/** Device "a" has one 9-byte file in SmartNav's folder; any other device has lost its connection. */
private class OneDeviceFiles : RemoteFileRepository {
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> =
        if (deviceId == "a") Result.success(listOf(RemoteFile("f.txt", "$ROOT/f.txt", false, 9, 0)))
        else Result.failure(HostError.ConnectionLost())
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}

/** Counts how many times SmartNav's folder is listed. */
private class CountingFiles : RemoteFileRepository {
    var listed = 0
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> = Result.success(emptyList<RemoteFile>()).also { listed++ }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}

private class StorageDevices(vararg ids: String) : ConnectionRepository {
    override val devices = MutableStateFlow(ids.map { UsbDevice(it, "Device $it", false, ConnectionState.Connected) })
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceStorageTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun eachDeviceIsReadOnItsOwnIncludingOnesThatFail() = runTest {
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(OneDeviceFiles())), ObserveConnectedDevicesUseCase(StorageDevices("a", "b")))
        // Read one device, then the other: the first one's result is kept.
        vm.calculate("a")
        vm.calculate("b")
        val devices = vm.state.value.devices
        assertEquals(9L, devices.getValue("a").report!!.totalBytes)
        assertFalse(devices.getValue("a").isCalculating)
        assertNull(devices.getValue("b").report)
        assertEquals(uiText(Res.string.error_connection_lost), devices.getValue("b").error)
        // Only one device has a total, so the Overview can show it.
        assertEquals(9L, vm.state.value.singleUsedBytes)
    }

    @Test
    fun loadReadsADeviceOnceAndRecalculateReadsItAgain() = runTest {
        val files = CountingFiles()
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(files)), ObserveConnectedDevicesUseCase(StorageDevices("a")))
        vm.load("a")
        vm.load("a")
        assertEquals(1, files.listed)
        vm.calculate("a")
        assertEquals(2, files.listed)
    }

    @Test
    fun aDeviceThatDisconnectsIsForgotten() = runTest {
        val connections = StorageDevices("a")
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(OneDeviceFiles())), ObserveConnectedDevicesUseCase(connections))
        vm.calculate("a")
        connections.devices.value = emptyList()
        assertNull(vm.state.value.devices["a"])
    }
}
