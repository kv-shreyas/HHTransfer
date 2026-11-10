package com.accord.hhtransfer.presentation.smartnav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.PlannedFile
import com.accord.hhtransfer.domain.model.SmartNavAsset
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UploadItem
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A question the screen must answer before anything is overwritten. */
sealed interface SmartNavConfirmation {
    /** The workspace already has some base files. */
    data class ReplaceLocalFiles(val existing: List<String>) : SmartNavConfirmation

    /** Some files in an upload already exist on the target devices: device name, then remote folder, then files. */
    data class ReplaceDeviceFiles(
        val summary: String,
        val conflicts: Map<String, Map<String, List<String>>>,
    ) : SmartNavConfirmation {
        val count: Int get() = conflicts.values.sumOf { folders -> folders.values.sumOf { it.size } }
    }
}

enum class ConflictChoice { Replace, Skip, Cancel }

/** One device's storage, or why it could not be read. */
data class DeviceStorage(val deviceName: String, val report: StorageReport?, val error: String?)

data class SmartNavUiState(
    val workspacePath: String,
    /** Connected devices. Uploads and downloads go to every one in [targetDeviceIds]. */
    val devices: List<UsbDevice> = emptyList(),
    val targetDeviceIds: Set<String> = emptySet(),
    val folders: List<LocalFolder> = emptyList(),
    val selectedFolders: Set<String> = emptySet(),
    val credentials: Map<SmartNavCredential, String> = SmartNavCredential.entries.associateWith { it.defaultValue },
    val storage: Map<String, DeviceStorage> = emptyMap(),
    val isWorking: Boolean = false,
    val isCalculatingStorage: Boolean = false,
    val confirmation: SmartNavConfirmation? = null,
    /** A confirmation that something happened. */
    val message: String? = null,
    val error: String? = null,
) {
    val foldersToClone: List<LocalFolder> get() = folders.filter { it.name in selectedFolders }
    val targets: List<UsbDevice> get() = devices.filter { it.id in targetDeviceIds }
}

class SmartNavViewModel(
    initialWorkspace: String,
    private val workspace: LocalWorkspaceRepository,
    private val findConflicts: FindRemoteConflictsUseCase,
    private val calculateStorage: CalculateRemoteStorageUseCase,
    private val pathPicker: LocalPathPicker,
    private val transfers: TransferScheduler,
    connections: ConnectionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SmartNavUiState(workspacePath = initialWorkspace))
    val state: StateFlow<SmartNavUiState> = _state.asStateFlow()

    /** The upload waiting on a [SmartNavConfirmation.ReplaceDeviceFiles] answer, with each device's conflicts. */
    private var pendingUpload: Pair<List<UploadItem>, Map<String, Set<PlannedFile>>>? = null

    // Devices seen connected before, so a reconnect does not re-tick one the user unticked.
    private val knownDevices = mutableSetOf<String>()

    init {
        reloadWorkspace(selectAll = true)
        viewModelScope.launch {
            connections.devices.collect { all -> onDevicesChanged(all.filter { it.isConnected }) }
        }
    }

    // Target devices

    fun toggleTarget(deviceId: String) = _state.update {
        it.copy(targetDeviceIds = if (deviceId in it.targetDeviceIds) it.targetDeviceIds - deviceId else it.targetDeviceIds + deviceId)
    }

    fun selectAllTargets() = _state.update { it.copy(targetDeviceIds = it.devices.map { d -> d.id }.toSet()) }

    fun clearTargets() = _state.update { it.copy(targetDeviceIds = emptySet()) }

    // A phone plugged in while you provision a batch is most likely meant to be in the batch, so tick it.
    private fun onDevicesChanged(connected: List<UsbDevice>) {
        val ids = connected.map { it.id }.toSet()
        val newlySeen = ids - knownDevices
        knownDevices += ids
        _state.update {
            it.copy(
                devices = connected,
                targetDeviceIds = (it.targetDeviceIds intersect ids) + newlySeen,
                storage = it.storage.filterKeys { id -> id in ids },
            )
        }
    }

    // Workspace

    fun chooseWorkspace() {
        viewModelScope.launch {
            val picked = pathPicker.pickDirectory() ?: return@launch
            _state.update { it.copy(workspacePath = picked.path) }
            reloadWorkspace(selectAll = true)
        }
    }

    fun reloadWorkspace(selectAll: Boolean = false) {
        viewModelScope.launch {
            workspace.listFolders(_state.value.workspacePath)
                .onSuccess { folders ->
                    _state.update { current ->
                        val names = folders.map { it.name }.toSet()
                        val selected = if (selectAll) names else current.selectedFolders intersect names
                        current.copy(folders = folders.sortedBy { it.name.lowercase() }, selectedFolders = selected)
                    }
                }
                .onFailure { error -> _state.update { it.copy(folders = emptyList(), error = error.message) } }
        }
    }

    fun generateBaseStructure() {
        viewModelScope.launch {
            val existing = workspace.existing(_state.value.workspacePath, SmartNavLayout.baseFiles)
            if (existing.isEmpty()) {
                writeBaseStructure(overwrite = false)
            } else {
                _state.update { it.copy(confirmation = SmartNavConfirmation.ReplaceLocalFiles(existing)) }
            }
        }
    }

    fun toggleFolder(name: String) = _state.update {
        it.copy(selectedFolders = if (name in it.selectedFolders) it.selectedFolders - name else it.selectedFolders + name)
    }

    fun selectAllFolders() = _state.update { it.copy(selectedFolders = it.folders.map { f -> f.name }.toSet()) }

    fun clearFolderSelection() = _state.update { it.copy(selectedFolders = emptySet()) }

    fun cloneSelected() {
        val folders = _state.value.foldersToClone
        if (folders.isEmpty()) return
        val label = if (folders.size == 1) "1 folder" else "${folders.size} folders"
        upload("Cloning $label.", folders.map { UploadItem.Folder(it, SmartNavLayout.remoteParentFor(it.name)) })
    }

    // Credentials

    fun updateCredential(credential: SmartNavCredential, value: String) =
        _state.update { it.copy(credentials = it.credentials + (credential to value)) }

    fun uploadCredentials(credentials: List<SmartNavCredential> = SmartNavCredential.entries) {
        val values = _state.value.credentials
        val blank = credentials.filter { values.getValue(it).isEmpty() }
        if (blank.isNotEmpty()) {
            _state.update { it.copy(error = "Enter a value for ${blank.joinToString { c -> c.label }} before uploading.") }
            return
        }
        viewModelScope.launch {
            val items = credentials.map { credential ->
                val path = workspace.writeTemporary(credential.fileName, values.getValue(credential)).getOrElse { error ->
                    _state.update { it.copy(error = error.message) }
                    return@launch
                }
                UploadItem.Single(PlannedFile(path, SmartNavCredential.REMOTE_DIRECTORY, credential.fileName))
            }
            val label = credentials.singleOrNull()?.label ?: "${credentials.size} passwords"
            upload("Uploading $label.", items)
        }
    }

    // Assets

    fun uploadAssetFile(asset: SmartNavAsset) {
        viewModelScope.launch {
            val picked = pathPicker.pickFile() ?: return@launch
            upload("Uploading ${picked.name} to ${asset.title}.", listOf(UploadItem.Single(PlannedFile(picked.path, asset.remoteDirectory, picked.name))))
        }
    }

    fun uploadAssetFolder(asset: SmartNavAsset) {
        viewModelScope.launch {
            val picked = pathPicker.pickDirectory() ?: return@launch
            val folder = workspace.readFolder(picked.path).getOrElse { error ->
                _state.update { it.copy(error = error.message) }
                return@launch
            }
            upload("Uploading ${folder.name} to ${asset.title}.", listOf(UploadItem.Folder(folder, asset.remoteDirectory)))
        }
    }

    // Logs and storage

    /** With several devices, each one's logs go into a folder named after it, so they don't mix. */
    fun downloadLogs(log: SmartNavLog) {
        val targets = _state.value.targets
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val destination = pathPicker.pickDirectory() ?: return@launch
            targets.forEach { device ->
                val folder = if (targets.size == 1) destination.path else "${destination.path}/${safeFolderName(device.name)}"
                transfers.enqueue(device.id, TransferRequest.FetchDirectory(log.remotePath, folder, log.directoryName))
            }
            _state.update { it.copy(message = "${log.title} from ${devicesLabel(targets.size)} added to Transfers.") }
        }
    }

    fun calculateStorage() {
        val targets = _state.value.targets
        if (_state.value.isCalculatingStorage || targets.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isCalculatingStorage = true, message = null, error = null) }
            // Each device has its own USB link, so they can be read at the same time.
            val results = coroutineScope {
                targets.map { device ->
                    async {
                        val result = calculateStorage(device.id, SmartNavLayout.APP_ROOT)
                        device.id to DeviceStorage(device.name, result.getOrNull(), result.exceptionOrNull()?.message)
                    }
                }.awaitAll()
            }
            _state.update { it.copy(storage = results.toMap(), isCalculatingStorage = false) }
        }
    }

    // Confirmations

    fun resolveLocalConflict(choice: ConflictChoice) {
        _state.update { it.copy(confirmation = null) }
        when (choice) {
            ConflictChoice.Replace -> viewModelScope.launch { writeBaseStructure(overwrite = true) }
            ConflictChoice.Skip -> viewModelScope.launch { writeBaseStructure(overwrite = false) }
            ConflictChoice.Cancel -> Unit
        }
    }

    fun resolveDeviceConflict(choice: ConflictChoice) {
        val (items, conflicts) = pendingUpload ?: return
        pendingUpload = null
        _state.update { it.copy(confirmation = null) }
        when (choice) {
            ConflictChoice.Replace -> schedule(items, conflicts.mapValues { emptySet() })
            ConflictChoice.Skip -> schedule(items, conflicts)
            ConflictChoice.Cancel -> Unit
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    private suspend fun writeBaseStructure(overwrite: Boolean) {
        _state.update { it.copy(isWorking = true, message = null, error = null) }
        val result = workspace.write(_state.value.workspacePath, SmartNavLayout.baseFiles, overwrite)
        _state.update { it.copy(isWorking = false, message = result.fold({ "Base structure is ready." }, { null }), error = result.exceptionOrNull()?.message) }
        reloadWorkspace(selectAll = true)
    }

    /**
     * Checks every target device for files with the same names, asks once if any device has some,
     * then queues the upload on each device. A device that cannot be checked stops the whole upload,
     * so nothing is overwritten without asking.
     */
    private fun upload(summary: String, items: List<UploadItem>) {
        val targets = _state.value.targets
        if (_state.value.isWorking || targets.isEmpty()) return
        val files = items.flatMap { it.files }
        viewModelScope.launch {
            _state.update { it.copy(isWorking = true, message = null, error = null) }
            val results = coroutineScope {
                targets.map { device -> async { device to findConflicts(device.id, files) } }.awaitAll()
            }
            _state.update { it.copy(isWorking = false) }

            results.firstOrNull { (_, result) -> result.isFailure }?.let { (device, result) ->
                _state.update { it.copy(error = "Couldn't check ${device.name}: ${result.exceptionOrNull()?.message}") }
                return@launch
            }
            val conflicts = results.associate { (device, result) -> device.id to result.getOrThrow().toSet() }
            if (conflicts.values.all { it.isEmpty() }) {
                schedule(items, conflicts)
                return@launch
            }
            pendingUpload = items to conflicts
            val grouped = results
                .filter { (_, result) -> result.getOrThrow().isNotEmpty() }
                .associate { (device, result) -> device.name to result.getOrThrow().groupBy({ it.remoteDirectory }, { it.fileName }) }
            val fullSummary = if (targets.size == 1) summary else "$summary Sending to ${devicesLabel(targets.size)}."
            _state.update { it.copy(confirmation = SmartNavConfirmation.ReplaceDeviceFiles(fullSummary, grouped)) }
        }
    }

    /** [skip] holds, for each target device, the files to leave alone on it. */
    private fun schedule(items: List<UploadItem>, skip: Map<String, Set<PlannedFile>>) {
        var count = 0
        skip.forEach { (deviceId, skipped) ->
            items.flatMap { it.requests(skipped) }.forEach { request ->
                transfers.enqueue(deviceId, request)
                count++
            }
        }
        val devices = if (skip.size > 1) " across ${devicesLabel(skip.size)}" else ""
        val message = when (count) {
            0 -> "Nothing to upload. Every file is already there."
            1 -> "1 upload added to Transfers."
            else -> "$count uploads added to Transfers$devices."
        }
        _state.update { it.copy(message = message) }
    }

    private fun devicesLabel(count: Int) = if (count == 1) "1 device" else "$count devices"

    private fun safeFolderName(name: String) = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { "device" }
}
