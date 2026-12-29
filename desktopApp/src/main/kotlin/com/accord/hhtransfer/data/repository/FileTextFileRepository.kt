package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.TextFileRepository
import com.accord.hhtransfer.domain.repository.TextFileWriter
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and writes text files on this computer's disk as UTF-8. */
class FileTextFileRepository : TextFileRepository, TextFileWriter {
    override suspend fun readText(path: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            Result.success(File(path).readText(Charsets.UTF_8))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }

    override suspend fun writeText(path: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            File(path).apply { parentFile?.mkdirs() }.writeText(text, Charsets.UTF_8)
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
