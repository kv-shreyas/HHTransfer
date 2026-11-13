package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileLocalFileRepository : LocalFileRepository {

    override suspend fun list(directory: String): Result<List<FileEntry>> = io {
        val folder = File(directory)
        if (!folder.exists()) return@io emptyList()
        if (!folder.isDirectory) throw HostError.InvalidInput("$directory is not a folder.")
        folder.listFiles().orEmpty()
            .map { FileEntry(it.name, it.absolutePath, it.isDirectory, if (it.isFile) it.length() else 0, it.lastModified()) }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    override suspend fun createFolder(path: String): Result<Unit> = io {
        val folder = File(path)
        if (folder.exists()) throw HostError.InvalidInput("${folder.name} already exists.")
        if (!folder.mkdirs()) throw HostError.OperationFailed("create ${folder.name}")
    }

    override suspend fun rename(path: String, newName: String): Result<Unit> = io {
        if (!RemotePath.isValidName(newName)) throw HostError.InvalidInput("$newName can't be used as a name.")
        val source = File(path)
        if (!source.exists()) throw HostError.InvalidInput("${source.name} no longer exists.")
        val target = File(source.parentFile, newName)
        if (target.exists()) throw HostError.InvalidInput("$newName already exists.")
        if (!source.renameTo(target)) throw HostError.OperationFailed("rename ${source.name}")
    }

    override suspend fun delete(path: String): Result<Unit> = io {
        val target = File(path)
        // Already gone is what was wanted.
        if (target.exists() && !target.deleteRecursively()) throw HostError.OperationFailed("delete ${target.name}")
    }

    private suspend fun <T> io(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
