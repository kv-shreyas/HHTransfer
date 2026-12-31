package com.accord.hhtransfer.presentation.smartnav

import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.MapEntry
import com.accord.hhtransfer.domain.model.MapSet
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.groupMapEntries
import com.accord.hhtransfer.domain.model.offlineMaps
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.plus
import com.accord.hhtransfer.presentation.transfer.TransferItem
import org.jetbrains.compose.resources.StringResource

/** A question the screen must answer before anything is overwritten. */
sealed interface SmartNavConfirmation {
    /** The workspace already has some base files. */
    data class ReplaceLocalFiles(val existing: List<String>) : SmartNavConfirmation

    /** Some files in an upload already exist on the target devices: device name, then remote folder, then files. */
    data class ReplaceDeviceFiles(
        val summary: UiText,
        val conflicts: Map<String, Map<String, List<String>>>,
    ) : SmartNavConfirmation {
        val count: Int get() = conflicts.values.sumOf { folders -> folders.values.sumOf { it.size } }
    }

    /**
     * An upload ([action]: what it is called, e.g. "map upload") was asked for, but [busy] target devices
     * (by label) are already transferring. Adding it to the queue checks and queues it once their link is free.
     */
    data class TransferInProgress(val busy: List<String>, val action: StringResource) : SmartNavConfirmation
}

enum class ConflictChoice { Replace, Skip, Cancel }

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
    /** What checking each device (by id) for the clone found, this session. See [cloneCheckFor]. */
    val cloneChecks: Map<String, CloneCheck> = emptyMap(),
    /** Every base file is in the workspace. */
    val baseStructureReady: Boolean = false,
    val credentials: Map<SmartNavCredential, String> = SmartNavCredential.entries.associateWith { it.defaultValue },
    /** The passwords as this computer last wrote them to devices; the SmartNav defaults until then. */
    val writtenCredentials: Map<SmartNavCredential, String> = SmartNavCredential.entries.associateWith { it.defaultValue },
    /** When each device last had passwords written to it, by device id: only those written this session. */
    val credentialWrites: Map<String, Long> = emptyMap(),
    /** The passwords SmartNav would not accept as they are, with why. The defaults have none. */
    val credentialProblems: Map<SmartNavCredential, CredentialProblem> = emptyMap(),
    val selectedPackages: Set<SmartNavPackage> = SmartNavPackage.entries.toSet(),
    /** Empty each pushed package's own folder on the devices before pushing it; on unless switched off. */
    val clearPackagesFirst: Boolean = true,
    val selectedMapSets: Set<String> = emptySet(),
    /** Null until the maps on a device have been checked. */
    val deviceMaps: DeviceMaps? = null,
    val isCheckingMaps: Boolean = false,
    val tasks: Map<SmartNavTask, TaskState> = emptyMap(),
    /** The newest transfers of any kind, newest first. */
    val recentActivity: List<TransferItem> = emptyList(),
    val isWorking: Boolean = false,
    val confirmation: SmartNavConfirmation? = null,
    /** A confirmation that something happened. */
    val message: UiText? = null,
    val error: UiText? = null,
) {
    /**
     * The folders File transfer can clone. smartnav.db is left out: SmartNav has it open, so it is only
     * ever swapped in whole, from Waypoints & routes, never written over in place.
     */
    val cloneableFolders: List<LocalFolder> get() = folders.filterNot { it.name in SmartNavLayout.workDirectoryFolders }

    val foldersToClone: List<LocalFolder> get() = cloneableFolders.filter { it.name in selectedFolders }
    val targets: List<UsbDevice> get() = devices.filter { it.id in targetDeviceIds }

    /** [deviceId]'s clone check, while it still holds for the folders ticked now; null if it was never checked or no longer holds. */
    fun cloneCheckFor(deviceId: String): CloneCheck? =
        cloneChecks[deviceId]?.takeIf { it.folders == foldersToClone.map { f -> f.name }.toSet() }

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

    /** Passwords edited here since they were last written to devices. */
    val unwrittenCredentials: List<SmartNavCredential>
        get() = SmartNavCredential.entries.filter { credentials[it] != writtenCredentials[it] }
}
