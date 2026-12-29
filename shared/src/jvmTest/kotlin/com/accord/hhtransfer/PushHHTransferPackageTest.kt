package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.usecase.PushHHTransferPackageUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PushHHTransferPackageTest {

    private class RecordingTransfers(private val result: Result<Unit> = Result.success(Unit)) : FileTransferRepository {
        val requests = mutableListOf<Pair<String, TransferRequest>>()
        override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
            requests += deviceId to request
            onProgress(TransferProgress(4, 10))
            return result
        }
        override fun cancelActive(deviceId: String) = Unit
    }

    @Test
    fun theApkIsCopiedUnderItsOwnNameToTheDownloadFolderAndNothingElseIsAsked() = runTest {
        val transfers = RecordingTransfers()
        val progress = mutableListOf<Pair<Long, Long>>()

        val result = PushHHTransferPackageUseCase(transfers)("dev-1", "/local/hhtransfer-2.4.apk", "hhtransfer-2.4.apk") { sent, total -> progress += sent to total }

        assertEquals("${AppUpdateTarget.HHTRANSFER_PUSH_DIR}/hhtransfer-2.4.apk", result.getOrThrow())
        assertEquals(
            listOf("dev-1" to TransferRequest.SendFile("/local/hhtransfer-2.4.apk", AppUpdateTarget.HHTRANSFER_PUSH_DIR, "hhtransfer-2.4.apk")),
            transfers.requests,
        )
        assertEquals(listOf(4L to 10L), progress)
    }

    @Test
    fun aFailedCopyIsReportedAsAFailure() = runTest {
        val result = PushHHTransferPackageUseCase(RecordingTransfers(Result.failure(IllegalStateException("cable out"))))("dev-1", "/local/a.apk", "a.apk")

        assertTrue(result.isFailure)
        assertEquals("cable out", result.exceptionOrNull()?.message)
    }
}
