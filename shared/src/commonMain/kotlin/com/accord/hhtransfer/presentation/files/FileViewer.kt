package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile

/** One photo looked at on its own: the large picture, and its thumbnail to show until that comes. */
data class FileViewer(
    val file: RemoteFile,
    val image: FilePreview,
    val placeholder: ByteArray? = null,
)
