package com.accord.hhtransfer.presentation.devicemanagement

import com.accord.hhtransfer.domain.model.BoundingBox
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.ZoneParameters
import com.accord.hhtransfer.presentation.common.UiText
import org.jetbrains.compose.resources.StringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.db_category_waypoints
import com.accord.hhtransfer.resources.db_category_routes
import com.accord.hhtransfer.resources.db_category_zones
import com.accord.hhtransfer.resources.db_category_igrs
import com.accord.hhtransfer.resources.db_category_messages

/** The kinds of data in smartnav.db, one list each. */
enum class DatabaseCategory(val title: StringResource) {
    Waypoints(Res.string.db_category_waypoints),
    Routes(Res.string.db_category_routes),
    Zones(Res.string.db_category_zones),
    IgrsZones(Res.string.db_category_igrs),
    Messages(Res.string.db_category_messages),
    ;

    /** Messages are written by SmartNav as they arrive; they can only be read and deleted. */
    val canAdd: Boolean get() = this != Messages
}

/** A device's working copy this session: when it was copied from the device, and whether it has edits not on the device yet. */
data class DeviceCopyState(val fetchedAtEpochMs: Long, val unsaved: Boolean = false)

/** The seven grid parameters as typed, kept as text until saved so half-typed numbers survive. */
data class ZoneFieldsDraft(
    val latitudeOrigin: String = "0",
    val centralMeridian: String = "0",
    val standardParallel1: String = "0",
    val standardParallel2: String = "0",
    val falseEasting: String = "0",
    val falseNorthing: String = "0",
    val scalingFactor: String = "1",
) {
    fun parse(): ZoneParameters? {
        val values = listOf(latitudeOrigin, centralMeridian, standardParallel1, standardParallel2, falseEasting, falseNorthing, scalingFactor)
            .map { it.trim().toDoubleOrNull() ?: return null }
        return ZoneParameters(values[0], values[1], values[2], values[3], values[4], values[5], values[6])
    }

    companion object {
        fun of(p: ZoneParameters) = ZoneFieldsDraft(
            p.latitudeOrigin.toString(), p.centralMeridian.toString(), p.standardParallel1.toString(), p.standardParallel2.toString(),
            p.falseEasting.toString(), p.falseNorthing.toString(), p.scalingFactor.toString(),
        )
    }
}

sealed interface RecordEditor {
    val isNew: Boolean

    data class EditWaypoint(
        val id: Long = 0,
        val name: String = "",
        val latitude: String = "",
        val longitude: String = "",
        val altitude: String = "0",
        val category: WaypointCategory = WaypointCategory.Building,
        val subCategory: String = category.subCategories.first(),
        val note: String = "",
        val isOnMap: Boolean = true,
        val timeStamp: Long = 0,
    ) : RecordEditor {
        override val isNew get() = id == 0L
    }

    /** A route's points are existing waypoints, in order. */
    data class EditRoute(
        val id: Long = 0,
        val name: String = "",
        val note: String = "",
        val waypointIds: List<Long> = emptyList(),
        val isOnMap: Boolean = true,
        val timeStamp: Long = 0,
    ) : RecordEditor {
        override val isNew get() = id == 0L
    }

    data class EditZone(val id: Long = 0, val name: String = "", val fields: ZoneFieldsDraft = ZoneFieldsDraft(), val isSelected: Boolean = false) : RecordEditor {
        override val isNew get() = id == 0L
    }

    data class EditIgrsZone(
        val id: Long = 0,
        val name: String = "",
        val fields: ZoneFieldsDraft = ZoneFieldsDraft(),
        val latitudeMin: String = "",
        val longitudeMin: String = "",
        val latitudeMax: String = "",
        val longitudeMax: String = "",
    ) : RecordEditor {
        override val isNew get() = id == 0L

        fun bounds(): BoundingBox? {
            val v = listOf(latitudeMin, longitudeMin, latitudeMax, longitudeMax).map { it.trim().toDoubleOrNull() ?: return null }
            return BoundingBox(v[0], v[1], v[2], v[3])
        }
    }
}

sealed interface DatabaseConfirmation {
    /** [detail] explains side effects, such as routes that lose a waypoint. */
    data class Delete(val category: DatabaseCategory, val ids: Set<Long>, val names: List<String>, val detail: UiText? = null) : DatabaseConfirmation
    data class SaveToDevice(val device: UsbDevice) : DatabaseConfirmation
    /** Fetching again from the device would throw away edits made to the fetched copy. */
    data class DiscardEdits(val device: UsbDevice) : DatabaseConfirmation
    /** Makes the fetched copy this computer's database; the one it replaces is kept as a backup. */
    data class SaveToComputer(val device: UsbDevice) : DatabaseConfirmation
}

data class DeviceDatabaseUiState(
    val workDirectory: String = "",
    /** Connected devices. */
    val devices: List<UsbDevice> = emptyList(),
    /** Every device seen this session by id, so a disconnected one can still be named. */
    val labels: Map<String, String> = emptyMap(),
    val source: DataSource = DataSource.Desktop,
    val dbPath: String = "",
    val data: NavigationData? = null,
    val extras: SmartNavExtras? = null,
    /** False when the source has no database to show: none in the work directory, or the device's not fetched yet. */
    val hasDatabase: Boolean = false,
    val isLoading: Boolean = false,
    /** What a long operation is doing, such as copying from the device; null when idle. */
    val busy: UiText? = null,
    val deviceCopies: Map<String, DeviceCopyState> = emptyMap(),
    val category: DatabaseCategory = DatabaseCategory.Waypoints,
    val query: String = "",
    /** Ticked rows of the current category, by id. */
    val checked: Set<Long> = emptySet(),
    val editor: RecordEditor? = null,
    val confirmation: DatabaseConfirmation? = null,
    val message: UiText? = null,
    val error: UiText? = null,
) {
    val device: UsbDevice? get() = (source as? DataSource.Device)?.let { s -> devices.firstOrNull { it.id == s.deviceId } }

    /** The chosen device is not connected: its data was cleared, and it is fetched again when it reconnects. */
    val deviceDisconnected: Boolean get() = source is DataSource.Device && device == null

    /** The chosen device's name, connected or not. */
    val deviceLabel: String? get() = (source as? DataSource.Device)?.let { labels[it.deviceId] ?: it.deviceId }
    val deviceCopy: DeviceCopyState? get() = (source as? DataSource.Device)?.let { deviceCopies[it.deviceId] }
    val isBusy: Boolean get() = busy != null

    val waypoints: List<Waypoint> get() = data?.waypoints.orEmpty()
    val routes: List<NavRoute> get() = data?.routes.orEmpty()
    val zones: List<ProjectionZone> get() = extras?.zones.orEmpty()
    val igrsZones: List<IgrsZone> get() = extras?.igrsZones.orEmpty()

    fun count(category: DatabaseCategory): Int = when (category) {
        DatabaseCategory.Waypoints -> waypoints.size
        DatabaseCategory.Routes -> routes.size
        DatabaseCategory.Zones -> zones.size
        DatabaseCategory.IgrsZones -> igrsZones.size
        DatabaseCategory.Messages -> extras?.messages?.size ?: 0
    }

    private val q: String get() = query.trim()
    val visibleWaypoints get() = waypoints.filter { it.name.contains(q, true) || it.note.orEmpty().contains(q, true) }
    val visibleRoutes get() = routes.filter { it.name.contains(q, true) || it.note.orEmpty().contains(q, true) }
    val visibleZones get() = zones.filter { it.name.contains(q, true) }
    val visibleIgrsZones get() = igrsZones.filter { it.name.contains(q, true) }
    val visibleMessages get() = extras?.messages.orEmpty().filter { it.content.contains(q, true) }

    /** The ids the current category shows, after the search. */
    val visibleIds: List<Long>
        get() = when (category) {
            DatabaseCategory.Waypoints -> visibleWaypoints.map { it.id }
            DatabaseCategory.Routes -> visibleRoutes.map { it.id }
            DatabaseCategory.Zones -> visibleZones.map { it.id }
            DatabaseCategory.IgrsZones -> visibleIgrsZones.map { it.id }
            DatabaseCategory.Messages -> visibleMessages.map { it.textId }
        }
}
