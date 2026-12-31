package com.accord.hhtransfer.presentation.smartnav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.CredentialRules
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.MapEntry
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.PlannedFile
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UploadItem
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.usecase.ClearDeviceFolderUseCase
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.RemoveStagedFileUseCase
import com.accord.hhtransfer.domain.usecase.StageFilesUseCase
import com.accord.hhtransfer.domain.usecase.ValidateCredentialsUseCase
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.plus
import com.accord.hhtransfer.presentation.common.titleRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.toUiTextOrNull
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.count_map_set
import com.accord.hhtransfer.resources.count_package
import com.accord.hhtransfer.resources.count_password
import com.accord.hhtransfer.resources.cr_fix_first
import com.accord.hhtransfer.resources.smartnav_action_clone
import com.accord.hhtransfer.resources.smartnav_action_map_upload
import com.accord.hhtransfer.resources.smartnav_base_ready
import com.accord.hhtransfer.resources.smartnav_couldnt_check_device
import com.accord.hhtransfer.resources.smartnav_couldnt_check_maps
import com.accord.hhtransfer.resources.smartnav_drop_folders_only
import com.accord.hhtransfer.resources.smartnav_dry_run_found
import com.accord.hhtransfer.resources.smartnav_dry_run_none
import com.accord.hhtransfer.resources.smartnav_enter_value
import com.accord.hhtransfer.resources.smartnav_logs_queued
import com.accord.hhtransfer.resources.smartnav_nothing_staged
import com.accord.hhtransfer.resources.smartnav_nothing_to_upload
import com.accord.hhtransfer.resources.smartnav_queued_note
import com.accord.hhtransfer.resources.smartnav_sending_to
import com.accord.hhtransfer.resources.smartnav_staged
import com.accord.hhtransfer.resources.smartnav_summary_cloning
import com.accord.hhtransfer.resources.smartnav_summary_pushing
import com.accord.hhtransfer.resources.smartnav_summary_uploading
import com.accord.hhtransfer.resources.smartnav_summary_writing
import com.accord.hhtransfer.resources.smartnav_uploads_queued
import com.accord.hhtransfer.resources.smartnav_uploads_queued_across
import com.accord.hhtransfer.resources.up_removed
import com.accord.hhtransfer.resources.smartnav_clearing_packages
import com.accord.hhtransfer.resources.smartnav_couldnt_clear_device
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

class SmartNavViewModel(
    initialWorkspace: String,
    private val workspace: LocalWorkspaceRepository,
    private val findConflicts: FindRemoteConflictsUseCase,
    private val calculateStorage: CalculateRemoteStorageUseCase,
    private val pathPicker: LocalPathPicker,
    private val transfers: TransferScheduler,
    observeConnectedDevices: ObserveConnectedDevicesUseCase,
    private val validateCredentials: ValidateCredentialsUseCase,
    private val removeStagedFile: RemoveStagedFileUseCase,
    private val stageFiles: StageFilesUseCase,
    /** Empties a package's folder on a device before it is pushed; null leaves clearing out. */
    private val clearFolder: ClearDeviceFolderUseCase? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(SmartNavUiState(workspacePath = initialWorkspace))
    val state: StateFlow<SmartNavUiState> = _state.asStateFlow()

    /** The upload waiting on a [SmartNavConfirmation.ReplaceDeviceFiles] answer, with each device's conflicts. */
    private var pendingUpload: PendingUpload? = null

    /** The upload waiting on the "Data Transfer in Progress" choice. */
    private var queuedUpload: (() -> Unit)? = null

    private class PendingUpload(val task: SmartNavTask, val items: List<UploadItem>, val conflicts: Map<String, Set<PlannedFile>>)

    // Devices seen connected before, so a reconnect does not re-tick one the user unticked.
    private val knownDevices = mutableSetOf<String>()

    /** The transfers each task's latest run queued. An empty list means there was nothing to send. */
    private val runs = mutableMapOf<SmartNavTask, List<Long>>()

    /** The passwords the next credentials run writes, and those of the run under way with its transfers. */
    private var nextCredentialWrite: Map<SmartNavCredential, String> = emptyMap()
    private var credentialRun: CredentialRun? = null

    private class CredentialRun(val ids: Set<Long>, val values: Map<SmartNavCredential, String>, val recorded: MutableSet<String> = mutableSetOf())

    init {
        reloadWorkspace(selectAll = true)
        viewModelScope.launch {
            observeConnectedDevices().collect(::onDevicesChanged)
        }
        viewModelScope.launch {
            transfers.items.collect { items -> onTransfersChanged(items) }
        }
    }

    // Target devices

    fun toggleTarget(deviceId: String) = _state.update {
        it.copy(targetDeviceIds = if (deviceId in it.targetDeviceIds) it.targetDeviceIds - deviceId else it.targetDeviceIds + deviceId)
    }

    fun selectAllTargets() = _state.update { it.copy(targetDeviceIds = it.devices.map { d -> d.id }.toSet()) }

    fun clearTargets() = _state.update { it.copy(targetDeviceIds = emptySet()) }

    // A device plugged in while you provision a batch is most likely meant to be in the batch, so tick it.
    private fun onDevicesChanged(connected: List<UsbDevice>) {
        val ids = connected.map { it.id }.toSet()
        val newlySeen = ids - knownDevices
        knownDevices += ids
        _state.update {
            it.copy(
                devices = connected,
                targetDeviceIds = (it.targetDeviceIds intersect ids) + newlySeen,
                // A device unplugged and plugged back in may have changed meanwhile: check it again.
                cloneChecks = it.cloneChecks.filterKeys(ids::contains),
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
            val root = _state.value.workspacePath
            val ready = workspace.existing(root, SmartNavLayout.baseFiles).size == SmartNavLayout.baseFiles.size
            workspace.listFolders(root)
                .onSuccess { folders ->
                    _state.update { current ->
                        val names = folders.map { it.name }.toSet()
                        val selected = if (selectAll) names else current.selectedFolders intersect names
                        val updated = current.copy(
                            folders = folders.sortedBy { it.name.lowercase() },
                            selectedFolders = selected,
                            baseStructureReady = ready,
                        )
                        // Keep ticked map sets that still exist; new ones start unticked.
                        val setKeys = updated.mapSets.map { it.key }.toSet()
                        updated.copy(selectedMapSets = current.selectedMapSets intersect setKeys)
                    }
                }
                .onFailure { error -> _state.update { it.copy(folders = emptyList(), baseStructureReady = false, error = error.toUiText()) } }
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

    // File transfer

    fun toggleFolder(name: String) = _state.update {
        it.copy(selectedFolders = if (name in it.selectedFolders) it.selectedFolders - name else it.selectedFolders + name)
    }

    fun selectAllFolders() = _state.update { it.copy(selectedFolders = it.cloneableFolders.map { f -> f.name }.toSet()) }

    fun clearFolderSelection() = _state.update { it.copy(selectedFolders = emptySet()) }

    fun cloneSelected() = upload(SmartNavTask.Clone, cloneSummary(), cloneItems(), askIfBusy = Res.string.smartnav_action_clone)

    /** Checks the target devices for files that cloning would replace, without copying anything. */
    fun checkCloneConflicts() = upload(SmartNavTask.Clone, cloneSummary(), cloneItems(), dryRun = true)

    private fun cloneItems() = _state.value.foldersToClone.map { UploadItem.Folder(it, SmartNavLayout.remoteParentFor(it.name)) }

    private fun cloneSummary(): UiText =
        uiText(Res.string.smartnav_summary_cloning, uiPlural(Res.plurals.count_folder, _state.value.foldersToClone.size))

    // Maps

    fun toggleMapSet(key: String) = _state.update {
        it.copy(selectedMapSets = if (key in it.selectedMapSets) it.selectedMapSets - key else it.selectedMapSets + key)
    }

    /** Ticks or unticks every set in [keys] at once (select all for the sets shown). */
    fun setMapSetsSelected(keys: Collection<String>, selected: Boolean) = _state.update {
        it.copy(selectedMapSets = if (selected) it.selectedMapSets + keys else it.selectedMapSets - keys.toSet())
    }

    /** Copies a folder of tiles into the workspace as a new map set. */
    fun addMapSet(type: MapType) = stageInto("${_state.value.workspacePath}/${SmartNavLayout.MAPS_DIR}/${type.folderName}", pickFolder = true)

    /** Lists the map sets on the first target device, so the screen can show what is missing. */
    fun checkDeviceMaps() {
        val device = _state.value.targets.firstOrNull() ?: return
        if (_state.value.isCheckingMaps) return
        viewModelScope.launch {
            _state.update { it.copy(isCheckingMaps = true) }
            val found = mutableMapOf<MapType, Map<MapEntry, Long>>()
            for (type in MapType.entries) {
                calculateStorage(device.id, type.remoteDirectory)
                    .onSuccess { report ->
                        found[type] = report.folders.associate { MapEntry(it.name, isFolder = true) to it.sizeBytes } +
                            report.files.associate { MapEntry(it.name, isFolder = false) to it.sizeBytes }
                    }
                    .onFailure { error ->
                        // A maps folder that isn't on the device yet just has no sets.
                        if (error is HostError.NotConnected || error is HostError.ConnectionLost) {
                            _state.update { it.copy(isCheckingMaps = false, error = uiText(Res.string.smartnav_couldnt_check_maps, device.label, error.toUiText())) }
                            return@launch
                        }
                    }
            }
            _state.update { it.copy(isCheckingMaps = false, deviceMaps = DeviceMaps(device.label, found)) }
        }
    }

    fun uploadMapSets() {
        val chosen = _state.value.mapSets.filter { it.key in _state.value.selectedMapSets }
        if (chosen.isEmpty()) return
        // Each file goes to the same place under maps on the device as it has in the workspace.
        val mapsOnDevice = "${SmartNavLayout.APP_ROOT}/${SmartNavLayout.MAPS_DIR}"
        val items = chosen.flatMap { set ->
            set.files.map { file -> UploadItem.Single(PlannedFile(file.path, "$mapsOnDevice/${file.relativeDirectory}", file.name)) }
        }
        upload(SmartNavTask.Maps, uiText(Res.string.smartnav_summary_uploading, uiPlural(Res.plurals.count_map_set, chosen.size)), items, askIfBusy = Res.string.smartnav_action_map_upload)
    }

    // Updates

    fun togglePackage(pkg: SmartNavPackage) = _state.update {
        it.copy(selectedPackages = if (pkg in it.selectedPackages) it.selectedPackages - pkg else it.selectedPackages + pkg)
    }

    /** Copies a package file into its workspace folder, ready to push. */
    /** Takes [file] out of its staged package; the device keeps whatever it already has. */
    fun removePackageFile(file: LocalFile) {
        viewModelScope.launch {
            removeStagedFile(file.path)
                .onSuccess { _state.update { it.copy(message = uiText(Res.string.up_removed, file.name), error = null) } }
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            reloadWorkspace()
        }
    }

    /** Files dragged onto [pkg]'s row are staged in its folder, as Add does. */
    fun stageDroppedFiles(pkg: SmartNavPackage, files: List<LocalPath>) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            stageFiles(files.map { it.path }, "${_state.value.workspacePath}/${pkg.folderName}")
                .onSuccess { _state.update { it.copy(message = uiText(Res.string.smartnav_staged, files.joinToString { f -> f.name }), error = null) } }
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            reloadWorkspace()
        }
    }

    /**
     * Folders dropped on Clone to device are copied into the staging folder and ticked, as if they had
     * been put there by hand. Dropped files are refused: only folders are cloned.
     */
    fun stageDroppedFolders(items: List<LocalPath>) {
        if (items.isEmpty()) return
        val folders = items.filter { it.isDirectory }
        if (folders.isEmpty()) {
            _state.update { it.copy(error = uiText(Res.string.smartnav_drop_folders_only)) }
            return
        }
        viewModelScope.launch {
            stageFiles(folders.map { it.path }, _state.value.workspacePath)
                .onSuccess {
                    _state.update { state ->
                        state.copy(
                            selectedFolders = state.selectedFolders + folders.map { it.name },
                            message = uiText(Res.string.smartnav_staged, folders.joinToString { f -> f.name }),
                            error = null,
                        )
                    }
                }
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            reloadWorkspace()
        }
    }

    fun addPackageFile(pkg: SmartNavPackage) = stageInto("${_state.value.workspacePath}/${pkg.folderName}", pickFolder = false)

    fun setClearPackagesFirst(on: Boolean) {
        if (!_state.value.isWorking) _state.update { it.copy(clearPackagesFirst = on) }
    }

    /**
     * Pushes every ticked package that has files staged; first, when chosen, each of those packages'
     * own folder on each target device is emptied, so only what is pushed now is left there.
     */
    fun pushSelectedPackages() {
        val state = _state.value
        val packages = state.selectedPackages.filter { state.stagedFiles(it) > 0 }
        val items = packages
            .mapNotNull { pkg -> state.folders.firstOrNull { it.name == pkg.folderName } }
            .map { UploadItem.Folder(it, SmartNavLayout.remoteParentFor(it.name)) }
        if (items.isEmpty()) {
            _state.update { it.copy(error = uiText(Res.string.smartnav_nothing_staged)) }
            return
        }
        val summary = uiText(Res.string.smartnav_summary_pushing, uiPlural(Res.plurals.count_package, items.size))
        val clear = clearFolder?.takeIf { state.clearPackagesFirst }
        if (clear == null) {
            upload(SmartNavTask.Updates, summary, items)
            return
        }
        val targets = state.targets
        if (state.isWorking || targets.isEmpty()) return
        val folders = packages.map { it.remoteDirectory }
        viewModelScope.launch {
            _state.update { it.copy(isWorking = true, message = uiText(Res.string.smartnav_clearing_packages, folders.joinToString()), error = null) }
            val failures = coroutineScope {
                targets.map { device ->
                    async { folders.mapNotNull { folder -> clear(device.id, folder).exceptionOrNull()?.let { device to it } } }
                }.awaitAll().flatten()
            }
            _state.update { it.copy(isWorking = false, message = null) }
            failures.firstOrNull()?.let { (device, error) ->
                _state.update { it.copy(error = uiText(Res.string.smartnav_couldnt_clear_device, device.label, error.toUiText())) }
                return@launch
            }
            upload(SmartNavTask.Updates, summary, items)
        }
    }

    // Credentials

    /** Typing goes through SmartNav's own input filter: a character it does not allow is ignored, and at most 15 are kept. */
    fun updateCredential(credential: SmartNavCredential, value: String) {
        val accepted = CredentialRules.acceptInput(_state.value.credentials.getValue(credential), value)
        setCredentials(_state.value.credentials + (credential to accepted))
    }

    fun resetCredentials() = setCredentials(SmartNavCredential.entries.associateWith { it.defaultValue })

    /**
     * Leaving Credentials: edits not written are dropped, so the fields show again what the devices
     * were last given (the defaults until then), together with any write still under way, and the
     * page's own error goes with them.
     */
    fun discardCredentialEdits() {
        val kept = _state.value.writtenCredentials + (credentialRun?.values ?: emptyMap())
        setCredentials(kept)
        _state.update { it.copy(error = null) }
    }

    private fun setCredentials(values: Map<SmartNavCredential, String>) =
        _state.update { it.copy(credentials = values, credentialProblems = validateCredentials(values)) }

    fun resetCredential(credential: SmartNavCredential) = updateCredential(credential, credential.defaultValue)

    /** Writes only the passwords edited since the last write. */
    fun uploadChangedCredentials() = _state.value.unwrittenCredentials.takeIf { it.isNotEmpty() }?.let(::uploadCredentials)

    fun uploadCredentials(credentials: List<SmartNavCredential> = SmartNavCredential.entries) {
        val values = _state.value.credentials
        // Nothing is written that SmartNav would refuse: empty first, then the length and characters.
        val problems = validateCredentials(values, credentials)
        if (problems.isNotEmpty()) {
            val blank = problems.filterValues { it == CredentialProblem.Empty }.keys
            val names = { list: Collection<SmartNavCredential> -> UiText.Joined(list.map { c -> uiText(c.labelRes) }, ", ") }
            val error = if (blank.isNotEmpty()) uiText(Res.string.smartnav_enter_value, names(blank))
            else uiText(Res.string.cr_fix_first, names(problems.keys), CredentialRules.MIN_LENGTH, CredentialRules.MAX_LENGTH, CredentialRules.SYMBOLS.toList().joinToString(" "))
            _state.update { it.copy(error = error) }
            return
        }
        nextCredentialWrite = credentials.associateWith { values.getValue(it) }
        viewModelScope.launch {
            val items = credentials.map { credential ->
                val path = workspace.writeTemporary(credential.fileName, values.getValue(credential)).getOrElse { error ->
                    _state.update { it.copy(error = error.toUiText()) }
                    return@launch
                }
                UploadItem.Single(PlannedFile(path, SmartNavCredential.REMOTE_DIRECTORY, credential.fileName))
            }
            val label = credentials.singleOrNull()?.let { uiText(it.labelRes) } ?: uiPlural(Res.plurals.count_password, credentials.size)
            upload(SmartNavTask.Credentials, uiText(Res.string.smartnav_summary_writing, label), items)
        }
    }

    // Logs and storage

    /** With several devices, each one's logs go into a folder named after it, so they don't mix. */
    fun downloadLogs(log: SmartNavLog) {
        val targets = _state.value.targets
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val destination = pathPicker.pickDirectory() ?: return@launch
            val ids = targets.map { device ->
                val folder = if (targets.size == 1) destination.path else "${destination.path}/${safeFolderName(device.label)}"
                transfers.enqueue(device.id, TransferRequest.FetchDirectory(log.remotePath, folder, log.directoryName))
            }
            recordRun(SmartNavTask.Logs, ids)
            _state.update { it.copy(message = uiText(Res.string.smartnav_logs_queued, uiText(log.titleRes), devicesLabel(targets.size))) }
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
        val pending = pendingUpload ?: return
        pendingUpload = null
        _state.update { it.copy(confirmation = null) }
        when (choice) {
            ConflictChoice.Replace -> schedule(pending.task, pending.items, pending.conflicts.mapValues { emptySet() })
            ConflictChoice.Skip -> schedule(pending.task, pending.items, pending.conflicts)
            ConflictChoice.Cancel -> Unit
        }
    }

    /** The "Data Transfer in Progress" choice: queue the upload behind the running transfer, or drop it. */
    fun resolveTransferInProgress(addToQueue: Boolean) {
        val upload = queuedUpload ?: return
        queuedUpload = null
        _state.update { it.copy(confirmation = null) }
        if (addToQueue) upload()
    }

    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    private suspend fun writeBaseStructure(overwrite: Boolean) {
        _state.update { it.copy(isWorking = true, message = null, error = null) }
        val result = workspace.write(_state.value.workspacePath, SmartNavLayout.baseFiles, overwrite)
        _state.update { it.copy(isWorking = false, message = result.fold({ uiText(Res.string.smartnav_base_ready) }, { null }), error = result.exceptionOrNull().toUiTextOrNull()) }
        reloadWorkspace(selectAll = true)
    }

    private fun stageInto(directory: String, pickFolder: Boolean) {
        viewModelScope.launch {
            val picked = (if (pickFolder) pathPicker.pickDirectory() else pathPicker.pickFile()) ?: return@launch
            workspace.copyInto(picked.path, directory)
                .onSuccess { _state.update { it.copy(message = uiText(Res.string.smartnav_staged, picked.name), error = null) } }
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            reloadWorkspace()
        }
    }

    /**
     * Checks every target device for files with the same names, asks once if any device has some,
     * then queues the upload on each device. A device that cannot be checked stops the whole upload,
     * so nothing is overwritten without asking. A [dryRun] only reports what it found.
     */
    /**
     * With [askIfBusy] (what the upload is called, for the dialog), target devices that are already
     * transferring get the "Data Transfer in Progress" choice first.
     */
    private fun upload(
        task: SmartNavTask,
        summary: UiText,
        items: List<UploadItem>,
        dryRun: Boolean = false,
        askIfBusy: StringResource? = null,
    ) {
        val targets = _state.value.targets
        if (_state.value.isWorking || targets.isEmpty() || items.isEmpty()) return
        if (askIfBusy != null && !dryRun) {
            val busy = targets.filter { device -> transfers.items.value.any { it.deviceId == device.id && !it.status.isFinished } }
            if (busy.isNotEmpty()) {
                val labels = busy.map { it.label }
                queuedUpload = { startUpload(task, summary, items, dryRun = false, note = uiText(Res.string.smartnav_queued_note, uiText(askIfBusy), labels.joinToString())) }
                _state.update { it.copy(confirmation = SmartNavConfirmation.TransferInProgress(labels, askIfBusy)) }
                return
            }
        }
        startUpload(task, summary, items, dryRun, note = null)
    }

    private fun startUpload(task: SmartNavTask, summary: UiText, items: List<UploadItem>, dryRun: Boolean, note: UiText?) {
        val targets = _state.value.targets
        if (_state.value.isWorking || targets.isEmpty() || items.isEmpty()) return
        val files = items.flatMap { it.files }
        viewModelScope.launch {
            // Checking the devices for existing files waits its turn behind the running transfer.
            _state.update { it.copy(isWorking = true, message = note, error = null) }
            val results = coroutineScope {
                targets.map { device -> async { device to findConflicts(device.id, files) } }.awaitAll()
            }
            _state.update { it.copy(isWorking = false) }

            results.firstOrNull { (_, result) -> result.isFailure }?.let { (device, result) ->
                _state.update { it.copy(error = uiText(Res.string.smartnav_couldnt_check_device, device.label, result.exceptionOrNull()?.toUiText() ?: "")) }
                return@launch
            }
            val conflicts = results.associate { (device, result) -> device.id to result.getOrThrow().toSet() }
            val conflictCount = conflicts.values.sumOf { it.size }
            if (task == SmartNavTask.Clone) {
                val folders = items.filterIsInstance<UploadItem.Folder>().map { it.folder.name }.toSet()
                _state.update { state -> state.copy(cloneChecks = state.cloneChecks + conflicts.mapValues { (_, found) -> CloneCheck(found.size, folders) }) }
            }
            if (dryRun) {
                val found = if (conflictCount == 0) {
                    uiText(Res.string.smartnav_dry_run_none, devicesLabel(targets.size))
                } else {
                    uiPlural(Res.plurals.smartnav_dry_run_found, conflictCount, conflictCount, devicesLabel(targets.size))
                }
                _state.update { it.copy(message = found) }
                return@launch
            }
            if (conflictCount == 0) {
                schedule(task, items, conflicts)
                return@launch
            }
            pendingUpload = PendingUpload(task, items, conflicts)
            val grouped = results
                .filter { (_, result) -> result.getOrThrow().isNotEmpty() }
                .associate { (device, result) -> device.label to result.getOrThrow().groupBy({ it.remoteDirectory }, { it.fileName }) }
            val fullSummary = summary + uiText(Res.string.smartnav_sending_to, if (targets.size == 1) targets.single().label else devicesLabel(targets.size))
            _state.update { it.copy(confirmation = SmartNavConfirmation.ReplaceDeviceFiles(fullSummary, grouped)) }
        }
    }

    /** [skip] holds, for each target device, the files to leave alone on it. */
    private fun schedule(task: SmartNavTask, items: List<UploadItem>, skip: Map<String, Set<PlannedFile>>) {
        val ids = skip.flatMap { (deviceId, skipped) ->
            items.flatMap { it.requests(skipped) }.map { request -> transfers.enqueue(deviceId, request) }
        }
        recordRun(task, ids)
        // Once the clone is on its way, what the check found about those devices no longer holds.
        if (task == SmartNavTask.Clone) _state.update { state -> state.copy(cloneChecks = state.cloneChecks - skip.keys) }
        val message = when {
            ids.isEmpty() -> uiText(Res.string.smartnav_nothing_to_upload)
            skip.size > 1 -> uiPlural(Res.plurals.smartnav_uploads_queued_across, ids.size, ids.size, devicesLabel(skip.size))
            else -> uiPlural(Res.plurals.smartnav_uploads_queued, ids.size)
        }
        _state.update { it.copy(message = message) }
    }

    private fun recordRun(task: SmartNavTask, ids: List<Long>) {
        runs[task] = ids
        // Nothing queued (every file skipped) writes nothing, so it changes no password's state.
        if (task == SmartNavTask.Credentials) credentialRun = ids.takeIf { it.isNotEmpty() }?.let { CredentialRun(it.toSet(), nextCredentialWrite) }
        onTransfersChanged(transfers.items.value)
    }

    private fun onTransfersChanged(items: List<TransferItem>) {
        val byId = items.associateBy { it.id }
        val tasks = runs.mapValues { (_, ids) -> taskState(ids.mapNotNull(byId::get)) }
        _state.update { it.copy(tasks = tasks, recentActivity = items.asReversed().take(RECENT_ACTIVITY)) }
        credentialRun?.let { recordCredentialWrites(it, items.filter { item -> item.id in it.ids }) }
    }

    /**
     * Once every password file of the run has been written to a device, notes when; once that holds
     * for every device in the run, the passwords count as written.
     */
    private fun recordCredentialWrites(run: CredentialRun, items: List<TransferItem>) {
        val finished = items.groupBy { it.deviceId }.filter { (deviceId, own) ->
            deviceId !in run.recorded && own.all { it.status is TransferStatus.Completed }
        }
        finished.forEach { (deviceId, own) ->
            run.recorded += deviceId
            val at = own.mapNotNull { it.finishedAtEpochMs }.maxOrNull() ?: 0L
            _state.update { it.copy(credentialWrites = it.credentialWrites + (deviceId to at)) }
        }
        if (items.size == run.ids.size && items.all { it.status is TransferStatus.Completed }) {
            _state.update { it.copy(writtenCredentials = it.writtenCredentials + run.values) }
            credentialRun = null
        } else if (items.size == run.ids.size && items.all { it.status.isFinished }) {
            // Some failed: what did arrive is noted per device above, but the passwords are not all written.
            credentialRun = null
        }
    }

    private fun taskState(items: List<TransferItem>): TaskState {
        if (items.isEmpty()) return TaskState.Done(null)
        val finished = items.count { it.status.isFinished }
        if (finished < items.size) return TaskState.Running(finished, items.size)
        val failed = items.count { it.status is TransferStatus.Failed || it.status is TransferStatus.Cancelled }
        return if (failed > 0) TaskState.Failed(failed, items.size) else TaskState.Done(items.mapNotNull { it.finishedAtEpochMs }.maxOrNull())
    }

    private fun devicesLabel(count: Int): UiText = uiPlural(Res.plurals.count_device, count)

    private fun safeFolderName(name: String) = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { "device" }

    private companion object {
        const val RECENT_ACTIVITY = 5
    }
}
