package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.BoundingBox
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.ZoneParameters
import com.accord.hhtransfer.domain.model.ZoneRules
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository
import com.accord.hhtransfer.domain.usecase.FetchDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.SaveDeviceDatabaseUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The kinds of data in smartnav.db, one list each. */
enum class DatabaseCategory(val title: String) {
    Waypoints("Waypoints"),
    Routes("Routes"),
    Zones("Grid zones"),
    IgrsZones("IGRS zones"),
    Messages("Messages"),
    ;

    /** Messages are written by SmartNav as they arrive; they can only be read and deleted. */
    val canAdd: Boolean get() = this != Messages
}

/** A phone's working copy this session: when it was copied from the phone, and whether it has edits not on the phone yet. */
data class PhoneCopyState(val fetchedAtEpochMs: Long, val unsaved: Boolean = false)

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
    data class Delete(val category: DatabaseCategory, val ids: Set<Long>, val names: List<String>, val detail: String? = null) : DatabaseConfirmation
    data class SaveToPhone(val device: UsbDevice) : DatabaseConfirmation
    /** Fetching again from the phone would throw away edits made to the fetched copy. */
    data class DiscardEdits(val device: UsbDevice) : DatabaseConfirmation
    /** Makes the fetched copy the workspace's database; the one it replaces is kept as a backup. */
    data class SaveToComputer(val device: UsbDevice) : DatabaseConfirmation
}

data class DeviceDatabaseUiState(
    val workspacePath: String = "",
    /** Connected phones. */
    val devices: List<UsbDevice> = emptyList(),
    /** Every phone seen this session by id, so a disconnected one can still be named. */
    val labels: Map<String, String> = emptyMap(),
    val source: DataSource = DataSource.Desktop,
    val dbPath: String = "",
    val data: NavigationData? = null,
    val extras: SmartNavExtras? = null,
    /** False when the source has no database to show: none in the workspace, or the phone's not copied yet. */
    val hasDatabase: Boolean = false,
    val isLoading: Boolean = false,
    /** What a long operation is doing, such as copying from the phone; null when idle. */
    val busy: String? = null,
    val phoneCopies: Map<String, PhoneCopyState> = emptyMap(),
    val category: DatabaseCategory = DatabaseCategory.Waypoints,
    val query: String = "",
    /** Ticked rows of the current category, by id. */
    val checked: Set<Long> = emptySet(),
    val editor: RecordEditor? = null,
    val confirmation: DatabaseConfirmation? = null,
    val message: String? = null,
    val error: String? = null,
) {
    val phone: UsbDevice? get() = (source as? DataSource.Phone)?.let { s -> devices.firstOrNull { it.id == s.deviceId } }

    /** The chosen phone is not connected: its data was cleared, and it is fetched again when it reconnects. */
    val phoneDisconnected: Boolean get() = source is DataSource.Phone && phone == null

    /** The chosen phone's name, connected or not. */
    val phoneLabel: String? get() = (source as? DataSource.Phone)?.let { labels[it.deviceId] ?: it.deviceId }
    val phoneCopy: PhoneCopyState? get() = (source as? DataSource.Phone)?.let { phoneCopies[it.deviceId] }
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

/**
 * Device management's database half: everything in smartnav.db, on this computer or on a phone.
 *
 * The desktop source edits the workspace's master database directly. A phone can't be edited in
 * place, so its database is fetched into temporary storage ([cacheRoot], outside the workspace);
 * edits go into that copy and are put back on the phone with Save to phone, using the same safe
 * swap as a push. Nothing fetched reaches This Computer's data unless Save to this computer is used.
 *
 * A phone's fetched data only lives while it is connected: unplugging it clears it, and it is
 * fetched afresh as soon as the phone is chosen or comes back.
 */
class DeviceDatabaseViewModel(
    private val navigation: NavigationDataRepository,
    private val extras: SmartNavExtrasRepository,
    private val fetch: FetchDeviceDatabaseUseCase,
    private val save: SaveDeviceDatabaseUseCase,
    private val localFiles: LocalFileRepository,
    connections: ConnectionRepository,
    private val cacheRoot: String,
    private val now: () -> Long = { 0L },
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceDatabaseUiState())
    val state: StateFlow<DeviceDatabaseUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Whatever an earlier run fetched is stale: start with nothing.
            localFiles.delete(cacheRoot)
            connections.devices.collect { all -> onDevicesChanged(all.filter { it.isConnected }) }
        }
    }

    fun setWorkspace(path: String) {
        if (path == _state.value.workspacePath) return
        _state.update { it.copy(workspacePath = path) }
        if (_state.value.source == DataSource.Desktop) openSource(DataSource.Desktop)
    }

    private fun onDevicesChanged(connected: List<UsbDevice>) {
        val before = _state.value
        val ids = connected.map { it.id }.toSet()
        val gone = before.devices.map { it.id }.filter { it !in ids }
        val back = ids - before.devices.map { it.id }.toSet()
        _state.update { state ->
            state.copy(
                devices = connected,
                labels = state.labels + connected.associate { it.id to it.label },
                phoneCopies = state.phoneCopies - gone.toSet(),
            )
        }
        // A disconnected phone's fetched data is cleared, from the screen and from temporary storage.
        gone.forEach { id -> viewModelScope.launch { localFiles.delete(DeviceDataLayout.phoneFolder(cacheRoot, id)) } }
        val source = before.source as? DataSource.Phone ?: return
        when (source.deviceId) {
            in gone -> _state.update {
                it.copy(
                    data = null, extras = null, hasDatabase = false, checked = emptySet(), editor = null, confirmation = null,
                    message = "${it.phoneLabel} was disconnected, so its fetched data was cleared. It is fetched again when it reconnects.",
                )
            }
            in back -> connected.firstOrNull { it.id == source.deviceId }?.let(::doFetch)
        }
    }

    // ---- Source

    fun selectSource(source: DataSource) {
        if (source == _state.value.source) return
        openSource(source)
        // A phone not fetched yet this connection is fetched straight away.
        val state = _state.value
        if (source is DataSource.Phone && state.phoneCopy == null) state.phone?.let(::doFetch)
    }

    private fun openSource(source: DataSource) {
        val workspace = _state.value.workspacePath
        val path = when (source) {
            DataSource.Desktop -> DeviceDataLayout.desktopDatabase(workspace)
            is DataSource.Phone -> DeviceDataLayout.phoneCopy(cacheRoot, source.deviceId)
        }
        _state.update {
            it.copy(source = source, dbPath = path, data = null, extras = null, hasDatabase = false, checked = emptySet(), editor = null, query = "", error = null)
        }
        // A phone's copy is only shown once copied this session, so it is never mistaken for what the phone has now.
        val copied = source !is DataSource.Phone || _state.value.phoneCopies.containsKey(source.deviceId)
        if ((source is DataSource.Phone || workspace.isNotEmpty()) && copied) viewModelScope.launch { reload() }
    }

    private suspend fun reload() {
        val path = _state.value.dbPath
        _state.update { it.copy(isLoading = true) }
        val data = navigation.load(path)
        val more = data.fold({ extras.loadExtras(path) }, { Result.failure(it) })
        if (path != _state.value.dbPath) return
        val error = data.exceptionOrNull() ?: more.exceptionOrNull()
        val missing = error?.message?.startsWith("There is no SmartNav database") == true
        _state.update { state ->
            val loaded = data.getOrNull()
            state.copy(
                data = loaded, extras = more.getOrNull(), hasDatabase = error == null, isLoading = false,
                error = if (missing) null else error?.message,
                checked = state.checked.filterTo(mutableSetOf()) { it in state.copy(data = loaded, extras = more.getOrNull()).visibleIds },
            )
        }
    }

    /** Creates an empty database in the workspace, when it has none. */
    fun createDesktopDatabase() {
        if (_state.value.source != DataSource.Desktop) return
        runBusy("Creating the database…") {
            navigation.createEmpty(_state.value.dbPath).onFailure { error -> _state.update { it.copy(error = error.message) } }
            reload()
        }
    }

    /** Fetches the phone's database again, asking first if that would lose edits. */
    fun fetchFromPhone() {
        val state = _state.value
        val device = state.phone ?: return
        if (state.phoneCopy?.unsaved == true) {
            _state.update { it.copy(confirmation = DatabaseConfirmation.DiscardEdits(device)) }
        } else {
            doFetch(device)
        }
    }

    private fun doFetch(device: UsbDevice) = runBusy("Fetching smartnav.db from ${device.label}…") {
        fetch(device.id, cacheRoot)
            .onSuccess {
                // The phone may have gone while it was fetching.
                if (_state.value.devices.none { it.id == device.id }) return@onSuccess
                _state.update { it.copy(phoneCopies = it.phoneCopies + (device.id to PhoneCopyState(now()))) }
                if (_state.value.source == DataSource.Phone(device.id)) reload()
            }
            .onFailure { error -> _state.update { it.copy(error = error.message) } }
    }

    /** Asks before making the fetched copy the workspace's database. */
    fun saveToComputer() {
        val state = _state.value
        val device = state.phone ?: return
        if (state.phoneCopy == null || state.workspacePath.isEmpty()) return
        _state.update { it.copy(confirmation = DatabaseConfirmation.SaveToComputer(device)) }
    }

    private fun doSaveToComputer(device: UsbDevice) = runBusy("Saving ${device.label}'s database to this computer…") {
        val target = DeviceDataLayout.desktopDatabase(_state.value.workspacePath)
        navigation.importDatabase(DeviceDataLayout.phoneCopy(cacheRoot, device.id), target, deleteSource = false)
            .onSuccess { _state.update { it.copy(message = "Saved to this computer as the workspace database. The one it replaced is in database/backups.") } }
            .onFailure { error -> _state.update { it.copy(error = error.message) } }
    }

    fun saveToPhone() {
        val device = _state.value.phone ?: return
        _state.update { it.copy(confirmation = DatabaseConfirmation.SaveToPhone(device)) }
    }

    private fun doSave(device: UsbDevice) = runBusy("Saving smartnav.db to ${device.label}…") {
        save(device.id, cacheRoot)
            .onSuccess {
                _state.update { state ->
                    val copy = state.phoneCopies[device.id]?.copy(unsaved = false) ?: PhoneCopyState(now())
                    state.copy(phoneCopies = state.phoneCopies + (device.id to copy), message = "Saved to ${device.label}. SmartNav reopens its database by itself.")
                }
            }
            .onFailure { error -> _state.update { it.copy(error = error.message) } }
    }

    // ---- Lists

    fun selectCategory(category: DatabaseCategory) = _state.update { it.copy(category = category, query = "", checked = emptySet()) }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun toggleChecked(id: Long) = _state.update { it.copy(checked = if (id in it.checked) it.checked - id else it.checked + id) }

    fun checkAllShown() = _state.update { it.copy(checked = it.checked + it.visibleIds) }

    fun clearChecked() = _state.update { it.copy(checked = emptySet()) }

    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    // ---- Editing

    fun newRecord() {
        val state = _state.value
        if (!state.hasDatabase || state.isBusy) return
        val editor = when (state.category) {
            DatabaseCategory.Waypoints -> RecordEditor.EditWaypoint(name = nextName(state.waypoints.map { it.name }, "WP_"))
            DatabaseCategory.Routes -> RecordEditor.EditRoute(name = nextName(state.routes.map { it.name }, "Route_"))
            DatabaseCategory.Zones -> RecordEditor.EditZone(name = nextName(state.zones.map { it.name }, "Zone_"))
            DatabaseCategory.IgrsZones -> RecordEditor.EditIgrsZone(name = nextName(state.igrsZones.map { it.name }, "IGRS_"))
            DatabaseCategory.Messages -> return
        }
        _state.update { it.copy(editor = editor) }
    }

    fun edit(id: Long) {
        val state = _state.value
        val editor: RecordEditor = when (state.category) {
            DatabaseCategory.Waypoints -> state.data?.waypoint(id)?.let {
                RecordEditor.EditWaypoint(
                    it.id, it.name, it.latitude.toString(), it.longitude.toString(), it.altitude.toString(), it.category,
                    it.subCategory?.takeIf { s -> s in it.category.subCategories } ?: it.category.subCategories.first(),
                    it.note.orEmpty(), it.isOnMap, it.timeStamp,
                )
            }
            DatabaseCategory.Routes -> state.routes.firstOrNull { it.id == id }?.let { RecordEditor.EditRoute(it.id, it.name, it.note.orEmpty(), it.waypointIds, it.isOnMap, it.timeStamp) }
            DatabaseCategory.Zones -> state.zones.firstOrNull { it.id == id }?.let { RecordEditor.EditZone(it.id, it.name, ZoneFieldsDraft.of(it.parameters), it.isSelected) }
            DatabaseCategory.IgrsZones -> state.igrsZones.firstOrNull { it.id == id }?.let {
                RecordEditor.EditIgrsZone(
                    it.id, it.name, ZoneFieldsDraft.of(it.parameters),
                    it.bounds.latitudeMin.toString(), it.bounds.longitudeMin.toString(), it.bounds.latitudeMax.toString(), it.bounds.longitudeMax.toString(),
                )
            }
            DatabaseCategory.Messages -> null
        } ?: return
        _state.update { it.copy(editor = editor) }
    }

    fun updateEditor(transform: (RecordEditor) -> RecordEditor) = _state.update { state -> state.copy(editor = state.editor?.let(transform)) }

    fun closeEditor() = _state.update { it.copy(editor = null) }

    /** Why the open editor can't be saved yet, or null if it can. */
    fun editorProblem(editor: RecordEditor): String? {
        val state = _state.value
        return when (editor) {
            is RecordEditor.EditWaypoint ->
                NavigationRules.nameProblem(editor.name, state.waypoints.filter { it.id != editor.id }.map { it.name })
                    ?: NavigationRules.coordinateProblem(editor.latitude.trim().toDoubleOrNull(), editor.longitude.trim().toDoubleOrNull())
                    ?: if (editor.altitude.trim().toDoubleOrNull() == null) "Enter the altitude in metres." else null
            is RecordEditor.EditRoute ->
                NavigationRules.nameProblem(editor.name, state.routes.filter { it.id != editor.id }.map { it.name })
                    ?: NavigationRules.routeProblem(editor.waypointIds.map { RouteStop.Existing(it) })
            is RecordEditor.EditZone ->
                ZoneRules.nameProblem(editor.name, state.zones.filter { it.id != editor.id }.map { it.name })
                    ?: editor.fields.parse()?.let(ZoneRules::parametersProblem).orNumberProblem(editor.fields.parse())
            is RecordEditor.EditIgrsZone ->
                ZoneRules.nameProblem(editor.name, state.igrsZones.filter { it.id != editor.id }.map { it.name })
                    ?: editor.fields.parse()?.let(ZoneRules::parametersProblem).orNumberProblem(editor.fields.parse())
                    ?: editor.bounds()?.let(ZoneRules::boundsProblem).orNumberProblem(editor.bounds())
        }
    }

    private fun String?.orNumberProblem(parsed: Any?): String? = this ?: if (parsed == null) "Enter every value as a number." else null

    fun saveEditor() {
        val editor = _state.value.editor ?: return
        if (editorProblem(editor) != null || _state.value.isBusy) return
        val path = _state.value.dbPath
        runBusy("Saving…") {
            val result: Result<Any> = when (editor) {
                is RecordEditor.EditWaypoint -> navigation.saveWaypoint(
                    path,
                    Waypoint(
                        editor.id, editor.name, editor.latitude.trim().toDouble(), editor.longitude.trim().toDouble(), editor.altitude.trim().toDouble(),
                        editor.category, editor.subCategory, editor.note.ifBlank { null }, editor.timeStamp, editor.isOnMap,
                    ),
                )
                is RecordEditor.EditRoute -> navigation.saveRoute(
                    path,
                    NavRoute(editor.id, editor.name, editor.waypointIds, note = editor.note.ifBlank { null }, timeStamp = editor.timeStamp, isOnMap = editor.isOnMap),
                    editor.waypointIds.map { RouteStop.Existing(it) },
                )
                is RecordEditor.EditZone -> extras.saveZone(path, ProjectionZone(editor.id, editor.name, editor.fields.parse()!!, editor.isSelected))
                is RecordEditor.EditIgrsZone -> extras.saveIgrsZone(path, IgrsZone(editor.id, editor.name, editor.fields.parse()!!, editor.bounds()!!))
            }
            result
                .onSuccess {
                    _state.update { it.copy(editor = null) }
                    changed()
                }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    /** Asks before deleting [ids] of the current category; with no ids, the ticked rows. */
    fun askDelete(ids: Set<Long> = _state.value.checked) {
        val state = _state.value
        if (ids.isEmpty() || !state.hasDatabase) return
        val category = state.category
        val (names, detail) = when (category) {
            DatabaseCategory.Waypoints -> {
                val data = state.data ?: return
                val names = ids.mapNotNull { data.waypoint(it)?.name }
                val touched = data.routes.filter { route -> route.id !in ids && route.waypointIds.any { it in ids } }
                val removed = touched.filter { route -> route.waypointIds.count { it !in ids } < NavigationRules.MIN_ROUTE_POINTS }
                val shortened = touched - removed.toSet()
                names to listOfNotNull(
                    shortened.takeIf { it.isNotEmpty() }?.let { "These routes lose a point: ${it.joinToString { r -> r.name }}." },
                    removed.takeIf { it.isNotEmpty() }?.let { "These routes would have fewer than two points, so they are deleted too: ${it.joinToString { r -> r.name }}." },
                ).joinToString(" ").ifEmpty { null }
            }
            DatabaseCategory.Routes -> state.routes.filter { it.id in ids }.map { it.name } to "Their waypoints are kept."
            DatabaseCategory.Zones -> state.zones.filter { it.id in ids }.map { it.name } to
                state.zones.firstOrNull { it.isSelected && it.id in ids }?.let { "${it.name} is the zone SmartNav is using." }
            DatabaseCategory.IgrsZones -> state.igrsZones.filter { it.id in ids }.map { it.name } to null
            DatabaseCategory.Messages -> state.extras?.messages.orEmpty().filter { it.textId in ids }.map { it.content.take(60) } to null
        }
        _state.update { it.copy(confirmation = DatabaseConfirmation.Delete(category, ids, names, detail)) }
    }

    fun resolveConfirmation(confirmed: Boolean) {
        val confirmation = _state.value.confirmation ?: return
        _state.update { it.copy(confirmation = null) }
        if (!confirmed) return
        when (confirmation) {
            is DatabaseConfirmation.Delete -> delete(confirmation)
            is DatabaseConfirmation.SaveToPhone -> doSave(confirmation.device)
            is DatabaseConfirmation.DiscardEdits -> doFetch(confirmation.device)
            is DatabaseConfirmation.SaveToComputer -> doSaveToComputer(confirmation.device)
        }
    }

    private fun delete(confirmation: DatabaseConfirmation.Delete) {
        val path = _state.value.dbPath
        val ids = confirmation.ids
        runBusy("Deleting…") {
            when (confirmation.category) {
                DatabaseCategory.Waypoints -> navigation.deleteWaypoints(path, ids)
                DatabaseCategory.Routes -> navigation.deleteRoutes(path, ids)
                DatabaseCategory.Zones -> extras.deleteZones(path, ids)
                DatabaseCategory.IgrsZones -> extras.deleteIgrsZones(path, ids)
                DatabaseCategory.Messages -> extras.deleteMessages(path, ids)
            }
                .onSuccess {
                    _state.update { it.copy(checked = it.checked - ids, editor = null) }
                    changed()
                }
                .onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    /** After an edit: a phone's copy now differs from the phone. */
    private suspend fun changed() {
        val source = _state.value.source
        if (source is DataSource.Phone) {
            _state.update { state ->
                val copy = state.phoneCopies[source.deviceId] ?: return@update state
                state.copy(phoneCopies = state.phoneCopies + (source.deviceId to copy.copy(unsaved = true)))
            }
        }
        reload()
    }

    private fun runBusy(label: String, block: suspend () -> Unit) {
        if (_state.value.isBusy) return
        _state.update { it.copy(busy = label, message = null, error = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(busy = null) }
            }
        }
    }

    private fun nextName(names: List<String>, prefix: String): String {
        val used = names.mapNotNull { it.takeIf { n -> n.startsWith(prefix, ignoreCase = true) }?.drop(prefix.length)?.toIntOrNull() }
        return prefix + ((used.maxOrNull() ?: 0) + 1)
    }
}
