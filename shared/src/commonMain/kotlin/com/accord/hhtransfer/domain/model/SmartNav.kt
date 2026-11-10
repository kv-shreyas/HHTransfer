package com.accord.hhtransfer.domain.model

/** Where the SmartNav app on the handheld expects its files. */
object SmartNavLayout {
    const val SDCARD_ROOT = "/sdcard"
    const val APP_ROOT = "/sdcard/Android/data/com.example.smartnav_v3/files/SmartNavV3"

    const val PASSWORD_DIR = "password"
    const val APP_UPDATE_DIR = "updateApp"
    const val OS_UPDATE_DIR = "updateOs"
    private const val KEEP_FILE = ".keep"

    // The SmartNav updater reads these from /sdcard, not from the app's own folder.
    private val sdcardFolders = setOf(APP_UPDATE_DIR, OS_UPDATE_DIR)

    /** The remote folder that a workspace folder named [folderName] is copied into. */
    fun remoteParentFor(folderName: String): String =
        if (folderName in sdcardFolders) SDCARD_ROOT else APP_ROOT

    /** What "Generate base structure" writes into the local workspace. */
    val baseFiles: List<WorkspaceFile> =
        SmartNavCredential.entries.map { WorkspaceFile("$PASSWORD_DIR/${it.fileName}", it.defaultValue) } +
            listOf(
                "IMEI", APP_UPDATE_DIR, OS_UPDATE_DIR, "firmwareUpgrade",
                "maps/raster", "maps/vector", "maps/icons", "database",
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

enum class SmartNavAsset(val title: String, val description: String, val remoteDirectory: String) {
    VectorMaps("Vector maps", "Vector map tiles", "${SmartNavLayout.APP_ROOT}/maps/vector"),
    RasterMaps("Raster maps", "Raster map tiles", "${SmartNavLayout.APP_ROOT}/maps/raster"),
    Firmware("Firmware upgrade", "Receiver firmware package", "${SmartNavLayout.APP_ROOT}/firmwareUpgrade"),
    OsUpdate("OS update", "Android OS update package", "${SmartNavLayout.SDCARD_ROOT}/${SmartNavLayout.OS_UPDATE_DIR}"),
    AppUpdate("App update", "SmartNav app APK", "${SmartNavLayout.SDCARD_ROOT}/${SmartNavLayout.APP_UPDATE_DIR}"),
}

enum class SmartNavLog(val title: String, val directoryName: String) {
    Dev("Dev logs", "devLogs"),
    Gnss("GNSS data logs", "gnssDataLogs"),
    ;

    val remotePath: String get() = "${SmartNavLayout.APP_ROOT}/$directoryName"
}

/** A folder on this computer, with every file below it. */
data class LocalFolder(val name: String, val path: String, val files: List<LocalFile>)

/** [relativeDirectory] is relative to the folder being uploaded, and empty for its top level. */
data class LocalFile(val relativeDirectory: String, val name: String, val path: String)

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

        override fun requests(skip: Set<PlannedFile>): List<TransferRequest> =
            if (files.none { it in skip }) {
                listOf(TransferRequest.SendDirectory(folder.path, remoteParent, folder.name))
            } else {
                files.filterNot { it in skip }.map { it.toRequest() }
            }
    }
}

data class FolderSize(val name: String, val sizeBytes: Long)

data class StorageReport(val totalBytes: Long, val folders: List<FolderSize>)
