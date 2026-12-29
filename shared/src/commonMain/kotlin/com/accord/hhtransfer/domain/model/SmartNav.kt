package com.accord.hhtransfer.domain.model

/**
 * Where the SmartNav app on the handheld expects its files, and the staging folder that mirrors them
 * for Clone. The staging folder holds only what is sent to the devices; this computer's own data (the
 * database, fetched tracks) lives in the work directory instead.
 */
object SmartNavLayout {
    const val SDCARD_ROOT = "/sdcard"
    /** SmartNav's own folder on the device, the last part of [APP_ROOT]. */
    const val APP_DIR_NAME = "SmartNavV3"
    const val APP_ROOT = "/sdcard/Android/data/com.example.smartnav_v3/files/$APP_DIR_NAME"

    const val PASSWORD_DIR = "password"
    const val APP_UPDATE_DIR = "updateApp"
    const val OS_UPDATE_DIR = "updateOs"
    const val FIRMWARE_DIR = "firmwareUpgrade"
    const val MAPS_DIR = "maps"

    /** Empty marker file that keeps a generated folder from being empty. Never counts as content. */
    const val KEEP_FILE = ".keep"

    // The SmartNav updater reads these from /sdcard, not from the app's own folder.
    private val sdcardFolders = setOf(APP_UPDATE_DIR, OS_UPDATE_DIR)

    /** The remote folder that a workspace folder named [folderName] is copied into. */
    fun remoteParentFor(folderName: String): String =
        if (folderName in sdcardFolders) SDCARD_ROOT else APP_ROOT

    /**
     * Folders that belong to the work directory, not the staging folder. If an older version left
     * them in staging, Clone never sends them.
     */
    val workDirectoryFolders: Set<String> = setOf("tracks")

    /** What "Generate base structure" writes into the staging folder. */
    val baseFiles: List<WorkspaceFile> =
        SmartNavCredential.entries.map { WorkspaceFile("$PASSWORD_DIR/${it.fileName}", it.defaultValue) } +
            listOf(
                "IMEI", APP_UPDATE_DIR, OS_UPDATE_DIR, FIRMWARE_DIR,
                "$MAPS_DIR/raster", "$MAPS_DIR/vector", "$MAPS_DIR/icons",
            ).map { WorkspaceFile("$it/$KEEP_FILE", "") }
}

data class WorkspaceFile(val relativePath: String, val contents: String)

/** The UI names each one (see `presentation.common.labelRes`). */
enum class SmartNavCredential(val fileName: String, val defaultValue: String) {
    Password("password.txt", "123456"),
    Maintenance("maintenancepassword.txt", "Handheld_123"),
    Kmm("kmmpassword.txt", "kmm@123"),
    SecurityId("securityidpassword.txt", "sec@123"),
    ;

    companion object {
        const val REMOTE_DIRECTORY = "${SmartNavLayout.APP_ROOT}/${SmartNavLayout.PASSWORD_DIR}"
    }
}

/** The UI names each one (see `presentation.common.titleRes`). */
enum class SmartNavLog(val directoryName: String) {
    Dev("devLogs"),
    Gnss("gnssDataLogs"),
    ;

    val remotePath: String get() = "${SmartNavLayout.APP_ROOT}/$directoryName"
}

/** A folder on this computer, with every file below it. */
data class LocalFolder(val name: String, val path: String, val files: List<LocalFile>) {
    /** Files other than [SmartNavLayout.KEEP_FILE] markers. */
    val contentFiles: List<LocalFile> get() = files.filter { it.name != SmartNavLayout.KEEP_FILE }
    val sizeBytes: Long get() = files.sumOf { it.sizeBytes }

    /** The folders directly inside this one, by name (A to Z), with how many files each holds at any depth. */
    val subfolders: Map<String, Int>
        get() = contentFiles.filter { it.relativeDirectory.isNotEmpty() }
            .groupingBy { it.relativeDirectory.substringBefore('/') }
            .eachCount()
            .entries.sortedBy { it.key.lowercase() }
            .associate { it.key to it.value }
}

/** [relativeDirectory] is relative to the folder being uploaded, and empty for its top level. */
data class LocalFile(val relativeDirectory: String, val name: String, val path: String, val sizeBytes: Long = 0)

/** An update package staged in its own workspace folder. */
enum class SmartNavPackage(val folderName: String) {
    App(SmartNavLayout.APP_UPDATE_DIR),
    Os(SmartNavLayout.OS_UPDATE_DIR),
    Firmware(SmartNavLayout.FIRMWARE_DIR),
    ;

    val remoteDirectory: String get() = "${SmartNavLayout.remoteParentFor(folderName)}/$folderName"
}

/** [extension] is the map file SmartNav opens: Mapsforge `.map` files or MBTiles `.mbtiles` files. */
enum class MapType(val folderName: String, val extension: String) {
    Vector("vector", FileExtensions.VECTOR_MAP_SUFFIX),
    Raster("raster", FileExtensions.RASTER_MAP_SUFFIX),
    ;

    val remoteDirectory: String get() = "${SmartNavLayout.APP_ROOT}/${SmartNavLayout.MAPS_DIR}/$folderName"

    fun isMapFile(name: String) = name.length > extension.length && name.endsWith(extension, ignoreCase = true)
}

/** One file or folder directly inside maps/vector or maps/raster. */
data class MapEntry(val name: String, val isFolder: Boolean)

/**
 * A map as SmartNav keeps it: a map file together with the files and folders named after it
 * (India_latest.map with India_latest.xml, India_latest.sqlite and India_latest-gh/; Delhi.mbtiles
 * with Delhi.json), or a folder that belongs to no map file, such as a folder of tiles or theme symbols.
 * [files] are the workspace files in it, with paths relative to the maps folder.
 */
data class MapSet(val name: String, val type: MapType, val entries: List<MapEntry>, val files: List<LocalFile> = emptyList()) {
    val key: String get() = "${type.folderName}/$name"

    /** The map file, or null for a folder that belongs to no map. */
    val mapFile: String? get() = entries.firstOrNull { !it.isFolder && type.isMapFile(it.name) }?.name

    val fileCount: Int get() = files.count { it.name != SmartNavLayout.KEEP_FILE }
    val sizeBytes: Long get() = files.sumOf { it.sizeBytes }
}

/**
 * Groups what is in a maps/vector or maps/raster folder into map sets. An entry named after a map
 * file (the same name, or that name followed by `.`, `-` or `_`) joins that map; anything else is a
 * set of its own. The workspace and the device are grouped the same way, so they can be compared.
 */
fun groupMapEntries(type: MapType, entries: Collection<MapEntry>): Map<String, List<MapEntry>> {
    val visible = entries.filterNot { !it.isFolder && it.name == SmartNavLayout.KEEP_FILE }
    // Longest first, so India_latest_v2.xml joins India_latest_v2.map rather than India_latest.map.
    val maps = visible.filter { !it.isFolder && type.isMapFile(it.name) }
        .map { it.name.dropLast(type.extension.length) }
        .sortedByDescending { it.length }
    val groups = linkedMapOf<String, MutableList<MapEntry>>()
    for (entry in visible.sortedBy { it.name.lowercase() }) {
        val map = maps.firstOrNull { base -> entry.name == base || (entry.name.startsWith(base) && entry.name[base.length] in ".-_") }
        groups.getOrPut(map ?: entry.name) { mutableListOf() } += entry
    }
    return groups
}

/** One file that an upload will write on the device. */
data class PlannedFile(val localPath: String, val remoteDirectory: String, val fileName: String) {
    fun toRequest() = TransferRequest.SendFile(localPath, remoteDirectory, fileName)
}

/**
 * Something to upload. Conflicts are checked per file, but a folder with nothing to skip is still sent
 * as one zipped directory, which is much faster than file by file.
 */
sealed interface UploadItem {
    val files: List<PlannedFile>
    fun requests(skip: Set<PlannedFile>): List<TransferRequest>

    data class Single(val file: PlannedFile) : UploadItem {
        override val files get() = listOf(file)
        override fun requests(skip: Set<PlannedFile>) = if (file in skip) emptyList() else listOf(file.toRequest())
    }

    data class Folder(val folder: LocalFolder, val remoteParent: String) : UploadItem {
        override val files: List<PlannedFile> = folder.files.map { file ->
            val base = RemotePath.join(remoteParent, folder.name)
            val directory = if (file.relativeDirectory.isEmpty()) base else RemotePath.join(base, file.relativeDirectory)
            PlannedFile(file.path, directory, file.name)
        }

        /**
         * One upload per file. Sending the folder as a single zip stream gives no size or progress on
         * either side, makes the device store the whole zip before unpacking (twice the space for maps),
         * and leaves the SDK stuck if the device stops answering part way through.
         * Only an empty folder is sent whole, so that it still gets created.
         */
        override fun requests(skip: Set<PlannedFile>): List<TransferRequest> =
            if (files.isEmpty()) {
                listOf(TransferRequest.SendDirectory(folder.path, remoteParent, folder.name))
            } else {
                files.filterNot { it in skip }.map { it.toRequest() }
            }
    }
}

data class FolderSize(val name: String, val sizeBytes: Long)

/** [files] are the files directly in the folder that was measured, outside any subfolder. */
data class StorageReport(val totalBytes: Long, val folders: List<FolderSize>, val files: List<FolderSize> = emptyList())
