package com.accord.hhtransfer.data.repository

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
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/** Supplies the connected device's client, or null when nothing is connected. */
typealias ClientProvider = () -> ISecureTransferClient?

private fun ClientProvider.require(): ISecureTransferClient = this() ?: throw HostError.NotConnected()

class SdkRemoteFileRepository(private val client: ClientProvider) : RemoteFileRepository {

    override suspend fun list(path: String): Result<List<RemoteFile>> = sdkResult {
        client.require().listRemoteFiles(path).map { it.toDomain(path) }
    }

    override suspend fun createFolder(path: String): Result<Unit> = sdkResult {
        client.require().createFolder(path).orFail("create folder")
    }

    override suspend fun rename(path: String, newName: String): Result<Unit> = sdkResult {
        client.require().renameFile(path, newName).orFail("rename")
    }

    override suspend fun delete(path: String): Result<Unit> = sdkResult {
        client.require().deleteFile(path).orFail("delete")
    }
}

internal fun SdkRemoteFile.toDomain(parent: String) = RemoteFile(
    name = name,
    path = RemotePath.join(parent, name),
    isDirectory = isDirectory,
    sizeBytes = size,
    lastModifiedEpochMs = lastModified,
)

class SdkFileTransferRepository(private val client: ClientProvider) : FileTransferRepository {

    // The SDK reports a cancelled transfer as a plain false.
    @Volatile
    private var cancelRequested = false

    override suspend fun execute(request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> =
        sdkResult {
            cancelRequested = false
            val succeeded = client.require().run(request) { done, total -> onProgress(TransferProgress(done, total)) }
            if (!succeeded && cancelRequested) throw HostError.TransferCancelled()
            succeeded.orFail("transfer ${request.displayName}")
        }

    override fun cancelActive() {
        cancelRequested = true
        client()?.cancelTransfer()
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
}

class SdkDeviceCommandRepository(private val client: ClientProvider) : DeviceCommandRepository {

    private val reservedCommandIds = with(StandardCommandIds) {
        setOf(
            CMD_LIST_DIR, CMD_SEND_FILE_START, CMD_FETCH_FILE_START, CMD_FETCH_DIR_ZIP_START, CMD_DISCONNECT,
            CMD_SEND_DIR_ZIP_START, CMD_DELETE_FILE, CMD_RENAME_FILE, CMD_CREATE_FOLDER, CMD_SET_DEVICE_ID,
        )
    }

    override suspend fun sendDeviceId(deviceId: String): Result<Unit> = sdkResult {
        client.require().sendDeviceId(deviceId).orFail("send device ID")
    }

    override suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): Result<ByteArray> = sdkResult {
        if (commandId in reservedCommandIds) {
            throw HostError.InvalidInput("Command ID $commandId is reserved for a built-in SDK operation.")
        }
        // Without a handler on the device no reply ever arrives, so don't wait forever.
        withTimeoutOrNull(COMMAND_TIMEOUT_MS.milliseconds) { client.require().executeCustomCommand(commandId, payload) }
            ?: throw HostError.OperationFailed("custom command")
    }

    private companion object {
        const val COMMAND_TIMEOUT_MS = 5_000L
    }
}
