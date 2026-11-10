package com.accord.hhtransfer.domain.repository

import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WorkspaceFile
import kotlinx.coroutines.flow.StateFlow

interface ConnectionRepository {
    /** Every phone on USB, with its own connection state. */
    val devices: StateFlow<List<UsbDevice>>
    suspend fun connect(deviceId: String): Result<Unit>
    suspend fun disconnect(deviceId: String)
}

// Every device operation names its device, because several can be connected at once.

interface RemoteFileRepository {
    suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>>
    suspend fun createFolder(deviceId: String, path: String): Result<Unit>
    suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit>
    suspend fun delete(deviceId: String, path: String): Result<Unit>
}

interface FileTransferRepository {
    suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit>
    /** Cancels whatever transfer is running on [deviceId]. Other devices carry on. */
    fun cancelActive(deviceId: String)
}

interface DeviceCommandRepository {
    /** Sends [value] to the client app on [deviceId] as the ID it should use for this host. */
    suspend fun sendDeviceId(deviceId: String, value: String): Result<Unit>
    suspend fun executeCustomCommand(deviceId: String, commandId: Byte, payload: ByteArray): Result<ByteArray>
}

/** Files on this computer that the SmartNav tools stage before upload. */
interface LocalWorkspaceRepository {
    /** The folders directly inside [root], each with all of its files. */
    suspend fun listFolders(root: String): Result<List<LocalFolder>>
    suspend fun readFolder(path: String): Result<LocalFolder>
    /** Which of [files] already exist under [root], by relative path. */
    suspend fun existing(root: String, files: List<WorkspaceFile>): List<String>
    suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean): Result<Unit>
    /** Writes [contents] to a new temporary file called [fileName] and returns its path. */
    suspend fun writeTemporary(fileName: String, contents: String): Result<String>
    /**
     * Copies the file or folder at [sourcePath] into [directory], creating it if needed.
     * Files with the same name are replaced: this only ever touches the staging workspace.
     */
    suspend fun copyInto(sourcePath: String, directory: String): Result<Unit>
}

/** Opens offline map files on this computer for previewing. */
interface OfflineMapRepository {
    suspend fun open(file: OfflineMapFile): Result<OfflineMap>
}
