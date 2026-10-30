package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

class ListRemoteFilesUseCase(private val repository: RemoteFileRepository) {
    suspend operator fun invoke(path: String): Result<List<RemoteFile>> =
        repository.list(path).map { files ->
            files.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }
}

class CreateRemoteFolderUseCase(private val repository: RemoteFileRepository) {
    suspend operator fun invoke(parent: String, name: String): Result<Unit> {
        if (!RemotePath.isValidName(name)) return invalidName(name)
        return repository.createFolder(RemotePath.join(parent, name))
    }
}

class RenameRemoteFileUseCase(private val repository: RemoteFileRepository) {
    suspend operator fun invoke(path: String, newName: String): Result<Unit> {
        if (!RemotePath.isValidName(newName)) return invalidName(newName)
        return repository.rename(path, newName)
    }
}

private fun invalidName(name: String): Result<Unit> =
    Result.failure(HostError.InvalidInput("\"$name\" is not a valid file or folder name."))
