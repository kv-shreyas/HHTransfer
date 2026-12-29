package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.ConnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.DisconnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.ObserveUsbDevicesUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import com.accord.hhtransfer.domain.usecase.SendDeviceIdUseCase
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.files.FileSortColumn
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.error_not_connected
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private fun file(name: String, directory: Boolean = false) = RemoteFile(name, "/root/$name", directory, 1, 1)

private class FakeFiles : RemoteFileRepository {
    var listing: Result<List<RemoteFile>> = Result.success(emptyList())
    val calls = mutableListOf<String>()
    override suspend fun list(deviceId: String, path: String) = listing.also { calls += "list $deviceId $path" }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit).also { calls += "mkdir $deviceId $path" }
    override suspend fun rename(deviceId: String, path: String, newName: String) =
        Result.success(Unit).also { calls += "rename $deviceId $path $newName" }
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit).also { calls += "delete $deviceId $path" }
}

private class FakeTransfers : FileTransferRepository {
    val gates = mutableMapOf<String, CompletableDeferred<Result<Unit>>>()
    val executed = mutableListOf<String>()
    val cancelled = mutableListOf<String>()
    override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        executed += request.displayName
        onProgress(TransferProgress(5, 10))
        return gates.getOrPut(request.displayName) { CompletableDeferred() }.await()
    }
    override fun cancelActive(deviceId: String) { cancelled += deviceId }
}

private class FakePicker : LocalPathPicker {
    override suspend fun pickFile() = LocalPath("/local/a.bin", "a.bin")
    override suspend fun pickDirectory() = LocalPath("/local/photos", "photos")
    override suspend fun pickSaveLocation(suggestedName: String) = LocalPath("/local/$suggestedName", suggestedName)
}

/** Connection repository whose device list each test sets. */
private class FakeConnections(devices: List<UsbDevice> = emptyList()) : ConnectionRepository {
    override val devices = MutableStateFlow(devices)
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}

private fun device(id: String, connected: Boolean = false) =
    UsbDevice(id, "Device $id", false, if (connected) ConnectionState.Connected else ConnectionState.Disconnected)

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun browser(files: FakeFiles, deviceId: String? = "a") = FileBrowserViewModel(
        "/root",
        files,
        ListRemoteFilesUseCase(files),
        CreateRemoteFolderUseCase(files),
        RenameRemoteFileUseCase(files),
    ).apply { showDevice(deviceId) }

    private fun transfers(fake: FakeTransfers) =
        TransferViewModel(fake, FakePicker(), { 7L }) { "Device $it" }

    private fun send(name: String) = TransferRequest.SendFile("/l/$name", "/r", name)

    @Test
    fun listingPutsFoldersFirstThenSortsByName() = runTest {
        val files = FakeFiles().apply {
            listing = Result.success(listOf(file("b.txt"), file("z", true), file("A.txt")))
        }
        val viewModel = browser(files)
        assertEquals(listOf("z", "A.txt", "b.txt"), viewModel.state.value.files.map { it.name })
    }

    @Test
    fun failedListingKeepsCurrentPathAndShowsError() = runTest {
        val files = FakeFiles().apply { listing = Result.failure(HostError.NotConnected()) }
        val viewModel = browser(files)
        viewModel.open("/elsewhere")
        assertEquals("/root", viewModel.state.value.currentPath)
        assertEquals(uiText(Res.string.error_not_connected), viewModel.state.value.message)
    }

    @Test
    fun invalidNamesNeverReachTheDevice() = runTest {
        val files = FakeFiles()
        val viewModel = browser(files)
        files.calls.clear()
        listOf("../evil", "a/b", "..", " ").forEach(viewModel::createFolder)
        assertTrue(files.calls.isEmpty(), "calls: ${files.calls}")
        assertEquals(ValidationProblem.NameUnusable(" ").toUiText(), viewModel.state.value.message)
    }

    @Test
    fun validMutationRefreshesListing() = runTest {
        val files = FakeFiles()
        val viewModel = browser(files)
        files.calls.clear()
        viewModel.createFolder("docs")
        viewModel.delete(file("old"))
        assertEquals(listOf("mkdir a /root/docs", "list a /root", "delete a /root/old", "list a /root"), files.calls)
    }

    @Test
    fun browserTalksOnlyToTheShownDeviceAndRemembersEachOnesFolder() = runTest {
        val files = FakeFiles()
        val viewModel = browser(files, deviceId = null)
        viewModel.refresh()
        assertTrue(files.calls.isEmpty(), "nothing shown, so nothing listed")

        viewModel.showDevice("a")
        viewModel.open("/root/maps")
        viewModel.showDevice("b")
        assertEquals("/root", viewModel.state.value.currentPath)
        viewModel.showDevice("a")
        assertEquals("/root/maps", viewModel.state.value.currentPath)
        assertEquals(listOf("list a /root", "list a /root/maps", "list b /root", "list a /root/maps"), files.calls)
    }

    @Test
    fun remotePathHelpers() {
        assertEquals("/a/b", RemotePath.join("/a/", "b"))
        assertEquals("/a", RemotePath.parent("/a/b/"))
        assertEquals("/", RemotePath.parent("/a"))
    }

    @Test
    fun transfersToOneDeviceRunOneAtATimeInOrder() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue("a", send("one"))
        viewModel.enqueue("a", send("two"))
        assertEquals(listOf("one"), fake.executed)
        assertEquals(TransferStatus.Queued, viewModel.items.value[1].status)
        assertIs<TransferStatus.Running>(viewModel.items.value[0].status)

        fake.gates.getValue("one").complete(Result.success(Unit))
        assertEquals(listOf("one", "two"), fake.executed)
        assertIs<TransferStatus.Completed>(viewModel.items.value[0].status)
    }

    @Test
    fun differentDevicesTransferInParallel() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue("a", send("one"))
        viewModel.enqueue("b", send("two"))
        assertEquals(listOf("one", "two"), fake.executed)
        assertTrue(viewModel.items.value.all { it.status is TransferStatus.Running })
        assertEquals(listOf("Device a", "Device b"), viewModel.items.value.map { it.deviceName })
    }

    @Test
    fun cancellingAQueuedTransferSkipsItWithoutTouchingTheActiveOne() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue("a", send("one"))
        viewModel.enqueue("a", send("two"))
        viewModel.cancel(1)
        assertTrue(fake.cancelled.isEmpty())
        fake.gates.getValue("one").complete(Result.success(Unit))
        assertEquals(listOf("one"), fake.executed)
        assertEquals(TransferStatus.Cancelled, viewModel.items.value[1].status)
    }

    @Test
    fun aFailedTransferIsRetriedAsANewOneAndOnlyAFailedOneCanBe() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue("a", send("one"))
        viewModel.retry(0) // still running: nothing to retry
        assertEquals(listOf("one"), fake.executed)
        fake.gates.getValue("one").complete(Result.failure(HostError.OperationFailed("send")))
        assertIs<TransferStatus.Failed>(viewModel.items.value.single().status)

        viewModel.retry(0)
        assertEquals(listOf("one", "one"), fake.executed)
        // The failed line makes way for the new one, queued on the same device.
        assertEquals(listOf(1L to "a"), viewModel.items.value.map { it.id to it.deviceId })
    }

    @Test
    fun cancellingARunningTransferCancelsOnlyItsDevice() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.enqueue("a", send("one"))
        viewModel.enqueue("b", send("two"))
        viewModel.cancel(1)
        assertEquals(listOf("b"), fake.cancelled)
        fake.gates.getValue("two").complete(Result.failure(HostError.TransferCancelled()))
        assertEquals(TransferStatus.Cancelled, viewModel.items.value[1].status)
        assertIs<TransferStatus.Running>(viewModel.items.value[0].status)
    }

    @Test
    fun sendingAFolderTargetsTheChosenDeviceAndDirectory() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)
        viewModel.sendDirectory("a", "/root")
        val item = viewModel.items.value.single()
        assertEquals("a", item.deviceId)
        assertEquals(TransferRequest.SendDirectory("/local/photos", "/root", "photos"), item.request)
    }

    private fun connectionViewModel(connections: ConnectionRepository) = ConnectionViewModel(
        ObserveUsbDevicesUseCase(connections), ConnectDeviceUseCase(connections), DisconnectDeviceUseCase(connections),
    )

    @Test
    fun onlyAPluggedInDeviceThatIsNotConnectedIsConnected() = runTest {
        val asked = mutableListOf<String>()
        val connections = object : ConnectionRepository {
            override val devices = MutableStateFlow(listOf(device("a"), device("b", connected = true)))
            override suspend fun connect(deviceId: String) = Result.success(Unit).also { asked += deviceId }
            override suspend fun disconnect(deviceId: String) = Unit
        }
        val connect = ConnectDeviceUseCase(connections)
        connect("a")
        connect("b") // already connected
        connect("gone") // not plugged in
        assertEquals(listOf("a"), asked)
    }

    @Test
    fun aSingleDeviceIsSelectedAutomatically() = runTest {
        val viewModel = connectionViewModel(FakeConnections(listOf(device("usb-1"))))
        assertEquals("usb-1", viewModel.state.value.selectedDeviceId)
        assertEquals(null, viewModel.state.value.activeDevice)
    }

    @Test
    fun selectionMovesToAConnectedDeviceAndStaysPutAfterThat() = runTest {
        val connections = FakeConnections(listOf(device("a"), device("b")))
        val viewModel = connectionViewModel(connections)
        assertEquals(null, viewModel.state.value.selectedDeviceId)

        connections.devices.value = listOf(device("a"), device("b", connected = true))
        assertEquals("b", viewModel.state.value.activeDevice?.id)

        connections.devices.value = listOf(device("a", connected = true), device("b", connected = true))
        assertEquals("b", viewModel.state.value.activeDevice?.id, "a second connection doesn't steal the selection")
        assertEquals(2, viewModel.state.value.connectedDevices.size)

        connections.devices.value = listOf(device("a", connected = true))
        assertEquals("a", viewModel.state.value.activeDevice?.id, "unplugging the selected device moves to another")
    }

    @Test
    fun customCommandParsesHexAndRejectsBadInput() = runTest {
        var received: Triple<String, Byte, ByteArray>? = null
        val fake = object : DeviceCommandRepository {
            override suspend fun sendDeviceId(deviceId: String, value: String) = Result.success(Unit)
            override suspend fun executeCustomCommand(deviceId: String, commandId: Byte, payload: ByteArray): Result<ByteArray> {
                received = Triple(deviceId, commandId, payload)
                return Result.success(byteArrayOf(0x4F, 0x4B))
            }
        }
        val viewModel = CommandViewModel(SendDeviceIdUseCase(fake), fake)

        viewModel.submitCustomCommand("a", "zz", "")
        assertEquals(null, received)
        viewModel.submitCustomCommand("a", "40", "0A1")
        assertEquals(null, received)

        viewModel.submitCustomCommand("b", "0xF0", "0A 1B")
        assertEquals("b", received!!.first)
        assertEquals(0xF0.toByte(), received.second)
        assertContentEquals(byteArrayOf(0x0A, 0x1B), received.third)
        assertEquals("4F 4B", viewModel.state.value.responseHex)
        assertEquals("OK", viewModel.state.value.responseText)
    }

    @Test
    fun shownFilesKeepFoldersFirstWhateverTheOrderAndMatchTheSearch() = runTest {
        val files = FakeFiles().apply {
            listing = Result.success(
                listOf(
                    RemoteFile("big.zip", "/root/big.zip", false, 900, 3),
                    RemoteFile("maps", "/root/maps", true, 0, 1),
                    RemoteFile("note.txt", "/root/note.txt", false, 10, 9),
                ),
            )
        }
        val viewModel = browser(files)

        viewModel.sortBy(FileSortColumn.Size)
        assertEquals(listOf("maps", "note.txt", "big.zip"), viewModel.state.value.shown.map { it.name })
        viewModel.sortBy(FileSortColumn.Size)
        assertEquals(listOf("maps", "big.zip", "note.txt"), viewModel.state.value.shown.map { it.name })

        viewModel.setQuery(" ZIP ")
        assertEquals(listOf("big.zip"), viewModel.state.value.shown.map { it.name })
    }

    @Test
    fun backAndForwardRetraceTheFoldersAndANewFolderClearsSearchAndSelection() = runTest {
        val files = FakeFiles().apply { listing = Result.success(listOf(file("maps", true))) }
        val viewModel = browser(files)
        viewModel.select("/root/maps")
        viewModel.setQuery("ma")

        viewModel.open("/root/maps")
        viewModel.open("/root/maps/vector")
        with(viewModel.state.value) {
            assertEquals("/root/maps/vector", currentPath)
            assertEquals(listOf("/root", "/root/maps"), backStack)
            assertEquals("", query)
            assertEquals(null, selectedPath)
        }

        viewModel.back()
        viewModel.back()
        assertEquals("/root", viewModel.state.value.currentPath)
        assertTrue(!viewModel.state.value.canGoBack)
        assertEquals(listOf("/root/maps/vector", "/root/maps"), viewModel.state.value.forwardStack)

        viewModel.forward()
        assertEquals("/root/maps", viewModel.state.value.currentPath)

        // Opening somewhere new drops the way forward.
        viewModel.open("/root/tracks")
        assertTrue(!viewModel.state.value.canGoForward)
    }

    @Test
    fun aRefreshKeepsTheSearchAndASelectionStillThere() = runTest {
        val files = FakeFiles().apply { listing = Result.success(listOf(file("a.txt"))) }
        val viewModel = browser(files)
        viewModel.select("/root/a.txt")
        viewModel.setQuery("a")

        viewModel.refresh()
        assertEquals("/root/a.txt", viewModel.state.value.selectedPath)
        assertEquals("a", viewModel.state.value.query)
        assertTrue(viewModel.state.value.backStack.isEmpty())

        files.listing = Result.success(emptyList())
        viewModel.refresh()
        assertEquals(null, viewModel.state.value.selectedPath)
    }

    @Test
    fun droppedFilesAndFoldersAreEachQueuedToTheOpenFolder() = runTest {
        val fake = FakeTransfers()
        val viewModel = transfers(fake)

        val queued = viewModel.sendDropped(
            "a", "/sdcard/Download",
            listOf(LocalPath("/l/photos", "photos", isDirectory = true), LocalPath("/l/a.pdf", "a.pdf", 5)),
        )

        assertEquals(2, queued)
        assertEquals(
            listOf(
                TransferRequest.SendDirectory("/l/photos", "/sdcard/Download", "photos"),
                TransferRequest.SendFile("/l/a.pdf", "/sdcard/Download", "a.pdf"),
            ),
            viewModel.items.value.map { it.request },
        )
    }
}
