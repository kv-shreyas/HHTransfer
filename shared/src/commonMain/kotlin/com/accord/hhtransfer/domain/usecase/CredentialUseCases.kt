package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.CredentialRules
import com.accord.hhtransfer.domain.model.DeviceCredentials
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.TextFileRepository

/**
 * Reads which passwords a device holds: lists SmartNav's password folder on it, then fetches each
 * password file there into [cacheRoot] and reads it. The fetched copies are deleted straight after,
 * so no password is left on this computer. Each is read as SmartNav reads it, its last line; a
 * missing or empty file (or no folder) means that password is not set. The device is not changed.
 */
class ReadDeviceCredentialsUseCase(
    private val remote: RemoteFileRepository,
    private val transfers: FileTransferRepository,
    private val texts: TextFileRepository,
    private val localFiles: LocalFileRepository,
    private val cacheRoot: String,
) {
    suspend operator fun invoke(deviceId: String): Result<DeviceCredentials> {
        val present = remote.list(deviceId, SmartNavCredential.REMOTE_DIRECTORY).fold(
            onSuccess = { listing -> listing.filterNot { it.isDirectory }.mapTo(HashSet()) { it.name } },
            // No password folder yet: no password is set. Losing the device is an error.
            onFailure = { error -> if (error.isConnectionError()) return Result.failure(error) else emptySet() },
        )
        val folder = DeviceDataLayout.deviceFolder(cacheRoot, deviceId)
        // A clean folder of this device's own, so no earlier copy is ever read by mistake.
        localFiles.delete(folder)
        localFiles.createFolder(folder).getOrElse { return Result.failure(it) }
        return try {
            val files = SmartNavCredential.entries.associateWith { credential ->
                if (credential.fileName !in present) return@associateWith null
                val copy = "$folder/${credential.fileName}"
                val remotePath = "${SmartNavCredential.REMOTE_DIRECTORY}/${credential.fileName}"
                transfers.execute(deviceId, TransferRequest.FetchFile(remotePath, copy, credential.fileName)) {}.getOrElse { return Result.failure(it) }
                CredentialRules.savedValue(texts.readText(copy).getOrElse { return Result.failure(it) })
            }
            Result.success(DeviceCredentials(files))
        } finally {
            localFiles.delete(folder)
        }
    }
}

/**
 * Which of [credentials] SmartNav would not accept, with why ([CredentialRules]). Nothing is written
 * while any of those to be written has a problem.
 */
class ValidateCredentialsUseCase {
    operator fun invoke(
        values: Map<SmartNavCredential, String>,
        credentials: Collection<SmartNavCredential> = SmartNavCredential.entries,
    ): Map<SmartNavCredential, CredentialProblem> =
        credentials.mapNotNull { credential -> CredentialRules.problemWith(values[credential].orEmpty())?.let { credential to it } }.toMap()
}
