package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkConnectionRepository
import com.accord.hhtransfer.data.repository.SdkDeviceCommandRepository
import com.accord.hhtransfer.data.repository.SdkFileTransferRepository
import com.accord.hhtransfer.data.repository.toDomain
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.platform.SdkDisplayFormatter
import com.example.secureqt.sdk.SecureQtSdk
import com.example.secureqt.sdk.client.ISecureTransferClient
import com.example.secureqt.sdk.createDesktopSessionManager
import com.example.secureqt.sdk.host.DesktopSessionState
import com.example.secureqt.sdk.host.DesktopSessionStatus
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import com.example.secureqt.sdk.model.SdkRemoteFile
import com.example.secureqt.sdk.transport.IUsbTransport
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/** In-memory cable that lets two real SDK channels talk without USB hardware. */
private class LoopbackTransport(
    private val incoming: Channel<ByteArray>,
    private val outgoing: Channel<ByteArray>,
) : IUsbTransport {
    private var pending = ByteArray(0)

    override suspend fun read(buffer: ByteArray): Int {
        if (pending.isEmpty()) pending = withTimeoutOrNull(100) { incoming.receive() } ?: return 0
        val count = minOf(buffer.size, pending.size)
        pending.copyInto(buffer, endIndex = count)
        pending = pending.copyOfRange(count, pending.size)
        return count
    }

    override suspend fun write(buffer: ByteArray): Boolean {
        outgoing.send(buffer.copyOf())
        return true
    }

    override fun isConnected() = true
    override fun clearBuffer() = Unit
}

/** Client whose answers each test sets. Everything it isn't told about succeeds. */
private open class FakeClient : ISecureTransferClient {
    var listing = emptyList<SdkRemoteFile>()
    var directorySentTo: String? = null

    override suspend fun listRemoteFiles(path: String) = listing
    override suspend fun sendFile(localFile: File, remotePath: String, remoteFileName: String?, onProgress: ((Long, Long) -> Unit)?) = true
    override suspend fun sendDirectory(localDir: File, remotePath: String, onProgress: ((Long, Long) -> Unit)?): Boolean {
        directorySentTo = remotePath
        return true
    }
    override suspend fun fetchFile(remotePath: String, localSaveDir: File, onProgress: ((Long, Long) -> Unit)?): Boolean {
        File(localSaveDir, remotePath.substringAfterLast('/')).writeText("remote")
        return true
    }
    override suspend fun fetchRemoteDirectory(remotePath: String, localSaveDir: File, onProgress: ((Long, Long) -> Unit)?) = true
    override suspend fun deleteFile(remotePath: String) = true
    override suspend fun renameFile(remotePath: String, newName: String) = true
    override suspend fun createFolder(remotePath: String) = true
    override suspend fun sendDeviceId(deviceId: String) = true
    override suspend fun sendDisconnect() = Unit
    override fun cancelTransfer() = Unit
    override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = null
}

class SdkIntegrationTest {

    private fun tempFile(name: String, content: String = "12345") =
        File(createTempDirectory("hhtransfer").toFile(), name).apply { writeText(content) }

    private fun state(id: String, status: DesktopSessionStatus) = mapOf(id to DesktopSessionState(id, "Phone", status))

    private fun withConnection(block: (SdkConnectionRepository) -> Unit) {
        val deviceManager = DesktopUsbDeviceManager()
        val sessions = SecureQtSdk.createDesktopSessionManager(deviceManager) // never polls, so it never touches USB
        try {
            block(SdkConnectionRepository(sessions))
        } finally {
            sessions.close()
            deviceManager.cleanup()
        }
    }

    @Test
    fun hostInitiatorAndClientResponderExchangeEncryptedData() = runBlocking<Unit> {
        val toClient = Channel<ByteArray>(Channel.UNLIMITED)
        val toHost = Channel<ByteArray>(Channel.UNLIMITED)
        val host = SecureQtSdk.createChannel(LoopbackTransport(toHost, toClient))
        val client = SecureQtSdk.createChannel(LoopbackTransport(toClient, toHost))
        val message = "secure payload".encodeToByteArray()

        withTimeout(30_000.milliseconds) {
            val clientHandshake = async { client.performHandshake(false) }
            assertTrue(host.performHandshake(true), "host handshake")
            assertTrue(clientHandshake.await(), "client handshake")

            assertTrue(host.sendSecure(message))
            assertContentEquals(message, client.receiveSecure())
            assertTrue(client.sendSecure(message))
            assertContentEquals(message, host.receiveSecure())
        }
    }

    private fun SdkConnectionRepository.connectionOf(id: String) = devices.value.firstOrNull { it.id == id }?.connection

    @Test
    fun connectionFollowsADeviceThatConnectsByItself() = withConnection { repository ->
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Connecting))
        assertEquals(ConnectionState.Connecting, repository.connectionOf("a"))
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Ready))
        assertEquals(ConnectionState.Connected, repository.connectionOf("a"))
    }

    @Test
    fun everyDeviceKeepsItsOwnConnectionState() = withConnection { repository ->
        repository.onSessionsChanged(
            state("a", DesktopSessionStatus.Ready) +
                state("b", DesktopSessionStatus.Connecting) +
                state("c", DesktopSessionStatus.Disconnected),
        )
        assertEquals(listOf("a", "b", "c"), repository.devices.value.map { it.id })
        assertEquals(ConnectionState.Connected, repository.connectionOf("a"))
        assertEquals(ConnectionState.Connecting, repository.connectionOf("b"))
        assertEquals(ConnectionState.Disconnected, repository.connectionOf("c"))
    }

    @Test
    fun anUnpluggedDeviceLeavesTheListWithoutAffectingOthers() = withConnection { repository ->
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Ready) + state("b", DesktopSessionStatus.Ready))
        repository.onSessionsChanged(state("b", DesktopSessionStatus.Ready))
        assertEquals(listOf("b"), repository.devices.value.map { it.id })
        assertEquals(ConnectionState.Connected, repository.connectionOf("b"))
    }

    @Test
    fun failedAndClosedSessionsAreReported() = withConnection { repository ->
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Connecting))
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Error("no handshake")))
        assertIs<HostError.ConnectionFailed>(assertIs<ConnectionState.Failed>(repository.connectionOf("a")).error)

        repository.onSessionsChanged(state("a", DesktopSessionStatus.Ready))
        repository.onSessionsChanged(state("a", DesktopSessionStatus.Disconnected))
        assertEquals(ConnectionState.Disconnected, repository.connectionOf("a"))
    }

    @Test
    fun sendFileFailsWhenTheDeviceDidNotSaveIt() = runBlocking<Unit> {
        val local = tempFile("city.map")
        val client = FakeClient()
        val repository = SdkFileTransferRepository { client }
        val request = TransferRequest.SendFile(local.path, "/sdcard/maps", "city.map")

        assertTrue(repository.execute("a", request) {}.isFailure, "nothing saved")
        client.listing = listOf(SdkRemoteFile("city.map", false, 2, 0))
        assertTrue(repository.execute("a", request) {}.isFailure, "wrong size")
        client.listing = listOf(SdkRemoteFile("city.map", false, local.length(), 0))
        assertTrue(repository.execute("a", request) {}.isSuccess, "saved")
    }

    @Test
    fun eachRequestUsesTheClientOfItsOwnDevice() = runBlocking<Unit> {
        val clients = mapOf("a" to FakeClient(), "b" to FakeClient())
        val repository = SdkFileTransferRepository { clients[it] }
        repository.execute("b", TransferRequest.SendDirectory("/local/photos", "/sdcard", "photos")) {}
        assertEquals(null, clients.getValue("a").directorySentTo)
        assertEquals("/sdcard", clients.getValue("b").directorySentTo)
        assertIs<HostError.NotConnected>(repository.execute("c", TransferRequest.SendFile("/l/a", "/r", "a")) {}.exceptionOrNull())
    }

    @Test
    fun sendDirectoryPassesTheParentBecauseTheSdkAddsTheFolderName() = runBlocking<Unit> {
        val client = FakeClient()
        val request = TransferRequest.SendDirectory("/local/photos", "/sdcard", "photos")
        SdkFileTransferRepository { client }.execute("a", request) {}
        assertEquals("/sdcard", client.directorySentTo)
    }

    @Test
    fun fetchedFileIsSavedUnderTheChosenName() = runBlocking<Unit> {
        val chosen = tempFile("chosen.txt", "old")
        val request = TransferRequest.FetchFile("/sdcard/report.txt", chosen.path, "report.txt")
        assertTrue(SdkFileTransferRepository { FakeClient() }.execute("a", request) {}.isSuccess)
        assertEquals("remote", chosen.readText())
        assertFalse(File(chosen.parentFile, "report.txt").exists())
    }

    @Test
    fun cancellingOneDeviceDoesNotMarkAnotherDevicesFailureAsCancelled() = runBlocking<Unit> {
        val failing = object : FakeClient() {
            override suspend fun sendDirectory(localDir: File, remotePath: String, onProgress: ((Long, Long) -> Unit)?) = false
        }
        val repository = SdkFileTransferRepository { failing }
        repository.cancelActive("a")
        val error = repository.execute("b", TransferRequest.SendDirectory("/l/p", "/r", "p")) {}.exceptionOrNull()
        assertIs<HostError.OperationFailed>(error)
    }

    @Test
    fun aTransferStuckInTheSdkIsGivenUpWhenItsPhoneGoesAway() = runBlocking<Unit> {
        // The SDK's folder send can hang for good once the phone stops reading.
        val stuck = object : FakeClient() {
            override suspend fun sendDirectory(localDir: File, remotePath: String, onProgress: ((Long, Long) -> Unit)?): Boolean =
                awaitCancellation()
        }
        var connected: ISecureTransferClient? = stuck
        val repository = SdkFileTransferRepository { connected }
        val result = async(start = CoroutineStart.UNDISPATCHED) { repository.execute("a", TransferRequest.SendDirectory("/l/p", "/r", "p")) {} }
        connected = null
        assertIs<HostError.ConnectionLost>(withTimeout(5_000) { result.await() }.exceptionOrNull())

        // Reconnecting gives the same device a new client, which is not the stuck one.
        connected = stuck
        val again = async(start = CoroutineStart.UNDISPATCHED) { repository.execute("a", TransferRequest.SendDirectory("/l/p", "/r", "p")) {} }
        connected = FakeClient()
        assertIs<HostError.ConnectionLost>(withTimeout(5_000) { again.await() }.exceptionOrNull())
    }

    @Test
    fun operationsFailCleanlyWhenNothingIsConnected() = runBlocking<Unit> {
        val request = TransferRequest.SendFile("/l/a", "/r", "a")
        val error = SdkFileTransferRepository { null }.execute("a", request) {}.exceptionOrNull()
        assertIs<HostError.NotConnected>(error)
    }

    @Test
    fun customCommandWithNoReplyTimesOut() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = awaitCancellation()
        }
        val result = SdkDeviceCommandRepository { client }.executeCustomCommand("a", 0x40, ByteArray(0))
        assertIs<HostError.OperationFailed>(result.exceptionOrNull())
    }

    @Test
    fun remoteFileMapsToFullPath() {
        val mapped = SdkRemoteFile("a.txt", false, 5, 9).toDomain("/sdcard/")
        assertEquals("/sdcard/a.txt", mapped.path)
        assertEquals(5, mapped.sizeBytes)
    }

    @Test
    fun formatterConvertsMillisecondsForTheSdk() {
        val formatter = SdkDisplayFormatter()
        assertEquals("1m 30s", formatter.duration(90_000))
        assertEquals("1.5 KB", formatter.size(1536))
        assertEquals("Unknown date", formatter.date(0))
    }
}
