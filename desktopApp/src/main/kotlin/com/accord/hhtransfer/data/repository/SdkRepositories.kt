package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.example.secureqt.sdk.client.ISecureTransferClient
import com.example.secureqt.sdk.model.SdkRemoteFile
import com.example.secureqt.sdk.protocol.StandardCommandIds
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/** Supplies a device's client, or null when that device is not connected. */
typealias ClientProvider = (deviceId: String) -> ISecureTransferClient?

private fun ClientProvider.require(deviceId: String): ISecureTransferClient = this(deviceId) ?: throw HostError.NotConnected()

/**
 * Folder operations on a device. Each waits its turn on the device's link and gives up when the device
 * stops answering or its session ends, rather than waiting forever (see [DeviceLinks.call]).
 */
class SdkRemoteFileRepository(private val links: DeviceLinks) : RemoteFileRepository {

    /** With a link lock of its own; the app shares one [DeviceLinks] between all repositories. */
    constructor(client: ClientProvider) : this(DeviceLinks(client))

    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> = sdkResult {
        links.call(deviceId, "list $path") { listRemoteFiles(path) }.map { it.toDomain(path) }
    }

    override suspend fun createFolder(deviceId: String, path: String): Result<Unit> = sdkResult {
        links.call(deviceId, "create folder $path") { createFolder(path) }.orFail("create folder")
    }

    override suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit> = sdkResult {
        links.call(deviceId, "rename $path to $newName") { renameFile(path, newName) }.orFail("rename")
    }

    // Deleting a folder of map tiles removes thousands of files, so it gets longer.
    override suspend fun delete(deviceId: String, path: String): Result<Unit> = sdkResult {
        links.call(deviceId, "delete $path", timeoutMs = DELETE_TIMEOUT_MS) { deleteFile(path) }.orFail("delete")
    }

    private companion object {
        const val DELETE_TIMEOUT_MS = 5 * 60_000L
    }
}

internal fun SdkRemoteFile.toDomain(parent: String) = RemoteFile(
    name = name,
    path = RemotePath.join(parent, name),
    isDirectory = isDirectory,
    sizeBytes = size,
    lastModifiedEpochMs = lastModified,
)

class SdkFileTransferRepository(
    private val client: ClientProvider,
    private val links: DeviceLinks,
) : FileTransferRepository {

    /** With a link lock of its own; the app shares one [DeviceLinks] between all repositories. */
    constructor(client: ClientProvider) : this(client, DeviceLinks(client))

    // The SDK reports a cancelled transfer as a plain false. Devices transfer in parallel, so track each one.
    private val cancelRequested = ConcurrentHashMap.newKeySet<String>()

    // The SDK call runs here rather than in the caller, so the caller can stop waiting for it.
    private val sdkCalls = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun execute(
        deviceId: String,
        request: TransferRequest,
        onProgress: (TransferProgress) -> Unit,
    ): Result<Unit> = sdkResult {
        // Queued transfers, pushes and commands to this device take turns on its link.
        links.exclusive(deviceId, "transfer ${request.displayName}") { transfer(deviceId, request, onProgress) }
    }

    private suspend fun transfer(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit) {
        cancelRequested.remove(deviceId)
        val started = client.require(deviceId)
        val abandoned = AtomicBoolean(false)
        val call = sdkCalls.async {
            started.run(request) { done, total -> if (!abandoned.get()) onProgress(TransferProgress(done, total)) }
        }
        val succeeded = try {
            awaitWhileConnected(deviceId, started, call)
        } catch (error: Throwable) {
            abandoned.set(true)
            call.cancel()
            throw error
        }
        if (!succeeded && cancelRequested.remove(deviceId)) throw HostError.TransferCancelled()
        succeeded.orFail("transfer ${request.displayName}")
    }

    /**
     * An SDK transfer can stay stuck after the device stops answering: it never returns and keeps that
     * session locked. So stop waiting once the device's session is gone or replaced, or soon after a
     * cancel, and let the next transfer in the queue start.
     */
    private suspend fun awaitWhileConnected(deviceId: String, started: ISecureTransferClient, call: Deferred<Boolean>): Boolean {
        var cancelWaitMs = 0L
        while (true) {
            withTimeoutOrNull(POLL_MS.milliseconds) { call.await() }?.let { return it }
            if (client(deviceId) !== started) throw HostError.ConnectionLost()
            if (deviceId in cancelRequested) {
                cancelWaitMs += POLL_MS
                if (cancelWaitMs >= CANCEL_GRACE_MS) {
                    cancelRequested.remove(deviceId)
                    throw HostError.TransferCancelled()
                }
            }
        }
    }

    override fun cancelActive(deviceId: String) {
        cancelRequested.add(deviceId)
        client(deviceId)?.cancelTransfer()
    }

    private suspend fun ISecureTransferClient.run(
        request: TransferRequest,
        onProgress: (Long, Long) -> Unit,
    ): Boolean = when (request) {
        is TransferRequest.SendFile ->
            sendFile(File(request.localPath), request.remoteDirectory, request.fileName, onProgress) && isSaved(request)
        is TransferRequest.SendDirectory ->
            sendDirectory(File(request.localPath), request.remoteDirectory, onProgress)
        is TransferRequest.FetchFile -> fetchFileTo(request, onProgress)
        is TransferRequest.FetchDirectory ->
            fetchRemoteDirectory(request.remotePath, File(request.localDirectory), onProgress)
    }

    // sendFile gets no reply from the device, so its true only means the bytes were written to USB.
    private suspend fun ISecureTransferClient.isSaved(request: TransferRequest.SendFile): Boolean {
        val size = File(request.localPath).length()
        return listRemoteFiles(request.remoteDirectory).any { it.name == request.fileName && it.size == size }
    }

    // The SDK takes a folder and keeps the remote name, but the user may have chosen another name.
    private suspend fun ISecureTransferClient.fetchFileTo(
        request: TransferRequest.FetchFile,
        onProgress: (Long, Long) -> Unit,
    ): Boolean {
        val target = File(request.localPath)
        val folder = target.absoluteFile.parentFile
        if (!fetchFile(request.remotePath, folder, onProgress)) return false
        val fetched = File(folder, request.fileName)
        if (fetched.name != target.name) {
            target.delete()
            return fetched.renameTo(target)
        }
        return true
    }

    private companion object {
        const val POLL_MS = 1_000L
        const val CANCEL_GRACE_MS = 5_000L
    }
}

class SdkDeviceCommandRepository(
    private val client: ClientProvider,
    private val links: DeviceLinks,
) : DeviceCommandRepository {

    /** With a link lock of its own; the app shares one [DeviceLinks] between all repositories. */
    constructor(client: ClientProvider) : this(client, DeviceLinks(client))

    private val reservedCommandIds = with(StandardCommandIds) {
        setOf(
            CMD_LIST_DIR, CMD_SEND_FILE_START, CMD_FETCH_FILE_START, CMD_FETCH_DIR_ZIP_START, CMD_DISCONNECT,
            CMD_SEND_DIR_ZIP_START, CMD_DELETE_FILE, CMD_RENAME_FILE, CMD_CREATE_FOLDER, CMD_SET_DEVICE_ID,
        )
    }

    override suspend fun sendDeviceId(deviceId: String, value: String): Result<Unit> = sdkResult {
        links.call(deviceId, "send device ID") { sendDeviceId(value) }.orFail("send device ID")
    }

    override suspend fun executeCustomCommand(deviceId: String, commandId: Byte, payload: ByteArray): Result<ByteArray> = sdkResult {
        if (commandId in reservedCommandIds) {
            throw HostError.Invalid(ValidationProblem.CommandIdReserved(commandId.toInt()))
        }
        // Without a handler on the device no reply ever arrives, so don't wait forever.
        links.exclusive(deviceId, "custom command $commandId") {
            withTimeoutOrNull(COMMAND_TIMEOUT_MS.milliseconds) { client.require(deviceId).executeCustomCommand(commandId, payload) }
        } ?: throw HostError.OperationFailed("custom command")
    }

    private companion object {
        const val COMMAND_TIMEOUT_MS = 5_000L
    }
}
