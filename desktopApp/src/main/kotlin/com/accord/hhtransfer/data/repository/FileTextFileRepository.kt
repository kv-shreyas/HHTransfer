package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.TextFileRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads text files from this computer's disk as UTF-8. */
class FileTextFileRepository : TextFileRepository {
    override suspend fun readText(path: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            Result.success(File(path).readText(Charsets.UTF_8))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
