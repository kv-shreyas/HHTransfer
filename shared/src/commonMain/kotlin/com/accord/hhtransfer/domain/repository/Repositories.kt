package com.accord.hhtransfer.domain.repository

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ConnectionRepository {
    val state: StateFlow<ConnectionState>
    fun observeDevices(): Flow<List<UsbDevice>>
    suspend fun connect(deviceId: String): Result<Unit>
    suspend fun disconnect()
}

interface RemoteFileRepository {
    suspend fun list(path: String): Result<List<RemoteFile>>
    suspend fun createFolder(path: String): Result<Unit>
    suspend fun rename(path: String, newName: String): Result<Unit>
    suspend fun delete(path: String): Result<Unit>
}

interface FileTransferRepository {
    suspend fun execute(request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit>
    fun cancelActive()
}

interface DeviceCommandRepository {
    suspend fun sendDeviceId(deviceId: String): Result<Unit>
    suspend fun executeCustomCommand(commandId: Byte, payload: ByteArray): Result<ByteArray>
}
