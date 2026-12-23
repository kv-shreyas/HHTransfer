package com.accord.hhtransfer.ui.files

import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.domain.model.RemoteFile

internal sealed interface FileDialog {
    data object NewFolder : FileDialog
    data class Rename(val file: RemoteFile) : FileDialog
    data class Delete(val file: RemoteFile) : FileDialog
}
