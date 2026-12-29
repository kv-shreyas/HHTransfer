package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.repository.RemotePreviewRepository

/**
 * A picture of one of a device's photos. Only pictures that can be read here and are small enough to
 * fetch quickly are previewed: a preview takes its turn on the device's link like any transfer.
 */
class LoadFilePreviewUseCase(private val repository: RemotePreviewRepository) {

    fun canPreview(file: RemoteFile): Boolean =
        FileKind.of(file) == FileKind.Image && file.sizeBytes in 1..MAX_SOURCE_BYTES && repository.canPreview(file.name)

    suspend operator fun invoke(deviceId: String, file: RemoteFile, size: PreviewSize): Result<ByteArray> {
        if (!canPreview(file)) return Result.failure(HostError.InvalidInput("No preview for ${file.name}."))
        return repository.preview(deviceId, file, size)
    }

    companion object {
        /** Bigger pictures are not fetched just to be previewed. */
        const val MAX_SOURCE_BYTES = 25L * 1024 * 1024
    }
}
