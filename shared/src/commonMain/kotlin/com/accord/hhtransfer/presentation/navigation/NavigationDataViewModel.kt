package com.accord.hhtransfer.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.usecase.PullNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.PushNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.PushSelectedNavigationUseCase
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NavigationTab { Waypoints, Routes }

/** A waypoint being added or edited. Coordinates stay text until saved, so half-typed numbers are kept. */
data class WaypointDraft(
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
) {
    val isNew: Boolean get() = id == 0L
    val point: GeoPoint? get() = latitude.toCoordinate()?.let { lat -> longitude.toCoordinate()?.let { GeoPoint(lat, it) } }

    companion object {
        fun of(waypoint: Waypoint) = WaypointDraft(
            id = waypoint.id, name = waypoint.name, latitude = waypoint.latitude.toString(), longitude = waypoint.longitude.toString(),
            altitude = waypoint.altitude.toString(), category = waypoint.category,
            subCategory = waypoint.subCategory?.takeIf { it in waypoint.category.subCategories } ?: waypoint.category.subCategories.first(),
            note = waypoint.note.orEmpty(), isOnMap = waypoint.isOnMap, timeStamp = waypoint.timeStamp,
        )
    }
}

/** A route being built or edited: its points in order, existing waypoints or points placed on the map. */
data class RouteDraft(
    val id: Long = 0,
    val name: String = "",
    val note: String = "",
    val stops: List<RouteStop> = emptyList(),
    val isOnMap: Boolean = true,
    val timeStamp: Long = 0,
) {
    val isNew: Boolean get() = id == 0L

    companion object {
        fun of(route: NavRoute) = RouteDraft(route.id, route.name, route.note.orEmpty(), route.waypointIds.map { RouteStop.Existing(it) }, route.isOnMap, route.timeStamp)
    }
}

sealed interface NavigationEditor {
    data class EditWaypoint(val draft: WaypointDraft) : NavigationEditor
    data class EditRoute(val draft: RouteDraft) : NavigationEditor
}

sealed interface NavigationConfirmation {
    /** [shortenedRoutes] lose a point; [removedRoutes] would have fewer than two left, so they go too. */
    data class DeleteWaypoint(val waypoint: Waypoint, val shortenedRoutes: List<String>, val removedRoutes: List<String>) : NavigationConfirmation
    data class DeleteRoute(val route: NavRoute) : NavigationConfirmation

    /**
     * Deleting everything ticked. [shortenedRoutes] and [removedRoutes] are routes not ticked themselves
     * that lose ticked waypoints; those left with fewer than two points go too.
     */
    data class DeleteChecked(
        val waypoints: List<Waypoint>,
        val routes: List<NavRoute>,
        val shortenedRoutes: List<String>,
        val removedRoutes: List<String>,
    ) : NavigationConfirmation {
        val count: Int get() = waypoints.size + routes.size
    }
    data class ReplaceFromDevice(val device: UsbDevice) : NavigationConfirmation
    data class PushToDevices(val devices: List<UsbDevice>) : NavigationConfirmation

    /** [broughtAlong] are waypoints not ticked that go because a ticked route uses them. */
    data class PushSelected(
        val devices: List<UsbDevice>,
        val waypoints: List<String>,
        val routes: List<String>,
        val broughtAlong: List<String>,
    ) : NavigationConfirmation

    /**
     * A push was confirmed, but [busy] phones (by label) are already transferring. Adding it to the
     * queue runs [push] anyway: it waits its turn on each phone's link and starts once that phone's
     * transfer is done.
     */
    data class TransferInProgress(val busy: List<String>, val push: NavigationConfirmation) : NavigationConfirmation
}

sealed interface DeviceSync {
    data object Pushing : DeviceSync
    data class Pushed(val atEpochMs: Long) : DeviceSync
    data class Failed(val reason: String) : DeviceSync
}

data class NavigationUiState(
    val dbPath: String = "",
    /** Null until loaded; empty data with [hasDatabase] false when the work directory has no smartnav.db. */
    val data: NavigationData? = null,
    val hasDatabase: Boolean = false,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val tab: NavigationTab = NavigationTab.Waypoints,
    val query: String = "",
    val categoryFilter: WaypointCategory? = null,
    val selectedWaypointId: Long? = null,
    val selectedRouteId: Long? = null,
    val editor: NavigationEditor? = null,
    /** Ticked in the lists, for pushing only these to the phones. */
    val checkedWaypoints: Set<Long> = emptySet(),
    val checkedRoutes: Set<Long> = emptySet(),
    val confirmation: NavigationConfirmation? = null,
    val sync: Map<String, DeviceSync> = emptyMap(),
    val message: String? = null,
    val error: String? = null,
) {
    val waypoints: List<Waypoint> get() = data?.waypoints.orEmpty()
    val routes: List<NavRoute> get() = data?.routes.orEmpty()

    val visibleWaypoints: List<Waypoint>
        get() = waypoints.filter { (categoryFilter == null || it.category == categoryFilter) && it.name.contains(query.trim(), ignoreCase = true) }

    val visibleRoutes: List<NavRoute> get() = routes.filter { it.name.contains(query.trim(), ignoreCase = true) }

    val isPushing: Boolean get() = sync.values.any { it is DeviceSync.Pushing }

    val checkedCount: Int get() = checkedWaypoints.size + checkedRoutes.size

    /** The points of the route being edited, for the map and the distance. Points not saved yet are included. */
    fun draftPoints(draft: RouteDraft): List<GeoPoint> = draft.stops.mapNotNull { stop ->
        when (stop) {
            is RouteStop.Existing -> data?.waypoint(stop.waypointId)?.point
            is RouteStop.NewPoint -> stop.point
        }
    }

    /** Names of existing waypoints, other than the one being edited, for the duplicate check. */
    fun takenWaypointNames(exceptId: Long): List<String> = waypoints.filter { it.id != exceptId }.map { it.name }

    fun takenRouteNames(exceptId: Long): List<String> = routes.filter { it.id != exceptId }.map { it.name }
}

/**
 * Waypoints and routes in the work directory's master smartnav.db. Edits are saved straight into it;
 * pushing replaces the database on the target phones with it. The desktop copy is the master.
 */
class NavigationDataViewModel(
    private val repository: NavigationDataRepository,
    private val push: PushNavigationDatabaseUseCase,
    private val pushSelected: PushSelectedNavigationUseCase,
    private val pull: PullNavigationDatabaseUseCase,
    private val pathPicker: LocalPathPicker,
    /** The Transfers screen's queue, to tell when a phone is already busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
    private val now: () -> Long = { 0L },
) : ViewModel() {

    private val _state = MutableStateFlow(NavigationUiState())
    val state: StateFlow<NavigationUiState> = _state.asStateFlow()

    /** Loads the master database in the work directory: work directory/database/smartnav.db. */
    fun load(workDirectory: String) {
        val dbPath = "${workDirectory.trimEnd('/')}/${SmartNavDatabase.WORKSPACE_DIR}/${SmartNavDatabase.FILE_NAME}"
        _state.update { it.copy(dbPath = dbPath, isLoading = true) }
        viewModelScope.launch { reload() }
    }

    private suspend fun reload() {
        val path = _state.value.dbPath
        repository.load(path)
            .onSuccess { data ->
                _state.update { state ->
                    state.copy(
                        data = data, hasDatabase = true, isLoading = false, error = null,
                        selectedWaypointId = state.selectedWaypointId?.takeIf { data.waypoint(it) != null },
                        selectedRouteId = state.selectedRouteId?.takeIf { id -> data.routes.any { it.id == id } },
                        checkedWaypoints = state.checkedWaypoints.filterTo(mutableSetOf()) { data.waypoint(it) != null },
                        checkedRoutes = state.checkedRoutes.filterTo(mutableSetOf()) { id -> data.routes.any { it.id == id } },
                    )
                }
            }
            .onFailure { error ->
                val missing = error.message?.startsWith("There is no SmartNav database") == true
                _state.update {
                    it.copy(
                        data = if (missing) NavigationData(emptyList(), emptyList()) else null, hasDatabase = false, isLoading = false,
                        error = if (missing) null else error.message,
                    )
                }
            }
    }

    // ---- Lists

    fun selectTab(tab: NavigationTab) = _state.update { it.copy(tab = tab, query = "") }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun filterCategory(category: WaypointCategory?) = _state.update { it.copy(categoryFilter = category) }

    fun selectWaypoint(id: Long?) = _state.update { it.copy(selectedWaypointId = id, selectedRouteId = null, tab = NavigationTab.Waypoints) }

    fun selectRoute(id: Long?) = _state.update { it.copy(selectedRouteId = id, selectedWaypointId = null, tab = NavigationTab.Routes) }

    fun dismissMessage() = _state.update { it.copy(message = null, error = null) }

    // ---- Ticking items to push

    fun toggleWaypointChecked(id: Long) = _state.update {
        it.copy(checkedWaypoints = if (id in it.checkedWaypoints) it.checkedWaypoints - id else it.checkedWaypoints + id)
    }

    fun toggleRouteChecked(id: Long) = _state.update {
        it.copy(checkedRoutes = if (id in it.checkedRoutes) it.checkedRoutes - id else it.checkedRoutes + id)
    }

    /** Ticks everything the current tab shows, after search and filter. */
    fun checkAllShown() = _state.update {
        when (it.tab) {
            NavigationTab.Waypoints -> it.copy(checkedWaypoints = it.checkedWaypoints + it.visibleWaypoints.map { w -> w.id })
            NavigationTab.Routes -> it.copy(checkedRoutes = it.checkedRoutes + it.visibleRoutes.map { r -> r.id })
        }
    }

    fun clearChecked() = _state.update { it.copy(checkedWaypoints = emptySet(), checkedRoutes = emptySet()) }

    // ---- Waypoint editing

    fun newWaypoint(at: GeoPoint? = null) {
        if (!_state.value.hasDatabase) return
        val serial = nextSerial(_state.value.waypoints.map { it.name }, WAYPOINT_PREFIX)
        _state.update {
            it.copy(
                editor = NavigationEditor.EditWaypoint(
                    WaypointDraft(name = "$WAYPOINT_PREFIX$serial", latitude = at?.latitude?.coordinate().orEmpty(), longitude = at?.longitude?.coordinate().orEmpty()),
                ),
                tab = NavigationTab.Waypoints,
            )
        }
    }

    fun editWaypoint(id: Long) {
        val waypoint = _state.value.data?.waypoint(id) ?: return
        _state.update { it.copy(editor = NavigationEditor.EditWaypoint(WaypointDraft.of(waypoint)), selectedWaypointId = id, selectedRouteId = null, tab = NavigationTab.Waypoints) }
    }

    fun updateWaypointDraft(change: (WaypointDraft) -> WaypointDraft) = _state.update { state ->
        val editor = state.editor as? NavigationEditor.EditWaypoint ?: return@update state
        state.copy(editor = NavigationEditor.EditWaypoint(change(editor.draft)))
    }

    /** Puts the waypoint being edited where the map was clicked, or where its marker was dragged. */
    fun placeWaypoint(point: GeoPoint) = updateWaypointDraft { it.copy(latitude = point.latitude.coordinate(), longitude = point.longitude.coordinate()) }

    fun saveWaypoint() {
        val draft = (_state.value.editor as? NavigationEditor.EditWaypoint)?.draft ?: return
        val problem = waypointProblem(draft)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        val point = draft.point!!
        val waypoint = Waypoint(
            id = draft.id, name = draft.name.trim(), latitude = point.latitude, longitude = point.longitude, altitude = draft.altitude.toCoordinate() ?: 0.0,
            category = draft.category, subCategory = draft.subCategory, note = draft.note.trim().ifEmpty { null }, timeStamp = draft.timeStamp, isOnMap = draft.isOnMap,
        )
        viewModelScope.launch {
            busy { repository.saveWaypoint(_state.value.dbPath, waypoint) }?.let { saved ->
                _state.update { it.copy(editor = null, selectedWaypointId = saved.id, message = "${saved.name} saved. Push to devices to send it to the phones.") }
            }
        }
    }

    /** What stops the draft from being saved, checked the way SmartNav checks it; null if nothing. */
    fun waypointProblem(draft: WaypointDraft): String? =
        NavigationRules.nameProblem(draft.name, _state.value.takenWaypointNames(draft.id))
            ?: NavigationRules.coordinateProblem(draft.latitude.toCoordinate(), draft.longitude.toCoordinate())
            ?: if (draft.altitude.isNotBlank() && draft.altitude.toCoordinate() == null) "Enter the altitude in metres, or leave it at 0." else null

    fun askDeleteWaypoint(id: Long) {
        val data = _state.value.data ?: return
        val waypoint = data.waypoint(id) ?: return
        val routes = data.routesUsing(id)
        val (removed, shortened) = routes.partition { it.waypointIds.size - 1 < NavigationRules.MIN_ROUTE_POINTS }
        _state.update { it.copy(confirmation = NavigationConfirmation.DeleteWaypoint(waypoint, shortened.map { r -> r.name }, removed.map { r -> r.name })) }
    }

    // ---- Route editing

    fun newRoute() {
        if (!_state.value.hasDatabase) return
        val serial = nextSerial(_state.value.routes.map { it.name }, ROUTE_PREFIX)
        _state.update { it.copy(editor = NavigationEditor.EditRoute(RouteDraft(name = "$ROUTE_PREFIX$serial")), tab = NavigationTab.Routes) }
    }

    fun editRoute(id: Long) {
        val route = _state.value.routes.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(editor = NavigationEditor.EditRoute(RouteDraft.of(route)), selectedRouteId = id, selectedWaypointId = null, tab = NavigationTab.Routes) }
    }

    fun updateRouteDraft(change: (RouteDraft) -> RouteDraft) = _state.update { state ->
        val editor = state.editor as? NavigationEditor.EditRoute ?: return@update state
        state.copy(editor = NavigationEditor.EditRoute(change(editor.draft)))
    }

    /** Adds a point to the end of the route being built, if there is room and it isn't in it already. */
    fun addRouteStop(stop: RouteStop) = updateRouteDraft { draft ->
        when {
            draft.stops.size >= NavigationRules.MAX_ROUTE_POINTS -> draft
            stop is RouteStop.Existing && stop in draft.stops -> draft
            else -> draft.copy(stops = draft.stops + stop)
        }
    }

    fun removeRouteStop(index: Int) = updateRouteDraft { it.copy(stops = it.stops.filterIndexed { i, _ -> i != index }) }

    fun moveRouteStop(index: Int, by: Int) = updateRouteDraft { draft ->
        val target = index + by
        if (index !in draft.stops.indices || target !in draft.stops.indices) return@updateRouteDraft draft
        draft.copy(stops = draft.stops.toMutableList().apply { add(target, removeAt(index)) })
    }

    /** Moves a point placed on the map for this route; saved waypoints are moved by editing them. */
    fun moveNewRouteStop(index: Int, point: GeoPoint) = updateRouteDraft { draft ->
        if (draft.stops.getOrNull(index) !is RouteStop.NewPoint) return@updateRouteDraft draft
        draft.copy(stops = draft.stops.toMutableList().apply { set(index, RouteStop.NewPoint(point)) })
    }

    fun routeProblem(draft: RouteDraft): String? =
        NavigationRules.nameProblem(draft.name, _state.value.takenRouteNames(draft.id)) ?: NavigationRules.routeProblem(draft.stops)

    fun saveRoute() {
        val draft = (_state.value.editor as? NavigationEditor.EditRoute)?.draft ?: return
        routeProblem(draft)?.let { problem ->
            _state.update { it.copy(error = problem) }
            return
        }
        val route = NavRoute(id = draft.id, name = draft.name.trim(), waypointIds = emptyList(), note = draft.note.trim().ifEmpty { null }, timeStamp = draft.timeStamp, isOnMap = draft.isOnMap)
        viewModelScope.launch {
            busy { repository.saveRoute(_state.value.dbPath, route, draft.stops) }?.let { saved ->
                _state.update { it.copy(editor = null, selectedRouteId = saved.id, message = "${saved.name} saved. Push to devices to send it to the phones.") }
            }
        }
    }

    fun askDeleteRoute(id: Long) {
        val route = _state.value.routes.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(confirmation = NavigationConfirmation.DeleteRoute(route)) }
    }

    /** Asks before deleting every ticked waypoint and route from this computer's database. */
    fun askDeleteChecked() {
        val state = _state.value
        val data = state.data ?: return
        if (state.checkedCount == 0) return
        val waypoints = data.waypoints.filter { it.id in state.checkedWaypoints }
        val routes = data.routes.filter { it.id in state.checkedRoutes }
        val goneIds = waypoints.map { it.id }.toSet()
        val (removed, shortened) = data.routes
            .filter { it.id !in state.checkedRoutes && it.waypointIds.any(goneIds::contains) }
            .partition { route -> route.waypointIds.count { it !in goneIds } < NavigationRules.MIN_ROUTE_POINTS }
        _state.update {
            it.copy(confirmation = NavigationConfirmation.DeleteChecked(waypoints, routes, shortened.map { r -> r.name }, removed.map { r -> r.name }))
        }
    }

    fun closeEditor() = _state.update { it.copy(editor = null) }

    // ---- Database and devices

    fun createDatabase() {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            repository.createEmpty(_state.value.dbPath)
                .onSuccess { _state.update { it.copy(isBusy = false, message = "Created an empty SmartNav database in the work directory.") } }
                .onFailure { error -> _state.update { it.copy(isBusy = false, error = error.message) } }
            reload()
        }
    }

    /** Uses a smartnav.db from elsewhere on this computer as the master copy. */
    fun importFromDisk() {
        viewModelScope.launch {
            val picked = pathPicker.pickFile() ?: return@launch
            busy { repository.importDatabase(picked.path, _state.value.dbPath, deleteSource = false) }?.let {
                _state.update { it.copy(message = "${picked.name} is now this computer's database.") }
            }
        }
    }

    /** Copies a phone's database to this computer; asks first when that would replace one. */
    fun askPull(device: UsbDevice) {
        if (_state.value.hasDatabase) {
            _state.update { it.copy(confirmation = NavigationConfirmation.ReplaceFromDevice(device)) }
        } else {
            pullFrom(device)
        }
    }

    fun askPush(devices: List<UsbDevice>) {
        if (devices.isEmpty() || !_state.value.hasDatabase) return
        _state.update { it.copy(confirmation = NavigationConfirmation.PushToDevices(devices)) }
    }

    fun askPushSelected(devices: List<UsbDevice>) {
        val state = _state.value
        val data = state.data ?: return
        if (devices.isEmpty() || state.checkedCount == 0) return
        val routes = data.routes.filter { it.id in state.checkedRoutes }
        val alongIds = routes.flatMap { it.waypointIds }.toSet() - state.checkedWaypoints
        _state.update {
            it.copy(
                confirmation = NavigationConfirmation.PushSelected(
                    devices,
                    waypoints = data.waypoints.filter { w -> w.id in state.checkedWaypoints }.map { w -> w.name },
                    routes = routes.map { r -> r.name },
                    broughtAlong = data.waypoints.filter { w -> w.id in alongIds }.map { w -> w.name },
                ),
            )
        }
    }

    fun confirm(accept: Boolean) {
        val confirmation = _state.value.confirmation ?: return
        _state.update { it.copy(confirmation = null) }
        if (!accept) return
        when (confirmation) {
            is NavigationConfirmation.DeleteWaypoint -> viewModelScope.launch {
                busy { repository.deleteWaypoints(_state.value.dbPath, listOf(confirmation.waypoint.id)) }?.let {
                    _state.update { s -> s.copy(editor = null, selectedWaypointId = null, message = "${confirmation.waypoint.name} deleted.") }
                }
            }
            is NavigationConfirmation.DeleteRoute -> viewModelScope.launch {
                busy { repository.deleteRoutes(_state.value.dbPath, listOf(confirmation.route.id)) }?.let {
                    _state.update { s -> s.copy(editor = null, selectedRouteId = null, message = "${confirmation.route.name} deleted.") }
                }
            }
            is NavigationConfirmation.DeleteChecked -> deleteChecked(confirmation)
            is NavigationConfirmation.ReplaceFromDevice -> pullFrom(confirmation.device)
            is NavigationConfirmation.PushToDevices, is NavigationConfirmation.PushSelected -> {
                val devices = devicesOf(confirmation)
                val busy = devices.filter { isTransferring(it) }
                if (busy.isEmpty()) {
                    startPush(confirmation, queuedBehind = emptyList())
                } else {
                    _state.update { it.copy(confirmation = NavigationConfirmation.TransferInProgress(busy.map { d -> d.label }, confirmation)) }
                }
            }
            is NavigationConfirmation.TransferInProgress -> startPush(confirmation.push, queuedBehind = confirmation.busy)
        }
    }

    private fun devicesOf(push: NavigationConfirmation): List<UsbDevice> = when (push) {
        is NavigationConfirmation.PushToDevices -> push.devices
        is NavigationConfirmation.PushSelected -> push.devices
        else -> emptyList()
    }

    /** Busy when the Transfers queue has something waiting or running for it, or a push is still going. */
    private fun isTransferring(device: UsbDevice): Boolean =
        _state.value.sync[device.id] is DeviceSync.Pushing ||
            transfers?.items?.value.orEmpty().any { it.deviceId == device.id && !it.status.isFinished }

    private fun startPush(push: NavigationConfirmation, queuedBehind: List<String>) {
        // Said while it waits, so a push that hasn't started yet isn't taken for a stuck one.
        val note = if (queuedBehind.isEmpty()) null else "Queued: pushes to ${queuedBehind.joinToString()} once the current transfer finishes."
        when (push) {
            is NavigationConfirmation.PushToDevices -> pushTo(push.devices, note)
            is NavigationConfirmation.PushSelected -> pushSelectedTo(push.devices, note)
            else -> Unit
        }
    }

    /** Routes go first, so a ticked route isn't re-measured only to be deleted after. */
    private fun deleteChecked(confirmation: NavigationConfirmation.DeleteChecked) {
        val routeIds = confirmation.routes.map { it.id }
        val waypointIds = confirmation.waypoints.map { it.id }
        viewModelScope.launch {
            busy {
                val path = _state.value.dbPath
                val routes = if (routeIds.isEmpty()) Result.success(Unit) else repository.deleteRoutes(path, routeIds)
                if (routes.isFailure || waypointIds.isEmpty()) routes else repository.deleteWaypoints(path, waypointIds)
            }?.let {
                val what = listOfNotNull(
                    confirmation.waypoints.size.takeIf { it > 0 }?.let { n -> if (n == 1) "1 waypoint" else "$n waypoints" },
                    confirmation.routes.size.takeIf { it > 0 }?.let { n -> if (n == 1) "1 route" else "$n routes" },
                ).joinToString(" and ")
                _state.update { s ->
                    // The item being edited may be gone: deleted, or a route left with too few points.
                    val editedGone = when (val editor = s.editor) {
                        is NavigationEditor.EditWaypoint -> !editor.draft.isNew && (editor.draft.id in waypointIds || s.data?.waypoint(editor.draft.id) == null)
                        is NavigationEditor.EditRoute -> !editor.draft.isNew && (editor.draft.id in routeIds || s.routes.none { r -> r.id == editor.draft.id })
                        null -> false
                    }
                    s.copy(
                        editor = if (editedGone) null else s.editor,
                        checkedWaypoints = s.checkedWaypoints - waypointIds.toSet(),
                        checkedRoutes = s.checkedRoutes - routeIds.toSet(),
                        message = "Deleted $what from this computer. Push to devices to remove them from the phones too.",
                    )
                }
            }
        }
    }

    private fun pullFrom(device: UsbDevice) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, editor = null, message = null, error = null) }
            pull(device.id, _state.value.dbPath)
                .onSuccess { _state.update { it.copy(isBusy = false, message = "Copied the database from ${device.label}. The previous copy is in database/backups.") } }
                .onFailure { error -> _state.update { it.copy(isBusy = false, error = "Couldn't copy the database from ${device.label}: ${error.message}") } }
            reload()
        }
    }

    /** Each phone has its own USB link, so they are updated at the same time. */
    private fun pushTo(devices: List<UsbDevice>, note: String? = null) {
        val path = _state.value.dbPath
        viewModelScope.launch {
            _state.update { it.copy(sync = it.sync + devices.associate { d -> d.id to DeviceSync.Pushing }, message = note, error = null) }
            val results = coroutineScope { devices.map { device -> async { device to push(device.id, path) } }.awaitAll() }
            val failed = results.filter { it.second.isFailure }
            _state.update { state ->
                state.copy(
                    sync = state.sync + results.associate { (device, result) ->
                        device.id to result.fold({ DeviceSync.Pushed(now()) }, { DeviceSync.Failed(it.message ?: "Push failed.") })
                    },
                    message = if (failed.isEmpty()) "Waypoints and routes are on ${plural(devices.size)}. SmartNav reloads them within a few seconds." else null,
                    error = if (failed.isEmpty()) null else failed.joinToString(" ") { (device, result) -> "${device.label}: ${result.exceptionOrNull()?.message}" },
                )
            }
        }
    }

    /** Adds the ticked items to each phone's own database, which keeps everything else it has. */
    private fun pushSelectedTo(devices: List<UsbDevice>, note: String? = null) {
        val state = _state.value
        val waypoints = state.checkedWaypoints
        val routes = state.checkedRoutes
        viewModelScope.launch {
            _state.update { it.copy(sync = it.sync + devices.associate { d -> d.id to DeviceSync.Pushing }, message = note, error = null) }
            val results = coroutineScope {
                devices.map { device -> async { device to pushSelected(device.id, state.dbPath, waypoints, routes) } }.awaitAll()
            }
            val failed = results.filter { it.second.isFailure }
            _state.update { current ->
                current.copy(
                    sync = current.sync + results.associate { (device, result) ->
                        device.id to result.fold({ DeviceSync.Pushed(now()) }, { DeviceSync.Failed(it.message ?: "Push failed.") })
                    },
                    // Ticks stay after a failure, so the same items can be tried again.
                    checkedWaypoints = if (failed.isEmpty()) emptySet() else current.checkedWaypoints,
                    checkedRoutes = if (failed.isEmpty()) emptySet() else current.checkedRoutes,
                    message = results.filter { it.second.isSuccess }.takeIf { it.isNotEmpty() }
                        ?.joinToString(" ") { (device, result) -> "${device.label}: ${result.getOrThrow()}." },
                    error = if (failed.isEmpty()) null else failed.joinToString(" ") { (device, result) -> "${device.label}: ${result.exceptionOrNull()?.message}" },
                )
            }
        }
    }

    /** Runs a database change, then reloads. Returns its value, or null after showing why it failed. */
    private suspend fun <T> busy(action: suspend () -> Result<T>): T? {
        _state.update { it.copy(isBusy = true, message = null, error = null) }
        val result = action()
        reload()
        _state.update { it.copy(isBusy = false, error = result.exceptionOrNull()?.message ?: it.error) }
        return result.getOrNull()
    }

    private fun plural(count: Int) = if (count == 1) "1 device" else "$count devices"

    /** One after the highest <prefix><n> in use, or 1. */
    private fun nextSerial(names: List<String>, prefix: String): Int =
        names.mapNotNull { name -> name.takeIf { it.startsWith(prefix, ignoreCase = true) }?.drop(prefix.length)?.toIntOrNull() }.maxOrNull()?.plus(1) ?: 1

    companion object {
        /** SmartNav's names for waypoints and routes made on the map: WP_<n> and Route<n>. */
        const val WAYPOINT_PREFIX = "WP_"
        const val ROUTE_PREFIX = "Route"
    }
}

private fun String.toCoordinate(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** Six decimals: about 10 cm, as precise as a handheld GPS fix. */
private fun Double.coordinate(): String {
    val scaled = kotlin.math.round(this * 1_000_000).toLong()
    val sign = if (scaled < 0) "-" else ""
    val abs = kotlin.math.abs(scaled)
    return "$sign${abs / 1_000_000}.${(abs % 1_000_000).toString().padStart(6, '0')}"
}
