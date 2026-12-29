package com.accord.hhtransfer.domain.model

/**
 * The Lambert Conformal Conic parameters SmartNav stores for a user-defined grid zone. Angles are
 * decimal degrees; false easting and northing are metres.
 */
data class ZoneParameters(
    val latitudeOrigin: Double = 0.0,
    val centralMeridian: Double = 0.0,
    val standardParallel1: Double = 0.0,
    val standardParallel2: Double = 0.0,
    val falseEasting: Double = 0.0,
    val falseNorthing: Double = 0.0,
    val scalingFactor: Double = 1.0,
)

/** A row of SmartNav's UserDefinedZone table. [isSelected] marks the zone SmartNav uses. [id] is 0 until saved. */
data class ProjectionZone(
    val id: Long = 0,
    val name: String,
    val parameters: ZoneParameters,
    val isSelected: Boolean = false,
)

/** The area an IGRS zone covers, in decimal degrees. */
data class BoundingBox(val latitudeMin: Double, val longitudeMin: Double, val latitudeMax: Double, val longitudeMax: Double)

/** A row of SmartNav's UserDefinedIGRSZone table. [id] is 0 until saved. */
data class IgrsZone(
    val id: Long = 0,
    val name: String,
    val parameters: ZoneParameters,
    val bounds: BoundingBox,
)

/**
 * A text message the device received from the satellites (NavIC message type 18), as SmartNav
 * assembles it block by block. SmartNav writes these; the desktop only reads and deletes them.
 */
data class Type18Message(
    val textId: Long,
    val content: String,
    val receivedAtEpochMs: Long,
    val svid: Int,
    val receivedBlocks: Int,
    val totalBlocks: Int,
) {
    val isComplete: Boolean get() = receivedBlocks >= totalBlocks
}

/** Everything in a smartnav.db besides waypoints and routes. */
data class SmartNavExtras(
    val zones: List<ProjectionZone> = emptyList(),
    val igrsZones: List<IgrsZone> = emptyList(),
    val messages: List<Type18Message> = emptyList(),
)

/** Checks for zones, so the desktop only saves what SmartNav could use. */
object ZoneRules {
    const val MAX_NAME_LENGTH = 30

    fun nameProblem(name: String, takenNames: Collection<String>): ValidationProblem? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationProblem.NameBlank
            trimmed.length > MAX_NAME_LENGTH -> ValidationProblem.NameTooLong(MAX_NAME_LENGTH)
            takenNames.any { it.equals(trimmed, ignoreCase = true) } -> ValidationProblem.NameTaken(trimmed)
            else -> null
        }
    }

    fun parametersProblem(p: ZoneParameters): ValidationProblem? = when {
        p.latitudeOrigin !in -90.0..90.0 -> ValidationProblem.ZoneOriginLatitude
        p.centralMeridian !in -180.0..180.0 -> ValidationProblem.ZoneCentralMeridian
        p.standardParallel1 !in -90.0..90.0 || p.standardParallel2 !in -90.0..90.0 -> ValidationProblem.ZoneStandardParallels
        p.scalingFactor <= 0.0 -> ValidationProblem.ZoneScalingFactor
        else -> null
    }

    fun boundsProblem(b: BoundingBox): ValidationProblem? = when {
        b.latitudeMin !in -90.0..90.0 || b.latitudeMax !in -90.0..90.0 -> ValidationProblem.ZoneBoundsLatitude
        b.longitudeMin !in -180.0..180.0 || b.longitudeMax !in -180.0..180.0 -> ValidationProblem.ZoneBoundsLongitude
        b.latitudeMin >= b.latitudeMax -> ValidationProblem.ZoneLatitudeOrder
        b.longitudeMin >= b.longitudeMax -> ValidationProblem.ZoneLongitudeOrder
        else -> null
    }
}

/** Where a device's data is looked at and edited from on this computer. */
sealed interface DataSource {
    /** The workspace on this computer. */
    data object Desktop : DataSource

    /** A connected device, by device id. */
    data class Device(val deviceId: String) : DataSource
}

/**
 * Where Device management keeps what it fetches from each device. [cacheRoot] is temporary storage
 * outside the workspace, so nothing fetched becomes part of This Computer's data until it is saved
 * there on purpose. One folder per device, so devices never share a copy.
 */
object DeviceDataLayout {
    fun desktopDatabase(workspacePath: String): String =
        "${workspacePath.trimEnd('/')}/${SmartNavDatabase.WORKSPACE_DIR}/${SmartNavDatabase.FILE_NAME}"

    /** The folder holding everything fetched from [deviceId]; deleted when the device disconnects. */
    fun deviceFolder(cacheRoot: String, deviceId: String): String = "${cacheRoot.trimEnd('/')}/${safeName(deviceId)}"

    fun deviceCopy(cacheRoot: String, deviceId: String): String = "${deviceFolder(cacheRoot, deviceId)}/${SmartNavDatabase.FILE_NAME}"

    private fun safeName(deviceId: String) = deviceId.replace(Regex("[^A-Za-z0-9._-]"), "_")
}

/** A file or folder in a listing, on this computer or a device. */
data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0,
    val lastModifiedEpochMs: Long = 0,
)
