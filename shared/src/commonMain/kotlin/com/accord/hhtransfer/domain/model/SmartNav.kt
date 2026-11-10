package com.accord.hhtransfer.domain.model

/** Where the SmartNav app on the handheld expects its files. */
object SmartNavLayout {
    const val SDCARD_ROOT = "/sdcard"
    const val APP_ROOT = "/sdcard/Android/data/com.example.smartnav_v3/files/SmartNavV3"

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

    /** What "Generate base structure" writes into the local workspace. */
    val baseFiles: List<WorkspaceFile> =
        SmartNavCredential.entries.map { WorkspaceFile("$PASSWORD_DIR/${it.fileName}", it.defaultValue) } +
            listOf(
                "IMEI", APP_UPDATE_DIR, OS_UPDATE_DIR, FIRMWARE_DIR,
                "$MAPS_DIR/raster", "$MAPS_DIR/vector", "$MAPS_DIR/icons", "database",
            ).map { WorkspaceFile("$it/$KEEP_FILE", "") }
}

data class WorkspaceFile(val relativePath: String, val contents: String)

enum class SmartNavCredential(val label: String, val fileName: String, val defaultValue: String) {
    Password("Password", "password.txt", "123456"),
    Maintenance("Maintenance password", "maintenancepassword.txt", "Handheld_123"),
    Kmm("KMM password", "kmmpassword.txt", "kmm@123"),
    SecurityId("Security ID password", "securityidpassword.txt", "sec@123"),
    ;

    companion object {
        const val REMOTE_DIRECTORY = "${SmartNavLayout.APP_ROOT}/${SmartNavLayout.PASSWORD_DIR}"
    }
}

enum class SmartNavLog(val title: String, val directoryName: String) {
    Dev("Dev logs", "devLogs"),
    Gnss("GNSS data logs", "gnssDataLogs"),
    ;

    val remotePath: String get() = "${SmartNavLayout.APP_ROOT}/$directoryName"
}

/** A folder on this computer, with every file below it. */
data class LocalFolder(val name: String, val path: String, val files: List<LocalFile>) {
    /** Files other than [SmartNavLayout.KEEP_FILE] markers. */
    val contentFiles: List<LocalFile> get() = files.filter { it.name != SmartNavLayout.KEEP_FILE }
    val sizeBytes: Long get() = files.sumOf { it.sizeBytes }
}

/** [relativeDirectory] is relative to the folder being uploaded, and empty for its top level. */
data class LocalFile(val relativeDirectory: String, val name: String, val path: String, val sizeBytes: Long = 0)

/** An update package staged in its own workspace folder. */
enum class SmartNavPackage(val title: String, val description: String, val folderName: String) {
    App("SmartNav app", "Application package (APK) for the handheld.", SmartNavLayout.APP_UPDATE_DIR),
    Os("Android OS", "Operating system update package.", SmartNavLayout.OS_UPDATE_DIR),
    Firmware("Receiver firmware", "Firmware for the GNSS receiver module.", SmartNavLayout.FIRMWARE_DIR),
    ;

    val remoteDirectory: String get() = "${SmartNavLayout.remoteParentFor(folderName)}/$folderName"
}

enum class MapType(val title: String, val folderName: String) {
    Vector("Vector", "vector"),
    Raster("Raster", "raster"),
    ;

    val remoteDirectory: String get() = "${SmartNavLayout.APP_ROOT}/${SmartNavLayout.MAPS_DIR}/$folderName"
}

/** A map tile set: one folder under maps/vector or maps/raster in the workspace. */
data class MapSet(val name: String, val type: MapType, val fileCount: Int, val sizeBytes: Long) {
    val key: String get() = "${type.folderName}/$name"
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
         * either side, makes the phone store the whole zip before unpacking (twice the space for maps),
         * and leaves the SDK stuck if the phone stops answering part way through.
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

data class StorageReport(val totalBytes: Long, val folders: List<FolderSize>)
