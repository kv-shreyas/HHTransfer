package com.accord.hhtransfer.presentation.devicemanagement

import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_work_directory

sealed interface FileEditor {
    val name: String

    data class NewFolder(override val name: String = "") : FileEditor
    data class Rename(val entry: FileEntry, override val name: String = entry.name) : FileEditor
}

sealed interface FileConfirmation {
    /** [warning] flags something SmartNav needs, such as its open database. */
    data class Delete(val entries: List<FileEntry>, val warning: UiText? = null) : FileConfirmation

    /** Copying would replace [names] at the destination. */
    data class Replace(val names: List<String>, val destination: String, val action: PendingCopy) : FileConfirmation
}

/** A copy waiting for a Replace answer. */
sealed interface PendingCopy {
    data class AddToDesktop(val sourcePaths: List<String>, val directory: String) : PendingCopy
    data class AddToDevice(val deviceId: String, val requests: List<TransferRequest>) : PendingCopy
    data class Transfer(val deviceId: String, val requests: List<TransferRequest>, val label: UiText) : PendingCopy
}

data class DeviceFilesUiState(
    val workDirectory: String = "",
    val devices: List<UsbDevice> = emptyList(),
    /** Every device seen this session by id, so a disconnected one can still be named. */
    val labels: Map<String, String> = emptyMap(),
    val source: DataSource = DataSource.Desktop,
    val currentPath: String = "",
    val entries: List<FileEntry> = emptyList(),
    val isLoading: Boolean = false,
    val isWorking: Boolean = false,
    /** Ticked rows, by path. */
    val checked: Set<String> = emptySet(),
    val editor: FileEditor? = null,
    val confirmation: FileConfirmation? = null,
    /** Transfers this screen queued that haven't finished, so the list refreshes when they do. */
    val pending: Set<Long> = emptySet(),
    val message: UiText? = null,
    val error: UiText? = null,
) {
    /** The top of what can be browsed: the work directory, or SmartNav's folder on the device. */
    val root: String get() = if (source == DataSource.Desktop) workDirectory.trimEnd('/') else SmartNavLayout.APP_ROOT

    val device: UsbDevice? get() = (source as? DataSource.Device)?.let { s -> devices.firstOrNull { it.id == s.deviceId } }

    /** The chosen device is not connected: its listing was cleared and is fetched again when it reconnects. */
    val deviceDisconnected: Boolean get() = source is DataSource.Device && device == null

    val deviceLabel: String? get() = (source as? DataSource.Device)?.let { labels[it.deviceId] ?: it.deviceId }

    val canGoUp: Boolean get() = currentPath.trimEnd('/') != root

    /** [currentPath] below [root], empty at the top. */
    val relativePath: String get() = currentPath.trimEnd('/').removePrefix(root).trim('/')

    /** Labels and paths from the root down to [currentPath]. */
    val breadcrumb: List<Pair<UiText, String>>
        get() {
            val top = (if (source == DataSource.Desktop) uiText(Res.string.files_work_directory) else UiText.Raw(SmartNavLayout.APP_DIR_NAME)) to root
            var path = root
            return listOf(top) + relativePath.split('/').filter { it.isNotEmpty() }.map { part ->
                path = RemotePath.join(path, part)
                UiText.Raw(part) to path
            }
        }

    val checkedEntries: List<FileEntry> get() = entries.filter { it.path in checked }
}
