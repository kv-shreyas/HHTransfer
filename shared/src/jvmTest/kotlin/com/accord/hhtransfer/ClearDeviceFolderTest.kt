package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.ClearDeviceFolderUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ClearDeviceFolderTest {

    private class Files(
        private val listing: Result<List<RemoteFile>>,
        private val stuck: Set<String> = emptySet(),
    ) : RemoteFileRepository {
        val deleted = mutableListOf<String>()
        override suspend fun list(deviceId: String, path: String) = listing
        override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
        override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
        override suspend fun delete(deviceId: String, path: String): Result<Unit> =
            if (path in stuck) Result.failure(IllegalStateException("busy")) else Result.success(Unit).also { deleted += path }
    }

    private fun file(name: String, folder: Boolean = false) = RemoteFile(name, "/inbox/$name", folder, 0, 0)

    @Test
    fun everyFileAndFolderInTheFolderIsDeleted() = runTest {
        val files = Files(Result.success(listOf(file("hhtransfer_update.apk"), file("receiver_firmware.bin"), file("old", folder = true))))

        val result = ClearDeviceFolderUseCase(files)("dev-1", "/inbox")

        assertEquals(3, result.getOrThrow())
        assertEquals(listOf("/inbox/hhtransfer_update.apk", "/inbox/receiver_firmware.bin", "/inbox/old"), files.deleted)
    }

    @Test
    fun aFolderThatIsntThereYetHasNothingToClear() = runTest {
        val result = ClearDeviceFolderUseCase(Files(Result.failure(IllegalStateException("not found"))))("dev-1", "/inbox")

        assertEquals(0, result.getOrThrow())
    }

    @Test
    fun anythingLeftStopsTheUpdateAndSaysHowMuch() = runTest {
        val files = Files(Result.success(listOf(file("a.apk"), file("b.apk"))), stuck = setOf("/inbox/b.apk"))

        val error = ClearDeviceFolderUseCase(files)("dev-1", "/inbox").exceptionOrNull()

        assertTrue(error is HostError.Invalid)
        assertEquals(ValidationProblem.UpdateFolderNotCleared("/inbox", left = 1), error.problem)
        assertEquals(listOf("/inbox/a.apk"), files.deleted, "every file is still tried")
    }
}
