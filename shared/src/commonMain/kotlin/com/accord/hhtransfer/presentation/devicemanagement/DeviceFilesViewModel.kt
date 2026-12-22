package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UploadItem
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_phone_disconnected
import com.accord.hhtransfer.resources.files_copies_failed
import com.accord.hhtransfer.resources.files_delete_database_warning
import com.accord.hhtransfer.resources.files_delete_phone_warning
import com.accord.hhtransfer.resources.files_deleted
import com.accord.hhtransfer.resources.files_sending
import com.accord.hhtransfer.resources.files_copying
import com.accord.hhtransfer.resources.files_added
import com.accord.hhtransfer.resources.files_adding_to_phone
import com.accord.hhtransfer.resources.files_queued
import com.accord.hhtransfer.resources.files_work_directory
import com.accord.hhtransfer.resources.count_item
import com.accord.hhtransfer.resources.count_transfer
import com.accord.hhtransfer.resources.count_copy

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
    data class AddToDesktop(val sourcePath: String, val directory: String) : PendingCopy
    data class AddToPhone(val deviceId: String, val requests: List<TransferRequest>) : PendingCopy
    data class Transfer(val deviceId: String, val requests: List<TransferRequest>, val label: UiText) : PendingCopy
}

data class DeviceFilesUiState(
    val workDirectory: String = "",
    val devices: List<UsbDevice> = emptyList(),
    /** Every phone seen this session by id, so a disconnected one can still be named. */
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
    /** The top of what can be browsed: the work directory, or SmartNav's folder on the phone. */
    val root: String get() = if (source == DataSource.Desktop) workDirectory.trimEnd('/') else SmartNavLayout.APP_ROOT

    val phone: UsbDevice? get() = (source as? DataSource.Phone)?.let { s -> devices.firstOrNull { it.id == s.deviceId } }

    /** The chosen phone is not connected: its listing was cleared and is fetched again when it reconnects. */
    val phoneDisconnected: Boolean get() = source is DataSource.Phone && phone == null

    val phoneLabel: String? get() = (source as? DataSource.Phone)?.let { labels[it.deviceId] ?: it.deviceId }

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

/**
 * Device management's files half: the SmartNav folder on a phone, or this computer's work directory,
 * with the usual folder chores on either side. Copies between them keep the same place in the
 * tree, so a file sent from work directory/maps/vector lands in SmartNavV3/maps/vector, and back.
 * Copies to and from a phone go through the transfer queue, so they show on the Transfers screen.
 */
class DeviceFilesViewModel(
    private val localFiles: LocalFileRepository,
    private val workspace: LocalWorkspaceRepository,
    private val remote: RemoteFileRepository,
    private val transfers: TransferScheduler,
    private val pathPicker: LocalPathPicker,
    connections: ConnectionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceFilesUiState())
    val state: StateFlow<DeviceFilesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { connections.devices.collect { all -> onDevicesChanged(all.filter { it.isConnected }) } }
        viewModelScope.launch { transfers.items.collect(::onTransfersChanged) }
    }

    fun setWorkDirectory(path: String) {
        if (path == _state.value.workDirectory) return
        _state.update { it.copy(workDirectory = path) }
        if (_state.value.source == DataSource.Desktop) openSource(DataSource.Desktop)
    }

    /**
     * A phone that disconnects has its listing cleared; when it comes back it is listed afresh from
     * the top, since anything on it may have changed meanwhile.
     */
    private fun onDevicesChanged(connected: List<UsbDevice>) {
        val before = _state.value
        val ids = connected.map { it.id }.toSet()
        val wasConnected = before.devices.map { it.id }.toSet()
        _state.update { it.copy(devices = connected, labels = it.labels + connected.associate { d -> d.id to d.label }) }
        val source = before.source as? DataSource.Phone ?: return
        when {
            source.deviceId in wasConnected && source.deviceId !in ids -> _state.update {
                it.copy(
                    entries = emptyList(), checked = emptySet(), editor = null, confirmation = null, currentPath = it.root,
                    message = uiText(Res.string.files_phone_disconnected, it.phoneLabel.orEmpty()),
                )
            }
            source.deviceId !in wasConnected && source.deviceId in ids -> openSource(source)
        }
    }

    private fun onTransfersChanged(items: List<TransferItem>) {
        val pending = _state.value.pending
        if (pending.isEmpty()) return
        val byId = items.associateBy { it.id }
        val stillRunning = pending.filterTo(mutableSetOf()) { id -> byId[id]?.status?.isFinished == false }
        if (stillRunning.size == pending.size) return
        val failed = pending.count { id -> byId[id]?.status is com.accord.hhtransfer.presentation.transfer.TransferStatus.Failed }
        _state.update { it.copy(pending = stillRunning) }
        if (stillRunning.isEmpty()) {
            if (failed > 0) _state.update { it.copy(error = uiText(Res.string.files_copies_failed, uiPlural(Res.plurals.count_copy, failed))) }
            refresh()
        }
    }

    // ---- Browsing

    fun selectSource(source: DataSource) {
        if (source == _state.value.source) return
        openSource(source)
    }

    private fun openSource(source: DataSource) {
        _state.update { it.copy(source = source, entries = emptyList(), checked = emptySet(), editor = null, error = null) }
        _state.update { it.copy(currentPath = it.root) }
        refresh()
    }

    fun open(entry: FileEntry) {
        if (!entry.isDirectory) return
        goTo(entry.path)
    }

    fun goTo(path: String) {
        val state = _state.value
        // Never above the root: outside it is not SmartNav's.
        if (!path.trimEnd('/').startsWith(state.root)) return
        _state.update { it.copy(currentPath = path.trimEnd('/'), checked = emptySet()) }
        refresh()
    }

    fun up() {
        val state = _state.value
        if (state.canGoUp) goTo(RemotePath.parent(state.currentPath))
    }

    fun refresh() {
        val state = _state.value
        if (state.currentPath.isEmpty() || state.phoneDisconnected) return
        val path = state.currentPath
        val source = state.source
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = list(source, path)
            if (path != _state.value.currentPath || source != _state.value.source) return@launch
            _state.update { s ->
                result.fold(
                    { entries -> s.copy(entries = entries, isLoading = false, checked = s.checked.filterTo(mutableSetOf()) { p -> entries.any { it.path == p } }) },
                    { error -> s.copy(entries = emptyList(), isLoading = false, error = error.toUiText()) },
                )
            }
        }
    }

    private suspend fun list(source: DataSource, path: String): Result<List<FileEntry>> = when (source) {
        DataSource.Desktop -> localFiles.list(path)
        is DataSource.Phone -> remote.list(source.deviceId, path).map { files ->
            files.map { FileEntry(it.name, it.path, it.isDirectory, it.sizeBytes, it.lastModifiedEpochMs) }
                .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        }
    }

    fun toggleChecked(path: String) = _state.update { it.copy(checked = if (path in it.checked) it.checked - path else it.checked + path) }

    fun checkAll() = _state.update { it.copy(checked = it.entries.map { e -> e.path }.toSet()) }

    fun clearChecked() = _state.update { it.copy(checked = emptySet()) }

    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    // ---- New folder and rename

    fun newFolder() = _state.update { it.copy(editor = FileEditor.NewFolder()) }

    fun rename(entry: FileEntry) = _state.update { it.copy(editor = FileEditor.Rename(entry)) }

    fun updateEditorName(name: String) = _state.update { state ->
        state.copy(
            editor = when (val editor = state.editor) {
                is FileEditor.NewFolder -> editor.copy(name = name)
                is FileEditor.Rename -> editor.copy(name = name)
                null -> null
            },
        )
    }

    fun closeEditor() = _state.update { it.copy(editor = null) }

    fun editorProblem(editor: FileEditor): ValidationProblem? {
        val name = editor.name.trim()
        val unchanged = editor is FileEditor.Rename && name == editor.entry.name
        return when {
            name.isEmpty() -> ValidationProblem.NameBlank
            !RemotePath.isValidName(name) -> ValidationProblem.FileNameInvalid
            unchanged -> null
            _state.value.entries.any { it.name.equals(name, ignoreCase = true) } -> ValidationProblem.FileAlreadyHere(name)
            else -> null
        }
    }

    fun saveEditor() {
        val state = _state.value
        val editor = state.editor ?: return
        if (editorProblem(editor) != null) return
        val name = editor.name.trim()
        if (editor is FileEditor.Rename && name == editor.entry.name) return closeEditor()
        work {
            val result = when (editor) {
                is FileEditor.NewFolder -> {
                    val path = RemotePath.join(state.currentPath, name)
                    when (val source = state.source) {
                        DataSource.Desktop -> localFiles.createFolder(path)
                        is DataSource.Phone -> remote.createFolder(source.deviceId, path)
                    }
                }
                is FileEditor.Rename -> when (val source = state.source) {
                    DataSource.Desktop -> localFiles.rename(editor.entry.path, name)
                    is DataSource.Phone -> remote.rename(source.deviceId, editor.entry.path, name)
                }
            }
            result
                .onSuccess { _state.update { it.copy(editor = null) } }
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
        }
    }

    // ---- Delete

    fun askDelete(entries: List<FileEntry> = _state.value.checkedEntries) {
        if (entries.isEmpty()) return
        val phone = _state.value.source is DataSource.Phone
        val database = RemotePath.join(SmartNavDatabase.REMOTE_DIRECTORY, SmartNavDatabase.FILE_NAME)
        val warning = when {
            phone && entries.any { it.path == database || it.path == SmartNavDatabase.REMOTE_DIRECTORY } ->
                uiText(Res.string.files_delete_database_warning)
            phone -> uiText(Res.string.files_delete_phone_warning)
            else -> null
        }
        _state.update { it.copy(confirmation = FileConfirmation.Delete(entries, warning)) }
    }

    private fun delete(entries: List<FileEntry>) {
        val source = _state.value.source
        work {
            var failed = 0
            for (entry in entries) {
                val result = when (source) {
                    DataSource.Desktop -> localFiles.delete(entry.path)
                    is DataSource.Phone -> remote.delete(source.deviceId, entry.path)
                }
                result.onFailure { error ->
                    failed++
                    _state.update { it.copy(error = error.toUiText()) }
                }
            }
            val deleted = entries.size - failed
            _state.update { it.copy(checked = it.checked - entries.map { e -> e.path }.toSet(), message = if (deleted > 0) uiText(Res.string.files_deleted, uiPlural(Res.plurals.count_item, deleted)) else null) }
        }
    }

    // ---- Adding from this computer

    /** Picks a file or folder on this computer and copies it into the folder being shown. */
    fun add(folder: Boolean) {
        val state = _state.value
        viewModelScope.launch {
            val picked = (if (folder) pathPicker.pickDirectory() else pathPicker.pickFile()) ?: return@launch
            val directory = state.currentPath
            when (val source = state.source) {
                DataSource.Desktop -> confirmOrRun(listOf(picked.name), directory, PendingCopy.AddToDesktop(picked.path, directory))
                is DataSource.Phone -> {
                    val requests = if (folder) {
                        workspace.readFolder(picked.path).getOrElse { error -> return@launch _state.update { it.copy(error = error.toUiText()) } }
                            .let { UploadItem.Folder(it, directory).requests(emptySet()) }
                    } else {
                        listOf(TransferRequest.SendFile(picked.path, directory, picked.name))
                    }
                    confirmOrRun(listOf(picked.name), directory, PendingCopy.AddToPhone(source.deviceId, requests))
                }
            }
        }
    }

    // ---- Copying between this computer and a phone, to the same place in the tree

    /** Sends the ticked work directory items to [deviceId], each into the same folder under SmartNavV3. */
    fun sendCheckedToPhone(deviceId: String) {
        val state = _state.value
        if (state.source != DataSource.Desktop) return
        val entries = state.checkedEntries.ifEmpty { return }
        val remoteDirectory = phoneDirectoryFor(state.relativePath)
        viewModelScope.launch {
            val requests = mutableListOf<TransferRequest>()
            for (entry in entries) {
                requests += if (entry.isDirectory) {
                    workspace.readFolder(entry.path).getOrElse { error -> return@launch _state.update { it.copy(error = error.toUiText()) } }
                        .let { UploadItem.Folder(it, remoteDirectory).requests(emptySet()) }
                } else {
                    listOf(TransferRequest.SendFile(entry.path, remoteDirectory, entry.name))
                }
            }
            val existing = remote.list(deviceId, remoteDirectory).getOrDefault(emptyList()).map { it.name }.toSet()
            val name = state.devices.firstOrNull { it.id == deviceId }?.label ?: deviceId
            confirmOrRun(
                entries.map { it.name }.filter { it in existing }, remoteDirectory,
                PendingCopy.Transfer(deviceId, requests, uiText(Res.string.files_sending, uiPlural(Res.plurals.count_item, entries.size), name)),
                checkExisting = false,
            )
        }
    }

    /** Copies the ticked phone items into the same folder of the work directory. */
    fun fetchCheckedToDesktop() {
        val state = _state.value
        val source = state.source as? DataSource.Phone ?: return
        val entries = state.checkedEntries.ifEmpty { return }
        val localDirectory = listOf(state.workDirectory.trimEnd('/'), state.relativePath).filter { it.isNotEmpty() }.joinToString("/")
        val requests = entries.map { entry ->
            if (entry.isDirectory) {
                TransferRequest.FetchDirectory(entry.path, localDirectory, entry.name)
            } else {
                TransferRequest.FetchFile(entry.path, RemotePath.join(localDirectory, entry.name), entry.name)
            }
        }
        viewModelScope.launch {
            val existing = localFiles.list(localDirectory).getOrDefault(emptyList()).map { it.name }.toSet()
            confirmOrRun(
                entries.map { it.name }.filter { it in existing }, localDirectory,
                PendingCopy.Transfer(source.deviceId, requests, uiText(Res.string.files_copying, uiPlural(Res.plurals.count_item, entries.size))),
                checkExisting = false,
            )
        }
    }

    /**
     * The phone folder that mirrors a work directory folder. The SmartNav updater reads updateApp and
     * updateOs from /sdcard, so those two go there; everything else goes under SmartNavV3.
     */
    private fun phoneDirectoryFor(relativePath: String): String {
        if (relativePath.isEmpty()) return SmartNavLayout.APP_ROOT
        val top = relativePath.substringBefore('/')
        return RemotePath.join(SmartNavLayout.remoteParentFor(top), relativePath)
    }

    private suspend fun confirmOrRun(names: List<String>, destination: String, action: PendingCopy, checkExisting: Boolean = true) {
        val clashes = if (checkExisting) names.filter { name -> _state.value.entries.any { it.name == name } } else names
        if (clashes.isEmpty()) run(action) else _state.update { it.copy(confirmation = FileConfirmation.Replace(clashes, destination, action)) }
    }

    private fun run(action: PendingCopy) {
        when (action) {
            is PendingCopy.AddToDesktop -> work {
                workspace.copyInto(action.sourcePath, action.directory)
                    .onSuccess { _state.update { it.copy(message = uiText(Res.string.files_added, action.sourcePath.substringAfterLast('/'))) } }
                    .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            }
            is PendingCopy.AddToPhone -> queue(action.deviceId, action.requests, uiText(Res.string.files_adding_to_phone))
            is PendingCopy.Transfer -> queue(action.deviceId, action.requests, action.label)
        }
    }

    private fun queue(deviceId: String, requests: List<TransferRequest>, label: UiText) {
        if (requests.isEmpty()) return
        val ids = requests.map { transfers.enqueue(deviceId, it) }
        _state.update { it.copy(pending = it.pending + ids, checked = emptySet(), message = uiText(Res.string.files_queued, label, uiPlural(Res.plurals.count_transfer, requests.size))) }
    }

    fun resolveConfirmation(confirmed: Boolean) {
        val confirmation = _state.value.confirmation ?: return
        _state.update { it.copy(confirmation = null) }
        if (!confirmed) return
        when (confirmation) {
            is FileConfirmation.Delete -> delete(confirmation.entries)
            is FileConfirmation.Replace -> run(confirmation.action)
        }
    }

    /** Runs a change, then lists the folder again. */
    private fun work(block: suspend () -> Unit) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(isWorking = false) }
                refresh()
            }
        }
    }
}

