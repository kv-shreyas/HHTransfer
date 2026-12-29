package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile

/** A picture of a file: on its way, ready (encoded image bytes), or not to be had. */
sealed interface FilePreview {
    data object Loading : FilePreview

    class Ready(val bytes: ByteArray) : FilePreview

    data object Unavailable : FilePreview
}

/** Which picture belongs to [file]: the same path with another size or date is another picture. */
fun previewKey(file: RemoteFile): String = "${file.path}@${file.sizeBytes}@${file.lastModifiedEpochMs}"
