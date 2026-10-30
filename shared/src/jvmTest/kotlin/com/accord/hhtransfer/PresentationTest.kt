package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import com.accord.hhtransfer.domain.usecase.SendDeviceIdUseCase
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private fun file(name: String, directory: Boolean = false) = RemoteFile(name, "/root/$name", directory, 1, 1)

private class FakeFiles : RemoteFileRepository {
    var listing: Result<List<RemoteFile>> = Result.success(emptyList())
    val calls = mutableListOf<String>()
    override suspend fun list(path: String) = listing.also { calls += "list $path" }
    override suspend fun createFolder(path: String) = Result.success(Unit).also { calls += "mkdir $path" }
    override suspend fun rename(path: String, newName: String) = Result.success(Unit).also { calls += "rename $path $newName" }
    override suspend fun delete(path: String) = Result.success(Unit).also { calls += "delete $path" }
}

private class FakeTransfers : FileTransferRepository {
    val gates = mutableMapOf<String, CompletableDeferred<Result<Unit>>>()
    val executed = mutableListOf<String>()
    var cancelled = 0
    override suspend fun execute(request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        executed += request.displayName
        onProgress(TransferProgress(5, 10))
        return gates.getOrPut(request.displayName) { CompletableDeferred() }.await()
    }
    override fun cancelActive() { cancelled++ }
}

private class FakePicker : LocalPathPicker {
    override suspend fun pickFile() = LocalPath("/local/a.bin", "a.bin")
    override suspend fun pickDirectory() = LocalPath("/local/photos", "photos")
    override suspend fun pickSaveLocation(suggestedName: String) = LocalPath("/local/$suggestedName", suggestedName)
}

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun browser(files: FakeFiles) = FileBrowserViewModel(
        "/root",
        files,
        ListRemoteFilesUseCase(files),
        CreateRemoteFolderUseCase(files),
        RenameRemoteFileUseCase(files),
    )

    private fun transfers(fake: FakeTransfers) =
        TransferViewModel(fake, FakePicker())

    private fun send(name: String) = TransferRequest.SendFile("/l/$name", "/r", name)

    @Test
    fun listingPutsFoldersFirstThenSortsByName() = runTest {
        val files = FakeFiles().apply {
            listing = Result.success(listOf(file("b.txt"), file("z", true), file("A.txt")))
        }
        val viewModel = browser(files)
        viewModel.refresh()
        assertEquals(listOf("z", "A.txt", "b.txt"), viewModel.state.value.files.map { it.name })
    }

    @Test
    fun failedListingKeepsCurrentPathAndShowsError() = runTest {
        val files = FakeFiles().apply { listing = Result.failure(HostError.NotConnected()) }
        val viewModel = browser(files)
        viewModel.open("/elsewhere")
        assertEquals("/root", viewModel.state.value.currentPath)
        assertEquals("No device is connected.", viewModel.state.value.message)
    }

    @Test
    fun invalidNamesNeverReachTheDevice() = runTest {
        val files = FakeFiles()
        val viewModel = browser(files)
        listOf("../evil", "a/b", "..", " ").forEach(viewModel::createFolder)
        assertTrue(files.calls.isEmpty(), "calls: ${files.calls}")
        assertTrue(viewModel.state.value.message!!.contains("not a valid"))
    }

    @Test
    fun validMutationRefreshesListing() = runTest {
        val files = FakeFiles()
        val viewModel = browser(files)
        viewModel.createFolder("docs")
        viewModel.delete(file("old"))
        assertEquals(listOf("mkdir /root/docs", "list /root", "delete /root/old", "list /root"), files.calls)
    }

    @Test
    fun remotePathHelpers() {
        assertEquals("/a/b", RemotePath.join("/a/", "b"))
        assertEquals("/a", RemotePath.parent("/a/b/"))
        assertEquals("/", RemotePath.parent("/a"))
    }

    @Test
    fun transfersRunOneAtATimeInOrder() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue(send("one"))
        viewModel.enqueue(send("two"))
        assertEquals(listOf("one"), fake.executed)
        assertEquals(TransferStatus.Queued, viewModel.items.value[1].status)
        assertIs<TransferStatus.Running>(viewModel.items.value[0].status)

        fake.gates.getValue("one").complete(Result.success(Unit))
        assertEquals(listOf("one", "two"), fake.executed)
        assertIs<TransferStatus.Completed>(viewModel.items.value[0].status)
    }

    @Test
    fun cancellingAQueuedTransferSkipsItWithoutTouchingTheActiveOne() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue(send("one"))
        viewModel.enqueue(send("two"))
        viewModel.cancel(1)
        assertEquals(0, fake.cancelled)
        fake.gates.getValue("one").complete(Result.success(Unit))
        assertEquals(listOf("one"), fake.executed)
        assertEquals(TransferStatus.Cancelled, viewModel.items.value[1].status)
    }

    @Test
    fun cancellingTheRunningTransferReportsCancelledNotFailed() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue(send("one"))
        viewModel.cancel(0)
        assertEquals(1, fake.cancelled)
        fake.gates.getValue("one").complete(Result.failure(HostError.TransferCancelled()))
        assertEquals(TransferStatus.Cancelled, viewModel.items.value[0].status)
    }

    @Test
    fun sendingAFolderTargetsTheCurrentRemoteDirectory() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.sendDirectory("/root")
        val request = viewModel.items.value.single().request
        assertEquals(TransferRequest.SendDirectory("/local/photos", "/root", "photos"), request)
    }

    @Test
    fun aSingleDeviceIsSelectedAutomatically() = runTest {
        val phone = UsbDevice("usb-1", "Phone", false)
        val connection = object : ConnectionRepository {
            override val state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
            override suspend fun connect(deviceId: String) = Result.success(Unit)
            override suspend fun disconnect() = Unit
            override fun observeDevices() = flowOf(listOf(phone))
        }
        val viewModel = ConnectionViewModel(connection)
        assertEquals("usb-1", viewModel.state.value.selectedDeviceId)
    }

    @Test
    fun customCommandParsesHexAndRejectsBadInput() = runTest {
        var received: Pair<Byte, ByteArray>? = null
        val fake = object : DeviceCommandRepository {
            override suspend fun sendDeviceId(deviceId: String) = Result.success(Unit)
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): Result<ByteArray> {
                received = commandId to payload
                return Result.success(byteArrayOf(0x4F, 0x4B))
            }
        }
        val viewModel = CommandViewModel(SendDeviceIdUseCase(fake), fake)

        viewModel.submitCustomCommand("zz", "")
        assertEquals(null, received)
        viewModel.submitCustomCommand("40", "0A1")
        assertEquals(null, received)

        viewModel.submitCustomCommand("0xF0", "0A 1B")
        assertEquals(0xF0.toByte(), received!!.first)
        assertContentEquals(byteArrayOf(0x0A, 0x1B), received.second)
        assertEquals("4F 4B", viewModel.state.value.responseHex)
        assertEquals("OK", viewModel.state.value.responseText)
    }
}
