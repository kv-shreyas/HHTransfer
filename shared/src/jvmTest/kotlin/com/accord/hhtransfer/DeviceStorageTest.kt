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
import com.accord.hhtransfer.domain.usecase.ObserveConnectedPhonesUseCase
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

/** Phone "a" has one 9-byte file in SmartNav's folder; any other phone has lost its connection. */
private class OnePhoneFiles : RemoteFileRepository {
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

private class StoragePhones(vararg ids: String) : ConnectionRepository {
    override val devices = MutableStateFlow(ids.map { UsbDevice(it, "Phone $it", false, ConnectionState.Connected) })
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceStorageTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun eachPhoneIsReadOnItsOwnIncludingOnesThatFail() = runTest {
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(OnePhoneFiles())), ObserveConnectedPhonesUseCase(StoragePhones("a", "b")))
        // Read one phone, then the other: the first one's result is kept.
        vm.calculate("a")
        vm.calculate("b")
        val phones = vm.state.value.phones
        assertEquals(9L, phones.getValue("a").report!!.totalBytes)
        assertFalse(phones.getValue("a").isCalculating)
        assertNull(phones.getValue("b").report)
        assertEquals(uiText(Res.string.error_connection_lost), phones.getValue("b").error)
        // Only one phone has a total, so the Overview can show it.
        assertEquals(9L, vm.state.value.singleUsedBytes)
    }

    @Test
    fun loadReadsAPhoneOnceAndRecalculateReadsItAgain() = runTest {
        val files = CountingFiles()
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(files)), ObserveConnectedPhonesUseCase(StoragePhones("a")))
        vm.load("a")
        vm.load("a")
        assertEquals(1, files.listed)
        vm.calculate("a")
        assertEquals(2, files.listed)
    }

    @Test
    fun aPhoneThatDisconnectsIsForgotten() = runTest {
        val connections = StoragePhones("a")
        val vm = DeviceStorageViewModel(CalculateDeviceStorageUseCase(CalculateRemoteStorageUseCase(OnePhoneFiles())), ObserveConnectedPhonesUseCase(connections))
        vm.calculate("a")
        connections.devices.value = emptyList()
        assertNull(vm.state.value.phones["a"])
    }
}
