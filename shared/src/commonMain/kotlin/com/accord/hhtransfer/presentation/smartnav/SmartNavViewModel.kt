package com.accord.hhtransfer.presentation.smartnav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MapEntry
import com.accord.hhtransfer.domain.model.MapSet
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.PlannedFile
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UploadItem
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.groupMapEntries
import com.accord.hhtransfer.domain.model.offlineMaps
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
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

    /**
     * An upload ([action]: "map upload", "clone") was asked for, but [busy] target phones (by label)
     * are already transferring. Adding it to the queue checks and queues it once their link is free.
     */
    data class TransferInProgress(val busy: List<String>, val action: String) : SmartNavConfirmation
}

enum class ConflictChoice { Replace, Skip, Cancel }

/** One device's storage, or why it could not be read. */
data class DeviceStorage(val deviceName: String, val report: StorageReport?, val error: String?)

/** The setup tasks the overview tracks. Progress is for this session, from the transfers each one queued. */
enum class SmartNavTask { Clone, Maps, Updates, Credentials, Logs }

sealed interface TaskState {
    data object NotRun : TaskState
    data class Running(val finished: Int, val total: Int) : TaskState
    /** [finishedAtEpochMs] is null when there was nothing to send, because everything was already there. */
    data class Done(val finishedAtEpochMs: Long?) : TaskState
    data class Failed(val failed: Int, val total: Int) : TaskState
}

enum class MapPresence { OnDevice, Partly, Missing }

/** What is in the maps folders of the device that was checked, with each entry's size. */
data class DeviceMaps(val deviceName: String, val entries: Map<MapType, Map<MapEntry, Long>>) {

    /** The device's map sets, grouped like the workspace's: each set's key, then its size. */
    val sets: Map<String, Long>
        get() = MapType.entries.flatMap { type ->
            val sizes = entries[type].orEmpty()
            groupMapEntries(type, sizes.keys).map { (name, parts) -> "${type.folderName}/$name" to parts.sumOf { sizes.getValue(it) } }
        }.toMap()

    /** Whether everything in a workspace set is on the device: a map without its theme is only partly there. */
    fun presence(set: MapSet): MapPresence {
        val onDevice = entries[set.type].orEmpty()
        val found = set.entries.count { it in onDevice }
        return when {
            found == 0 -> MapPresence.Missing
            found == set.entries.size -> MapPresence.OnDevice
            else -> MapPresence.Partly
        }
    }
}

data class SmartNavUiState(
    val workspacePath: String,
    /** Connected devices. Uploads and downloads go to every one in [targetDeviceIds]. */
    val devices: List<UsbDevice> = emptyList(),
    val targetDeviceIds: Set<String> = emptySet(),
    val folders: List<LocalFolder> = emptyList(),
    val selectedFolders: Set<String> = emptySet(),
    /** Every base file is in the workspace. */
    val baseStructureReady: Boolean = false,
    val credentials: Map<SmartNavCredential, String> = SmartNavCredential.entries.associateWith { it.defaultValue },
    val selectedPackages: Set<SmartNavPackage> = SmartNavPackage.entries.toSet(),
    val selectedMapSets: Set<String> = emptySet(),
    /** Null until the maps on a device have been checked. */
    val deviceMaps: DeviceMaps? = null,
    val isCheckingMaps: Boolean = false,
    val storage: Map<String, DeviceStorage> = emptyMap(),
    val tasks: Map<SmartNavTask, TaskState> = emptyMap(),
    /** The newest transfers of any kind, newest first. */
    val recentActivity: List<TransferItem> = emptyList(),
    val isWorking: Boolean = false,
    val isCalculatingStorage: Boolean = false,
    val confirmation: SmartNavConfirmation? = null,
    /** A confirmation that something happened. */
    val message: String? = null,
    val error: String? = null,
) {
    /**
     * The folders File transfer can clone. smartnav.db is left out: SmartNav has it open, so it is only
     * ever swapped in whole, from Waypoints & routes, never written over in place.
     */
    val cloneableFolders: List<LocalFolder> get() = folders.filterNot { it.name in SmartNavLayout.workDirectoryFolders }

    val foldersToClone: List<LocalFolder> get() = cloneableFolders.filter { it.name in selectedFolders }
    val targets: List<UsbDevice> get() = devices.filter { it.id in targetDeviceIds }

    /** Map sets staged in the workspace's maps/vector and maps/raster folders: maps first, then other folders. */
    val mapSets: List<MapSet>
        get() {
            val maps = folders.firstOrNull { it.name == SmartNavLayout.MAPS_DIR } ?: return emptyList()
            return MapType.entries.flatMap { type ->
                val byEntry = maps.files.mapNotNull { file -> mapEntryOf(type, file)?.let { it to file } }.groupBy({ it.first }, { it.second })
                groupMapEntries(type, byEntry.keys).map { (name, entries) -> MapSet(name, type, entries, entries.flatMap(byEntry::getValue)) }
            }.sortedWith(compareBy({ it.type }, { it.mapFile == null }, { it.name.lowercase() }))
        }

    /** The file or folder directly in maps/<type> that [file] is, or is inside. */
    private fun mapEntryOf(type: MapType, file: LocalFile): MapEntry? {
        val directory = file.relativeDirectory
        return when {
            directory == type.folderName -> MapEntry(file.name, isFolder = false)
            directory.startsWith("${type.folderName}/") -> MapEntry(directory.removePrefix("${type.folderName}/").substringBefore('/'), isFolder = true)
            else -> null
        }
    }

    /** The map files in the workspace's maps folder, for the preview. */
    val offlineMaps: List<OfflineMapFile>
        get() = folders.firstOrNull { it.name == SmartNavLayout.MAPS_DIR }?.offlineMaps().orEmpty()

    fun stagedFiles(pkg: SmartNavPackage): Int = folders.firstOrNull { it.name == pkg.folderName }?.contentFiles?.size ?: 0

    fun task(task: SmartNavTask): TaskState = tasks[task] ?: TaskState.NotRun

    val credentialsAreDefaults: Boolean
        get() = SmartNavCredential.entries.all { credentials[it] == it.defaultValue }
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
    private var pendingUpload: PendingUpload? = null

    /** The upload waiting on the "Data Transfer in Progress" choice. */
    private var queuedUpload: (() -> Unit)? = null

    private class PendingUpload(val task: SmartNavTask, val items: List<UploadItem>, val conflicts: Map<String, Set<PlannedFile>>)

    // Devices seen connected before, so a reconnect does not re-tick one the user unticked.
    private val knownDevices = mutableSetOf<String>()

    /** The transfers each task's latest run queued. An empty list means there was nothing to send. */
    private val runs = mutableMapOf<SmartNavTask, List<Long>>()

    init {
        reloadWorkspace(selectAll = true)
        viewModelScope.launch {
            connections.devices.collect { all -> onDevicesChanged(all.filter { it.isConnected }) }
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
                .onFailure { error -> _state.update { it.copy(folders = emptyList(), baseStructureReady = false, error = error.message) } }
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

    fun cloneSelected() = upload(SmartNavTask.Clone, cloneSummary(), cloneItems(), askIfBusy = "clone")

    /** Checks the target devices for files that cloning would replace, without copying anything. */
    fun checkCloneConflicts() = upload(SmartNavTask.Clone, cloneSummary(), cloneItems(), dryRun = true)

    private fun cloneItems() = _state.value.foldersToClone.map { UploadItem.Folder(it, SmartNavLayout.remoteParentFor(it.name)) }

    private fun cloneSummary(): String {
        val count = _state.value.foldersToClone.size
        return "Cloning ${if (count == 1) "1 folder" else "$count folders"}."
    }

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
                            _state.update { it.copy(isCheckingMaps = false, error = "Couldn't check maps on ${device.label}: ${error.message}") }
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
        upload(SmartNavTask.Maps, "Uploading ${if (chosen.size == 1) "1 map set" else "${chosen.size} map sets"}.", items, askIfBusy = "map upload")
    }

    // Updates

    fun togglePackage(pkg: SmartNavPackage) = _state.update {
        it.copy(selectedPackages = if (pkg in it.selectedPackages) it.selectedPackages - pkg else it.selectedPackages + pkg)
    }

    /** Copies a package file into its workspace folder, ready to push. */
    fun addPackageFile(pkg: SmartNavPackage) = stageInto("${_state.value.workspacePath}/${pkg.folderName}", pickFolder = false)

    /** Pushes every ticked package that has files staged. */
    fun pushSelectedPackages() {
        val state = _state.value
        val items = state.selectedPackages
            .filter { state.stagedFiles(it) > 0 }
            .mapNotNull { pkg -> state.folders.firstOrNull { it.name == pkg.folderName } }
            .map { UploadItem.Folder(it, SmartNavLayout.remoteParentFor(it.name)) }
        if (items.isEmpty()) {
            _state.update { it.copy(error = "None of the ticked packages has files staged. Add a package file first.") }
            return
        }
        upload(SmartNavTask.Updates, "Pushing ${if (items.size == 1) "1 package" else "${items.size} packages"}.", items)
    }

    // Credentials

    fun updateCredential(credential: SmartNavCredential, value: String) =
        _state.update { it.copy(credentials = it.credentials + (credential to value)) }

    fun resetCredentials() = _state.update { it.copy(credentials = SmartNavCredential.entries.associateWith { c -> c.defaultValue }) }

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
            upload(SmartNavTask.Credentials, "Writing $label.", items)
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
                        device.id to DeviceStorage(device.label, result.getOrNull(), result.exceptionOrNull()?.message)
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
        _state.update { it.copy(isWorking = false, message = result.fold({ "Base structure is ready." }, { null }), error = result.exceptionOrNull()?.message) }
        reloadWorkspace(selectAll = true)
    }

    private fun stageInto(directory: String, pickFolder: Boolean) {
        viewModelScope.launch {
            val picked = (if (pickFolder) pathPicker.pickDirectory() else pathPicker.pickFile()) ?: return@launch
            workspace.copyInto(picked.path, directory)
                .onSuccess { _state.update { it.copy(message = "${picked.name} staged in the workspace.", error = null) } }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
            reloadWorkspace()
        }
    }

    /**
     * Checks every target device for files with the same names, asks once if any device has some,
     * then queues the upload on each device. A device that cannot be checked stops the whole upload,
     * so nothing is overwritten without asking. A [dryRun] only reports what it found.
     */
    /**
     * With [askIfBusy] (what the upload is called, for the dialog), target phones that are already
     * transferring get the "Data Transfer in Progress" choice first.
     */
    private fun upload(
        task: SmartNavTask,
        summary: String,
        items: List<UploadItem>,
        dryRun: Boolean = false,
        askIfBusy: String? = null,
    ) {
        val targets = _state.value.targets
        if (_state.value.isWorking || targets.isEmpty() || items.isEmpty()) return
        if (askIfBusy != null && !dryRun) {
            val busy = targets.filter { device -> transfers.items.value.any { it.deviceId == device.id && !it.status.isFinished } }
            if (busy.isNotEmpty()) {
                val labels = busy.map { it.label }
                queuedUpload = { startUpload(task, summary, items, dryRun = false, note = "Queued: the $askIfBusy starts on ${labels.joinToString()} once the current transfer finishes.") }
                _state.update { it.copy(confirmation = SmartNavConfirmation.TransferInProgress(labels, askIfBusy)) }
                return
            }
        }
        startUpload(task, summary, items, dryRun, note = null)
    }

    private fun startUpload(task: SmartNavTask, summary: String, items: List<UploadItem>, dryRun: Boolean, note: String?) {
        val targets = _state.value.targets
        if (_state.value.isWorking || targets.isEmpty() || items.isEmpty()) return
        val files = items.flatMap { it.files }
        viewModelScope.launch {
            // Checking the phones for existing files waits its turn behind the running transfer.
            _state.update { it.copy(isWorking = true, message = note, error = null) }
            val results = coroutineScope {
                targets.map { device -> async { device to findConflicts(device.id, files) } }.awaitAll()
            }
            _state.update { it.copy(isWorking = false) }

            results.firstOrNull { (_, result) -> result.isFailure }?.let { (device, result) ->
                _state.update { it.copy(error = "Couldn't check ${device.label}: ${result.exceptionOrNull()?.message}") }
                return@launch
            }
            val conflicts = results.associate { (device, result) -> device.id to result.getOrThrow().toSet() }
            val conflictCount = conflicts.values.sumOf { it.size }
            if (dryRun) {
                val found = when (conflictCount) {
                    0 -> "Nothing on ${devicesLabel(targets.size)} would be replaced."
                    1 -> "1 file already exists on ${devicesLabel(targets.size)}. You'll be asked before it is replaced."
                    else -> "$conflictCount files already exist on ${devicesLabel(targets.size)}. You'll be asked before they are replaced."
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
            val fullSummary = if (targets.size == 1) "$summary Sending to ${targets.single().label}." else "$summary Sending to ${devicesLabel(targets.size)}."
            _state.update { it.copy(confirmation = SmartNavConfirmation.ReplaceDeviceFiles(fullSummary, grouped)) }
        }
    }

    /** [skip] holds, for each target device, the files to leave alone on it. */
    private fun schedule(task: SmartNavTask, items: List<UploadItem>, skip: Map<String, Set<PlannedFile>>) {
        val ids = skip.flatMap { (deviceId, skipped) ->
            items.flatMap { it.requests(skipped) }.map { request -> transfers.enqueue(deviceId, request) }
        }
        recordRun(task, ids)
        val devices = if (skip.size > 1) " across ${devicesLabel(skip.size)}" else ""
        val message = when (ids.size) {
            0 -> "Nothing to upload. Every file is already there."
            1 -> "1 upload added to Transfers."
            else -> "${ids.size} uploads added to Transfers$devices."
        }
        _state.update { it.copy(message = message) }
    }

    private fun recordRun(task: SmartNavTask, ids: List<Long>) {
        runs[task] = ids
        onTransfersChanged(transfers.items.value)
    }

    private fun onTransfersChanged(items: List<TransferItem>) {
        val byId = items.associateBy { it.id }
        val tasks = runs.mapValues { (_, ids) -> taskState(ids.mapNotNull(byId::get)) }
        _state.update { it.copy(tasks = tasks, recentActivity = items.asReversed().take(RECENT_ACTIVITY)) }
    }

    private fun taskState(items: List<TransferItem>): TaskState {
        if (items.isEmpty()) return TaskState.Done(null)
        val finished = items.count { it.status.isFinished }
        if (finished < items.size) return TaskState.Running(finished, items.size)
        val failed = items.count { it.status is TransferStatus.Failed || it.status is TransferStatus.Cancelled }
        return if (failed > 0) TaskState.Failed(failed, items.size) else TaskState.Done(items.mapNotNull { it.finishedAtEpochMs }.maxOrNull())
    }

    private fun devicesLabel(count: Int) = if (count == 1) "1 device" else "$count devices"

    private fun safeFolderName(name: String) = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { "device" }

    private companion object {
        const val RECENT_ACTIVITY = 5
    }
}
