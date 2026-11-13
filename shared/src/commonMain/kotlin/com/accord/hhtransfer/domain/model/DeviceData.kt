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
 * A text message the phone received from the satellites (NavIC message type 18), as SmartNav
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

    fun nameProblem(name: String, takenNames: Collection<String>): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Enter a name."
            trimmed.length > MAX_NAME_LENGTH -> "Use at most $MAX_NAME_LENGTH characters."
            takenNames.any { it.equals(trimmed, ignoreCase = true) } -> "$trimmed is already used."
            else -> null
        }
    }

    fun parametersProblem(p: ZoneParameters): String? = when {
        p.latitudeOrigin !in -90.0..90.0 -> "Latitude of origin must be between -90 and 90."
        p.centralMeridian !in -180.0..180.0 -> "Central meridian must be between -180 and 180."
        p.standardParallel1 !in -90.0..90.0 || p.standardParallel2 !in -90.0..90.0 -> "Standard parallels must be between -90 and 90."
        p.scalingFactor <= 0.0 -> "Scaling factor must be more than 0."
        else -> null
    }

    fun boundsProblem(b: BoundingBox): String? = when {
        b.latitudeMin !in -90.0..90.0 || b.latitudeMax !in -90.0..90.0 -> "Bounding latitudes must be between -90 and 90."
        b.longitudeMin !in -180.0..180.0 || b.longitudeMax !in -180.0..180.0 -> "Bounding longitudes must be between -180 and 180."
        b.latitudeMin >= b.latitudeMax -> "Minimum latitude must be less than maximum latitude."
        b.longitudeMin >= b.longitudeMax -> "Minimum longitude must be less than maximum longitude."
        else -> null
    }
}

/** Where a phone's data is looked at and edited from on this computer. */
sealed interface DataSource {
    /** The workspace on this computer. */
    data object Desktop : DataSource

    /** A connected phone, by device id. */
    data class Phone(val deviceId: String) : DataSource
}

/**
 * Where Device management keeps what it fetches from each phone. [cacheRoot] is temporary storage
 * outside the workspace, so nothing fetched becomes part of This Computer's data until it is saved
 * there on purpose. One folder per phone, so phones never share a copy.
 */
object DeviceDataLayout {
    fun desktopDatabase(workspacePath: String): String =
        "${workspacePath.trimEnd('/')}/${SmartNavDatabase.WORKSPACE_DIR}/${SmartNavDatabase.FILE_NAME}"

    /** The folder holding everything fetched from [deviceId]; deleted when the phone disconnects. */
    fun phoneFolder(cacheRoot: String, deviceId: String): String = "${cacheRoot.trimEnd('/')}/${safeName(deviceId)}"

    fun phoneCopy(cacheRoot: String, deviceId: String): String = "${phoneFolder(cacheRoot, deviceId)}/${SmartNavDatabase.FILE_NAME}"

    private fun safeName(deviceId: String) = deviceId.replace(Regex("[^A-Za-z0-9._-]"), "_")
}

/** A file or folder in a listing, on this computer or a phone. */
data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0,
    val lastModifiedEpochMs: Long = 0,
)
