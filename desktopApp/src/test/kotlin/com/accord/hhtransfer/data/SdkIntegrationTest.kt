package com.accord.hhtransfer.data

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.OsUpdateProgress
import com.accord.hhtransfer.data.repository.SdkOsUpdateRepository
import com.accord.hhtransfer.data.repository.SdkConnectionRepository
import java.nio.ByteBuffer
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.FirmwareProgress
import com.accord.hhtransfer.domain.model.InstallResult
import com.accord.hhtransfer.data.repository.SdkAppInstallRepository
import com.accord.hhtransfer.data.repository.SdkDeviceInfoRepository
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.domain.model.StorageSpace
import com.accord.hhtransfer.data.repository.SdkFirmwareUpdateRepository
import com.accord.hhtransfer.data.repository.SdkDeviceCommandRepository
import com.accord.hhtransfer.data.repository.SdkFileTransferRepository
import com.accord.hhtransfer.data.repository.DeviceLinks
import com.accord.hhtransfer.data.repository.SdkRemoteFileRepository
import kotlinx.coroutines.CompletableDeferred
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

    private fun state(id: String, status: DesktopSessionStatus) = mapOf(id to DesktopSessionState(id, "Device", status))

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
    fun aTransferStuckInTheSdkIsGivenUpWhenItsDeviceGoesAway() = runBlocking<Unit> {
        // The SDK's folder send can hang for good once the device stops reading.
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
    fun aFolderOperationTheDeviceNeverAnswersFailsInsteadOfWaitingForever() = runBlocking<Unit> {
        // A push lists the folder and renames the database; neither may hang the push for good.
        val silent = object : FakeClient() {
            override suspend fun listRemoteFiles(path: String): List<SdkRemoteFile> = awaitCancellation()
            override suspend fun renameFile(remotePath: String, newName: String): Boolean = awaitCancellation()
        }
        val remote = SdkRemoteFileRepository(DeviceLinks({ silent }, callTimeoutMs = 200))
        assertIs<HostError.OperationFailed>(withTimeout(5_000) { remote.list("a", "/sdcard/db") }.exceptionOrNull())
        assertIs<HostError.OperationFailed>(withTimeout(5_000) { remote.rename("a", "/sdcard/db/x", "y") }.exceptionOrNull())
    }

    @Test
    fun aFolderOperationIsGivenUpWhenItsDeviceGoesAway() = runBlocking<Unit> {
        val silent = object : FakeClient() {
            override suspend fun renameFile(remotePath: String, newName: String): Boolean = awaitCancellation()
        }
        var connected: ISecureTransferClient? = silent
        val remote = SdkRemoteFileRepository { connected }
        val result = async(start = CoroutineStart.UNDISPATCHED) { remote.rename("a", "/sdcard/db/x", "y") }
        connected = FakeClient()
        assertIs<HostError.ConnectionLost>(withTimeout(5_000) { result.await() }.exceptionOrNull())
    }

    @Test
    fun aDeviceLinkCarriesOneOperationAtATime() = runBlocking<Unit> {
        // A queued transfer and a push's folder listing to the same device must not interleave.
        val transferring = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var listedDuringTransfer = false
        val client = object : FakeClient() {
            override suspend fun sendDirectory(localDir: File, remotePath: String, onProgress: ((Long, Long) -> Unit)?): Boolean {
                transferring.complete(Unit)
                release.await()
                return true
            }
            override suspend fun listRemoteFiles(path: String): List<SdkRemoteFile> {
                if (!release.isCompleted) listedDuringTransfer = true
                return listing
            }
        }
        val links = DeviceLinks({ client })
        val transfers = SdkFileTransferRepository({ client }, links)
        val remote = SdkRemoteFileRepository(links)

        val transfer = async { transfers.execute("a", TransferRequest.SendDirectory("/l/p", "/r", "p")) {} }
        withTimeout(5_000) { transferring.await() }
        val listing = async { remote.list("a", "/r") }
        // The listing waits for the transfer; another device's link would not.
        assertTrue(withTimeoutOrNull(300.milliseconds) { listing.await() } == null)
        release.complete(Unit)
        assertTrue(withTimeout(5_000) { transfer.await() }.isSuccess)
        assertTrue(withTimeout(5_000) { listing.await() }.isSuccess)
        assertFalse(listedDuringTransfer)
    }

    @Test
    fun operationsFailCleanlyWhenNothingIsConnected() = runBlocking<Unit> {
        val request = TransferRequest.SendFile("/l/a", "/r", "a")
        val error = SdkFileTransferRepository { null }.execute("a", request) {}.exceptionOrNull()
        assertIs<HostError.NotConnected>(error)
    }

    @Test
    fun deviceInfoIsDecodedAsTheDeviceSendsIt() = runBlocking<Unit> {
        // As the device's DeviceInfoCommandCodec writes it; the serial couldn't be read (empty).
        val strings = listOf("3.1.0", "SN.2026.06", "4.0.7", "").map { it.toByteArray() }
        val reply = ByteBuffer.allocate(strings.sumOf { 4 + it.size } + 4 + 3 + 4).apply {
            strings.forEach { putInt(it.size).put(it) }
            putInt(82).put(1).put(2).put(1).putInt(10_000)
        }.array()
        var asked: Byte = 0
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = reply.also { asked = commandId }
        }
        val info = SdkDeviceInfoRepository(client = { client }).deviceInfo("a").getOrThrow()
        assertEquals(0x1A.toByte(), asked)
        assertEquals("3.1.0", info.smartNavVersion)
        assertEquals("4.0.7", info.firmwareVersion)
        assertEquals(null, info.serialNumber)
        assertEquals(BatteryInfo(82, BatteryStatus.Charging, PowerSource.Usb, BatteryHealth.Good, 10_000), info.battery)
        // That reply is an older transfer app's: it stops after the battery, so the free space is unknown.
        assertEquals(null, info.storage)
    }

    @Test
    fun aNewerDeviceAppAlsoSendsItsFreeSpace() = runBlocking<Unit> {
        fun reply(free: Long, total: Long): ByteArray {
            val strings = listOf("3.1.0", "SN", "4.0.7", "S1").map { it.toByteArray() }
            return ByteBuffer.allocate(strings.sumOf { 4 + it.size } + 4 + 3 + 4 + 8 + 8).apply {
                strings.forEach { putInt(it.size).put(it) }
                putInt(82).put(1).put(2).put(1).putInt(10_000)
                putLong(free).putLong(total)
            }.array()
        }
        suspend fun storageFrom(bytes: ByteArray): StorageSpace? {
            val client = object : FakeClient() {
                override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = bytes
            }
            return SdkDeviceInfoRepository(client = { client }).deviceInfo("a").getOrThrow().storage
        }
        assertEquals(StorageSpace(12_000_000_000, 64_000_000_000), storageFrom(reply(12_000_000_000, 64_000_000_000)))
        // -1 is what the device sends when it couldn't read its storage.
        assertEquals(null, storageFrom(reply(-1, -1)))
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

    // ---- Update on the Go: the transfer app's package commands, byte for byte

    private fun str(value: String): ByteArray = value.toByteArray().let { ByteBuffer.allocate(4 + it.size).putInt(it.size).put(it).array() }

    private fun packageBlock(installed: Boolean, code: Long, name: String, pkg: String) =
        ByteBuffer.allocate(1 + 8).put(if (installed) 1 else 0).putLong(code).array() + str(name) + str(pkg)

    @Test
    fun packageInfoAndInstallUseTheTransferAppsWireFormat() = runBlocking<Unit> {
        val sent = mutableListOf<Pair<Byte, ByteArray>>()
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? {
                sent += commandId to payload
                return when (commandId) {
                    0x12.toByte() -> packageBlock(true, 321, "3.2.1", "com.example.smartnav_v3")
                    0x13.toByte() -> byteArrayOf(0) + str("Installed 3.3.0.") + packageBlock(true, 330, "3.3.0", "com.example.smartnav_v3")
                    else -> null
                }
            }
        }
        val repository = SdkAppInstallRepository { client }

        val app = repository.installedApp("a", "com.example.smartnav_v3").getOrThrow()
        assertEquals(InstalledApp("com.example.smartnav_v3", true, 321, "3.2.1"), app)
        assertContentEquals(str("com.example.smartnav_v3"), sent[0].second)

        val outcome = repository.install("a", "/sdcard/x/smartnav_update.apk", "com.example.smartnav_v3").getOrThrow()
        assertEquals(InstallResult.Installed, outcome.result)
        assertEquals("Installed 3.3.0.", outcome.message)
        assertEquals(330, outcome.app.versionCode)
        assertContentEquals(str("/sdcard/x/smartnav_update.apk") + str("com.example.smartnav_v3"), sent[1].second)
    }

    @Test
    fun aTransferAppThatDoesNotKnowTheCommandIsReportedAsTooOld() = runBlocking<Unit> {
        // An older transfer app skips unknown commands and never answers.
        val old = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = awaitCancellation()
        }
        val error = SdkAppInstallRepository { old }.installedApp("a", "com.example.smartnav_v3").exceptionOrNull()
        assertIs<HostError.InvalidInput>(error)
        assertEquals(ValidationProblem.DeviceAppTooOldForUpdates, (error as HostError.Invalid).problem)
    }

    @Test
    fun aRefusedInstallCarriesTheDevicesReason() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? =
                byteArrayOf(1) + str("older than the installed 3.3.0") + packageBlock(true, 330, "3.3.0", "com.example.smartnav_v3")
        }
        val outcome = SdkAppInstallRepository { client }.install("a", "/p.apk", "com.example.smartnav_v3").getOrThrow()
        assertEquals(InstallResult.Rejected, outcome.result)
        assertEquals("older than the installed 3.3.0", outcome.message)
    }

    private val fastFirmware = SdkFirmwareUpdateRepository.Timing(commandTimeoutMs = 200, pollIntervalMs = 1, overallTimeoutMs = 5_000, missedPollsAllowed = 2)

    private fun status(phase: Int, result: Int, percent: Int, step: String, message: String = "", version: String = ""): ByteArray =
        byteArrayOf(phase.toByte(), result.toByte()) + ByteBuffer.allocate(4).putInt(percent).array() + str(step) + str(message) + str(version)

    @Test
    fun theFirmwareUpdateIsStartedThenPolledAndEveryStepAndPercentageIsPassedOn() = runBlocking<Unit> {
        val sent = mutableListOf<Byte>()
        var startPayload: ByteArray? = null
        val statuses = ArrayDeque(
            listOf(
                status(1, 2, 0, "PREPARING"),
                status(1, 2, 10, "VALIDATING_FILE"),
                status(1, 2, 10, "VALIDATING_FILE"),
                status(1, 2, 55, "TRANSFERRING_DATA"),
                status(2, 0, 100, "SUCCESS", "Receiver firmware updated to 70.0.1.", "70.0.1"),
            ),
        )
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? {
                sent += commandId
                return when (commandId) {
                    0x15.toByte() -> { startPayload = payload; byteArrayOf(0) + str("Receiver firmware update started.") }
                    0x16.toByte() -> statuses.removeFirst()
                    else -> error("unexpected command $commandId")
                }
            }
        }
        val progress = mutableListOf<FirmwareProgress>()
        val outcome = SdkFirmwareUpdateRepository(client = { client }, timing = fastFirmware)
            .updateFirmware("a", "/sdcard/x/receiver_firmware.bin") { progress += it }.getOrThrow()

        assertEquals(listOf<Byte>(0x15, 0x16, 0x16, 0x16, 0x16, 0x16), sent, "0x14 isn't used when the device knows 0x15")
        assertContentEquals(str("/sdcard/x/receiver_firmware.bin"), startPayload)
        assertEquals(listOf(0, 10, 55, 100), progress.map { it.percent }, "repeats aren't passed on")
        assertEquals("TRANSFERRING_DATA", progress[2].step)
        assertTrue(outcome.updated)
        assertEquals("Receiver firmware updated to 70.0.1.", outcome.message)
    }

    @Test
    fun aFirmwareUpdateTheDeviceRefusesToStartIsRejectedWithItsReason() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? =
                byteArrayOf(2) + str("The firmware file isn't on the device (/f.bin).")
        }
        val outcome = SdkFirmwareUpdateRepository(client = { client }, timing = fastFirmware).updateFirmware("a", "/f.bin").getOrThrow()
        assertTrue(outcome.rejected && !outcome.updated)
        assertEquals("The firmware file isn't on the device (/f.bin).", outcome.message)
    }

    @Test
    fun aDeviceThatStopsAnsweringMidFlashFailsTheUpdate() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? =
                if (commandId == 0x15.toByte()) byteArrayOf(0) + str("started") else awaitCancellation()
        }
        val result = SdkFirmwareUpdateRepository(client = { client }, timing = fastFirmware).updateFirmware("a", "/f.bin")
        assertIs<HostError.OperationFailed>(result.exceptionOrNull())
    }

    @Test
    fun anOlderTransferAppThatIgnores0x15GetsTheUpdateWith0x14() = runBlocking<Unit> {
        val sent = mutableListOf<Pair<Byte, ByteArray>>()
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? {
                sent += commandId to payload
                if (commandId == 0x15.toByte()) awaitCancellation()
                return byteArrayOf(0) + str("Receiver firmware updated to 2.1.0.") + str("2.1.0")
            }
        }
        val progress = mutableListOf<FirmwareProgress>()
        val outcome = SdkFirmwareUpdateRepository(client = { client }, timing = fastFirmware)
            .updateFirmware("a", "/sdcard/x/receiver_firmware.bin") { progress += it }.getOrThrow()
        assertEquals(listOf<Byte>(0x15, 0x14), sent.map { it.first })
        assertContentEquals(str("/sdcard/x/receiver_firmware.bin"), sent[1].second)
        assertTrue(outcome.updated)
        assertEquals("2.1.0", outcome.firmwareVersion)
        assertTrue(progress.isEmpty(), "an older transfer app reports no progress")

        val refused = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? =
                if (commandId == 0x15.toByte()) awaitCancellation() else byteArrayOf(1) + str("Battery is at 6%.") + str("")
        }
        val outcome2 = SdkFirmwareUpdateRepository(client = { refused }, timing = fastFirmware).updateFirmware("a", "/f.bin").getOrThrow()
        assertTrue(outcome2.rejected && !outcome2.updated)
        assertEquals("Battery is at 6%.", outcome2.message)
    }

    // ---- OS Update on the Go

    private val fastOs = SdkOsUpdateRepository.Timing(commandTimeoutMs = 200, pollIntervalMs = 1, overallTimeoutMs = 5_000, missedPollsAllowed = 3)

    private fun osStatus(phase: Int, result: Int, available: Boolean, engine: Int, percent: Int, error: Int, step: String, message: String = "", os: String = "AccordOS_2.0.1"): ByteArray =
        byteArrayOf(phase.toByte(), result.toByte(), if (available) 1 else 0) +
            ByteBuffer.allocate(12).putInt(engine).putInt(percent).putInt(error).array() + str(step) + str(message) + str(os)

    @Test
    fun theOsCheckSaysWhetherTheUpdaterIsReachableAndWhichOsRuns() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? =
                osStatus(0, 2, available = false, engine = 0, percent = 0, error = 0, step = "", message = "This device's OS doesn't let HHTransfer reach update_engine.")
        }
        val check = SdkOsUpdateRepository(client = { client }, timing = fastOs).check("a").getOrThrow()
        assertFalse(check.reachable)
        assertEquals("AccordOS_2.0.1", check.osVersion)
        assertEquals("This device's OS doesn't let HHTransfer reach update_engine.", check.message)
    }

    @Test
    fun theOsUpdateIsStartedThenPolledUntilApplied() = runBlocking<Unit> {
        val sent = mutableListOf<Byte>()
        var startPayload: ByteArray? = null
        val statuses = ArrayDeque(
            listOf(
                osStatus(1, 2, true, 3, 20, 0, "Writing the update"),
                osStatus(1, 2, true, 3, 20, 0, "Writing the update"),
                osStatus(1, 2, true, 5, 95, 0, "Finalizing"),
                osStatus(2, 0, true, 6, 100, 0, "Applied; restart to finish", "OS update applied. Restart the device to finish."),
            ),
        )
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? {
                sent += commandId
                return when (commandId) {
                    0x17.toByte() -> { startPayload = payload; byteArrayOf(0) + str("OS update started.") }
                    0x18.toByte() -> statuses.removeFirst()
                    0x19.toByte() -> byteArrayOf(1) + str("Restarting.")
                    else -> error("unexpected command $commandId")
                }
            }
        }
        val repository = SdkOsUpdateRepository(client = { client }, timing = fastOs)
        val progress = mutableListOf<OsUpdateProgress>()
        val outcome = repository.apply("a", "/sdcard/updateOs") { progress += it }.getOrThrow()
        assertContentEquals(str("/sdcard/updateOs"), startPayload)
        assertEquals(listOf(20, 95, 100), progress.map { it.percent }, "repeats aren't passed on")
        assertEquals("Finalizing", progress[1].label)
        assertTrue(outcome.applied)
        repository.restart("a").getOrThrow()
        assertEquals(listOf<Byte>(0x17, 0x18, 0x18, 0x18, 0x18, 0x19), sent)
    }

    @Test
    fun anOsUpdateTheDeviceRefusesIsRejectedWithItsReason() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = byteArrayOf(2) + str("Battery is at 7%. An OS update needs at least 10%.")
        }
        val outcome = SdkOsUpdateRepository(client = { client }, timing = fastOs).apply("a", "/sdcard/updateOs").getOrThrow()
        assertTrue(outcome.rejected && !outcome.applied)
        assertEquals("Battery is at 7%. An OS update needs at least 10%.", outcome.message)
    }

    @Test
    fun anOlderSecureQtWithoutOsCommandsIsToldToUpdate() = runBlocking<Unit> {
        val client = object : FakeClient() {
            override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): ByteArray? = awaitCancellation()
        }
        val error = SdkOsUpdateRepository(client = { client }, timing = fastOs).check("a").exceptionOrNull()
        assertEquals(ValidationProblem.DeviceAppTooOldForOsUpdate, (error as HostError.Invalid).problem)
    }
}
