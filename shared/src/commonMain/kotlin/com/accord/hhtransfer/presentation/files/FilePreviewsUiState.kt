package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile

/** The thumbnails made so far, by [previewKey], and the photo open in the viewer, if any. */
data class FilePreviewsUiState(
    val thumbnails: Map<String, FilePreview> = emptyMap(),
    val viewer: FileViewer? = null,
) {
    fun thumbnailOf(file: RemoteFile): FilePreview? = thumbnails[previewKey(file)]
}
