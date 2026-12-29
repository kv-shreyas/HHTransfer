package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.ZoneRules
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository
import com.accord.hhtransfer.domain.usecase.FetchDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.SaveDeviceDatabaseUseCase
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.toUiTextOrNull
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.db_busy_creating
import com.accord.hhtransfer.resources.db_busy_deleting
import com.accord.hhtransfer.resources.db_busy_fetching
import com.accord.hhtransfer.resources.db_busy_saving
import com.accord.hhtransfer.resources.db_busy_saving_computer
import com.accord.hhtransfer.resources.db_busy_saving_device
import com.accord.hhtransfer.resources.db_device_disconnected
import com.accord.hhtransfer.resources.db_routes_deleted_too
import com.accord.hhtransfer.resources.db_routes_lose_point
import com.accord.hhtransfer.resources.db_saved_computer
import com.accord.hhtransfer.resources.db_saved_device
import com.accord.hhtransfer.resources.db_waypoints_kept
import com.accord.hhtransfer.resources.db_zone_in_use
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Device management's database half: everything in smartnav.db, on this computer or on a device.
 *
 * The desktop source edits the work directory's master database directly. A device can't be edited in
 * place, so its database is fetched into temporary storage ([cacheRoot], outside the work directory);
 * edits go into that copy and are put back on the device with Save to device, using the same safe
 * swap as a push. Nothing fetched reaches This Computer's data unless Save to this computer is used.
 *
 * A device's fetched data only lives while it is connected: unplugging it clears it, and it is
 * fetched afresh as soon as the device is chosen or comes back.
 */
class DeviceDatabaseViewModel(
    private val navigation: NavigationDataRepository,
    private val extras: SmartNavExtrasRepository,
    private val fetch: FetchDeviceDatabaseUseCase,
    private val save: SaveDeviceDatabaseUseCase,
    private val localFiles: LocalFileRepository,
    observeConnectedDevices: ObserveConnectedDevicesUseCase,
    private val cacheRoot: String,
    private val now: () -> Long = { 0L },
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceDatabaseUiState())
    val state: StateFlow<DeviceDatabaseUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Whatever an earlier run fetched is stale: start with nothing.
            localFiles.delete(cacheRoot)
            observeConnectedDevices().collect(::onDevicesChanged)
        }
    }

    fun setWorkDirectory(path: String) {
        if (path == _state.value.workDirectory) return
        _state.update { it.copy(workDirectory = path) }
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
                deviceCopies = state.deviceCopies - gone.toSet(),
            )
        }
        // A disconnected device's fetched data is cleared, from the screen and from temporary storage.
        gone.forEach { id -> viewModelScope.launch { localFiles.delete(DeviceDataLayout.deviceFolder(cacheRoot, id)) } }
        val source = before.source as? DataSource.Device ?: return
        when (source.deviceId) {
            in gone -> _state.update {
                it.copy(
                    data = null, extras = null, hasDatabase = false, checked = emptySet(), editor = null, confirmation = null,
                    message = uiText(Res.string.db_device_disconnected, it.deviceLabel.orEmpty()),
                )
            }
            in back -> connected.firstOrNull { it.id == source.deviceId }?.let(::doFetch)
        }
    }

    // ---- Source

    fun selectSource(source: DataSource) {
        if (source == _state.value.source) return
        openSource(source)
        // A device not fetched yet this connection is fetched straight away.
        val state = _state.value
        if (source is DataSource.Device && state.deviceCopy == null) state.device?.let(::doFetch)
    }

    private fun openSource(source: DataSource) {
        val workspace = _state.value.workDirectory
        val path = when (source) {
            DataSource.Desktop -> DeviceDataLayout.desktopDatabase(workspace)
            is DataSource.Device -> DeviceDataLayout.deviceCopy(cacheRoot, source.deviceId)
        }
        _state.update {
            it.copy(source = source, dbPath = path, data = null, extras = null, hasDatabase = false, checked = emptySet(), editor = null, query = "", error = null)
        }
        // A device's copy is only shown once copied this session, so it is never mistaken for what the device has now.
        val copied = source !is DataSource.Device || _state.value.deviceCopies.containsKey(source.deviceId)
        if ((source is DataSource.Device || workspace.isNotEmpty()) && copied) viewModelScope.launch { reload() }
    }

    private suspend fun reload() {
        val path = _state.value.dbPath
        _state.update { it.copy(isLoading = true) }
        val data = navigation.load(path)
        val more = data.fold({ extras.loadExtras(path) }, { Result.failure(it) })
        if (path != _state.value.dbPath) return
        val error = data.exceptionOrNull() ?: more.exceptionOrNull()
        val missing = error is HostError.NoDatabase
        _state.update { state ->
            val loaded = data.getOrNull()
            state.copy(
                data = loaded, extras = more.getOrNull(), hasDatabase = error == null, isLoading = false,
                error = if (missing) null else error.toUiTextOrNull(),
                checked = state.checked.filterTo(mutableSetOf()) { it in state.copy(data = loaded, extras = more.getOrNull()).visibleIds },
            )
        }
    }

    /** Creates an empty database in the work directory, when it has none. */
    fun createDesktopDatabase() {
        if (_state.value.source != DataSource.Desktop) return
        runBusy(uiText(Res.string.db_busy_creating)) {
            navigation.createEmpty(_state.value.dbPath).onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            reload()
        }
    }

    /** Fetches the device's database again, asking first if that would lose edits. */
    fun fetchFromDevice() {
        val state = _state.value
        val device = state.device ?: return
        if (state.deviceCopy?.unsaved == true) {
            _state.update { it.copy(confirmation = DatabaseConfirmation.DiscardEdits(device)) }
        } else {
            doFetch(device)
        }
    }

    private fun doFetch(device: UsbDevice) = runBusy(uiText(Res.string.db_busy_fetching, device.label)) {
        fetch(device.id, cacheRoot)
            .onSuccess {
                // The device may have gone while it was fetching.
                if (_state.value.devices.none { it.id == device.id }) return@onSuccess
                _state.update { it.copy(deviceCopies = it.deviceCopies + (device.id to DeviceCopyState(now()))) }
                if (_state.value.source == DataSource.Device(device.id)) reload()
            }
            .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
    }

    /** Asks before making the fetched copy this computer's database. */
    fun saveToComputer() {
        val state = _state.value
        val device = state.device ?: return
        if (state.deviceCopy == null || state.workDirectory.isEmpty()) return
        _state.update { it.copy(confirmation = DatabaseConfirmation.SaveToComputer(device)) }
    }

    private fun doSaveToComputer(device: UsbDevice) = runBusy(uiText(Res.string.db_busy_saving_computer, device.label)) {
        val target = DeviceDataLayout.desktopDatabase(_state.value.workDirectory)
        navigation.importDatabase(DeviceDataLayout.deviceCopy(cacheRoot, device.id), target, deleteSource = false)
            .onSuccess { _state.update { it.copy(message = uiText(Res.string.db_saved_computer)) } }
            .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
    }

    fun saveToDevice() {
        val device = _state.value.device ?: return
        _state.update { it.copy(confirmation = DatabaseConfirmation.SaveToDevice(device)) }
    }

    private fun doSave(device: UsbDevice) = runBusy(uiText(Res.string.db_busy_saving_device, device.label)) {
        save(device.id, cacheRoot)
            .onSuccess {
                _state.update { state ->
                    val copy = state.deviceCopies[device.id]?.copy(unsaved = false) ?: DeviceCopyState(now())
                    state.copy(deviceCopies = state.deviceCopies + (device.id to copy), message = uiText(Res.string.db_saved_device, device.label))
                }
            }
            .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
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
    fun editorProblem(editor: RecordEditor): ValidationProblem? {
        val state = _state.value
        return when (editor) {
            is RecordEditor.EditWaypoint ->
                NavigationRules.nameProblem(editor.name, state.waypoints.filter { it.id != editor.id }.map { it.name })
                    ?: NavigationRules.coordinateProblem(editor.latitude.trim().toDoubleOrNull(), editor.longitude.trim().toDoubleOrNull())
                    ?: if (editor.altitude.trim().toDoubleOrNull() == null) ValidationProblem.AltitudeNotNumber(optional = false) else null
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

    private fun ValidationProblem?.orNumberProblem(parsed: Any?): ValidationProblem? = this ?: if (parsed == null) ValidationProblem.NotANumber else null

    fun saveEditor() {
        val editor = _state.value.editor ?: return
        if (editorProblem(editor) != null || _state.value.isBusy) return
        val path = _state.value.dbPath
        runBusy(uiText(Res.string.db_busy_saving)) {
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
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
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
                    shortened.takeIf { it.isNotEmpty() }?.let { uiText(Res.string.db_routes_lose_point, it.joinToString { r -> r.name }) },
                    removed.takeIf { it.isNotEmpty() }?.let { uiText(Res.string.db_routes_deleted_too, it.joinToString { r -> r.name }) },
                ).takeIf { it.isNotEmpty() }?.let { UiText.Joined(it) }
            }
            DatabaseCategory.Routes -> state.routes.filter { it.id in ids }.map { it.name } to uiText(Res.string.db_waypoints_kept)
            DatabaseCategory.Zones -> state.zones.filter { it.id in ids }.map { it.name } to
                state.zones.firstOrNull { it.isSelected && it.id in ids }?.let { uiText(Res.string.db_zone_in_use, it.name) }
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
            is DatabaseConfirmation.SaveToDevice -> doSave(confirmation.device)
            is DatabaseConfirmation.DiscardEdits -> doFetch(confirmation.device)
            is DatabaseConfirmation.SaveToComputer -> doSaveToComputer(confirmation.device)
        }
    }

    private fun delete(confirmation: DatabaseConfirmation.Delete) {
        val path = _state.value.dbPath
        val ids = confirmation.ids
        runBusy(uiText(Res.string.db_busy_deleting)) {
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
                .onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
        }
    }

    /** After an edit: a device's copy now differs from the device. */
    private suspend fun changed() {
        val source = _state.value.source
        if (source is DataSource.Device) {
            _state.update { state ->
                val copy = state.deviceCopies[source.deviceId] ?: return@update state
                state.copy(deviceCopies = state.deviceCopies + (source.deviceId to copy.copy(unsaved = true)))
            }
        }
        reload()
    }

    private fun runBusy(label: UiText, block: suspend () -> Unit) {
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
