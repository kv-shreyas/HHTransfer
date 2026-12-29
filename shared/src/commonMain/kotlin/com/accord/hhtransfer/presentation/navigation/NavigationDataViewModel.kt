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
import com.accord.hhtransfer.domain.model.WaypointComparison
import com.accord.hhtransfer.domain.model.RouteComparison
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.usecase.CompareWaypointsUseCase
import com.accord.hhtransfer.domain.usecase.CompareRoutesUseCase
import com.accord.hhtransfer.domain.usecase.CopyNavigationFromDeviceUseCase
import com.accord.hhtransfer.domain.usecase.LoadDeviceNavigationUseCase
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
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_x_and_y
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.nav_waypoint_saved
import com.accord.hhtransfer.resources.nav_created_empty
import com.accord.hhtransfer.resources.nav_imported
import com.accord.hhtransfer.resources.nav_item_deleted
import com.accord.hhtransfer.resources.nav_queued_pushes
import com.accord.hhtransfer.resources.nav_deleted_local
import com.accord.hhtransfer.resources.nav_pulled
import com.accord.hhtransfer.resources.nav_pull_failed
import com.accord.hhtransfer.resources.nav_pushed
import com.accord.hhtransfer.resources.nav_device_line
import com.accord.hhtransfer.resources.nav_push_failed
import com.accord.hhtransfer.resources.nav_copied_from_device

/**
 * Waypoints and routes in the work directory's master smartnav.db. Edits are saved straight into it;
 * pushing replaces the database on the target devices with it. The desktop copy is the master.
 */
class NavigationDataViewModel(
    private val repository: NavigationDataRepository,
    private val push: PushNavigationDatabaseUseCase,
    private val pushSelected: PushSelectedNavigationUseCase,
    private val pull: PullNavigationDatabaseUseCase,
    private val pathPicker: LocalPathPicker,
    /** The Transfers screen's queue, to tell when a device is already busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
    /** Reads a device's waypoints, to view them and compare; null leaves devices out of the Waypoints list. */
    private val loadDevice: LoadDeviceNavigationUseCase? = null,
    private val copyFromDevice: CopyNavigationFromDeviceUseCase? = null,
    private val compare: CompareWaypointsUseCase = CompareWaypointsUseCase(),
    private val compareRoutes: CompareRoutesUseCase = CompareRoutesUseCase(),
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
                        comparisons = compareAll(data.waypoints, state.deviceCopies),
                        routeComparisons = compareAllRoutes(data, state.deviceCopies),
                    )
                }
            }
            .onFailure { error ->
                val missing = error is HostError.NoDatabase
                _state.update {
                    it.copy(
                        data = if (missing) NavigationData(emptyList(), emptyList()) else null, hasDatabase = false, isLoading = false,
                        error = if (missing) null else error.toUiText(),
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

    fun sortBy(sort: WaypointSort) = _state.update { it.copy(sort = sort) }

    fun filterDevices(filter: DeviceFilter) = _state.update { it.copy(deviceFilter = filter) }

    // ---- Devices' waypoints

    /**
     * Shows a device's waypoints, read-only, or this computer's again ([deviceId] null). A device not read
     * yet is read now. The waypoint being edited is closed: a device's list can't be edited.
     */
    fun viewSource(deviceId: String?) {
        if (deviceId != null && loadDevice == null) return
        _state.update {
            it.copy(
                source = deviceId, checkedDeviceWaypoints = emptySet(), selectedDeviceWaypointId = null, checkedDeviceRoutes = emptySet(), selectedDeviceRouteId = null,
                editor = if (deviceId == null) it.editor else null,
            )
        }
        if (deviceId != null && _state.value.deviceCopies[deviceId] !is DeviceCopy.Read) readDevice(deviceId)
    }

    /** Reads (again) a device's waypoints, to view them and to compare them with this computer's. */
    fun readDevice(deviceId: String) {
        val load = loadDevice ?: return
        if (_state.value.deviceCopies[deviceId] == DeviceCopy.Reading) return
        _state.update { it.copy(deviceCopies = it.deviceCopies + (deviceId to DeviceCopy.Reading)) }
        viewModelScope.launch {
            val copy = load(deviceId).fold({ DeviceCopy.Read(it, now()) }, { DeviceCopy.Failed(it.toUiText()) })
            _state.update { state ->
                val copies = state.deviceCopies + (deviceId to copy)
                state.copy(
                    deviceCopies = copies,
                    comparisons = compareAll(state.waypoints, copies),
                    routeComparisons = state.data?.let { data -> compareAllRoutes(data, copies) }.orEmpty(),
                    // Ticks and the waypoint shown were by the old copy's ids.
                    checkedDeviceWaypoints = if (state.source == deviceId) emptySet() else state.checkedDeviceWaypoints,
                    selectedDeviceWaypointId = if (state.source == deviceId) null else state.selectedDeviceWaypointId,
                    checkedDeviceRoutes = if (state.source == deviceId) emptySet() else state.checkedDeviceRoutes,
                    selectedDeviceRouteId = if (state.source == deviceId) null else state.selectedDeviceRouteId,
                )
            }
        }
    }

    /** Forgets devices that are no longer connected, so nothing is compared with a device that's gone. */
    fun keepDevices(connected: Set<String>) = _state.update { state ->
        if (state.deviceCopies.keys.all { it in connected } && (state.source == null || state.source in connected)) return@update state
        val copies = state.deviceCopies.filterKeys { it in connected }
        val gone = state.source != null && state.source !in connected
        state.copy(
            deviceCopies = copies,
            comparisons = state.comparisons.filterKeys { it in connected },
            routeComparisons = state.routeComparisons.filterKeys { it in connected },
            checkedDeviceRoutes = if (gone) emptySet() else state.checkedDeviceRoutes,
            selectedDeviceRouteId = if (gone) null else state.selectedDeviceRouteId,
            source = if (gone) null else state.source,
            checkedDeviceWaypoints = if (gone) emptySet() else state.checkedDeviceWaypoints,
            selectedDeviceWaypointId = if (gone) null else state.selectedDeviceWaypointId,
        )
    }

    fun selectDeviceWaypoint(id: Long?) = _state.update { it.copy(selectedDeviceWaypointId = id) }

    fun toggleDeviceWaypointChecked(id: Long) = _state.update {
        it.copy(checkedDeviceWaypoints = if (id in it.checkedDeviceWaypoints) it.checkedDeviceWaypoints - id else it.checkedDeviceWaypoints + id)
    }

    fun checkAllDeviceWaypoints() = _state.update { it.copy(checkedDeviceWaypoints = it.checkedDeviceWaypoints + it.visibleDeviceWaypoints.map { w -> w.id }) }

    fun clearDeviceChecked() = _state.update { it.copy(checkedDeviceWaypoints = emptySet()) }

    fun selectDeviceRoute(id: Long?) = _state.update { it.copy(selectedDeviceRouteId = id) }

    fun toggleDeviceRouteChecked(id: Long) = _state.update {
        it.copy(checkedDeviceRoutes = if (id in it.checkedDeviceRoutes) it.checkedDeviceRoutes - id else it.checkedDeviceRoutes + id)
    }

    fun checkAllDeviceRoutes() = _state.update { it.copy(checkedDeviceRoutes = it.checkedDeviceRoutes + it.visibleDeviceRoutes.map { r -> r.id }) }

    fun clearDeviceRoutesChecked() = _state.update { it.copy(checkedDeviceRoutes = emptySet()) }

    fun sortRoutesBy(sort: RouteSort) = _state.update { it.copy(routeSort = sort) }

    fun filterRouteDistance(distance: RouteDistance) = _state.update { it.copy(routeDistance = distance) }

    /** Turns the route being edited round: the last point becomes the first. */
    fun reverseRoute() = updateRouteDraft { it.copy(stops = it.stops.reversed()) }

    /**
     * Adds the device's [waypointIds] (by default those ticked, or all of them when none is) to this
     * computer's database. Same names are updated; everything else here stays.
     */
    fun copyFromDevice(device: UsbDevice, waypointIds: Set<Long>? = null) {
        val copyIn = copyFromDevice ?: return
        val state = _state.value
        val read = state.deviceCopies[device.id] as? DeviceCopy.Read ?: return
        if (!state.hasDatabase) return
        val ids = waypointIds ?: state.checkedDeviceWaypoints.ifEmpty { read.navigation.data.waypoints.map { it.id }.toSet() }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            busy { copyIn(read.navigation.path, state.dbPath, ids) }?.let { summary ->
                _state.update { it.copy(checkedDeviceWaypoints = emptySet(), message = uiText(Res.string.nav_copied_from_device, summary.toUiText(), device.label)) }
            }
        }
    }

    /**
     * Adds the device's [routeIds] (by default those ticked, or all of them when none is) to this
     * computer's database, with their waypoints. Same names are updated; everything else here stays.
     */
    fun copyRoutesFromDevice(device: UsbDevice, routeIds: Set<Long>? = null) {
        val copyIn = copyFromDevice ?: return
        val state = _state.value
        val read = state.deviceCopies[device.id] as? DeviceCopy.Read ?: return
        if (!state.hasDatabase) return
        val ids = routeIds ?: state.checkedDeviceRoutes.ifEmpty { read.navigation.data.routes.map { it.id }.toSet() }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            busy { copyIn(read.navigation.path, state.dbPath, emptyList(), ids) }?.let { summary ->
                _state.update { it.copy(checkedDeviceRoutes = emptySet(), message = uiText(Res.string.nav_copied_from_device, summary.toUiText(), device.label)) }
            }
        }
    }

    private fun compareAllRoutes(local: NavigationData, copies: Map<String, DeviceCopy>): Map<String, Map<Long, RouteComparison>> =
        copies.mapNotNull { (id, copy) -> (copy as? DeviceCopy.Read)?.let { id to compareRoutes(local, it.navigation.data) } }.toMap()

    private fun compareAll(local: List<Waypoint>, copies: Map<String, DeviceCopy>): Map<String, Map<Long, WaypointComparison>> =
        copies.mapNotNull { (id, copy) -> (copy as? DeviceCopy.Read)?.let { id to compare(local, it.navigation.data.waypoints) } }.toMap()

    /** Opens a route for editing on the Routes tab, as a waypoint's "In routes" list links to it. */
    fun openRoute(id: Long) {
        _state.update { it.copy(tab = NavigationTab.Routes, query = "") }
        editRoute(id)
    }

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
            _state.update { it.copy(error = problem.toUiText()) }
            return
        }
        val point = draft.point!!
        val waypoint = Waypoint(
            id = draft.id, name = draft.name.trim(), latitude = point.latitude, longitude = point.longitude, altitude = draft.altitude.toCoordinate() ?: 0.0,
            category = draft.category, subCategory = draft.subCategory, note = draft.note.trim().ifEmpty { null }, timeStamp = draft.timeStamp, isOnMap = draft.isOnMap,
        )
        viewModelScope.launch {
            busy { repository.saveWaypoint(_state.value.dbPath, waypoint) }?.let { saved ->
                _state.update { it.copy(editor = null, selectedWaypointId = saved.id, message = uiText(Res.string.nav_waypoint_saved, saved.name)) }
            }
        }
    }

    /** What stops the draft from being saved, checked the way SmartNav checks it; null if nothing. */
    fun waypointProblem(draft: WaypointDraft): ValidationProblem? =
        NavigationRules.nameProblem(draft.name, _state.value.takenWaypointNames(draft.id))
            ?: NavigationRules.coordinateProblem(draft.latitude.toCoordinate(), draft.longitude.toCoordinate())
            ?: if (draft.altitude.isNotBlank() && draft.altitude.toCoordinate() == null) ValidationProblem.AltitudeNotNumber(optional = true) else null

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

    fun routeProblem(draft: RouteDraft): ValidationProblem? =
        NavigationRules.nameProblem(draft.name, _state.value.takenRouteNames(draft.id)) ?: NavigationRules.routeProblem(draft.stops)

    fun saveRoute() {
        val draft = (_state.value.editor as? NavigationEditor.EditRoute)?.draft ?: return
        routeProblem(draft)?.let { problem ->
            _state.update { it.copy(error = problem.toUiText()) }
            return
        }
        val route = NavRoute(id = draft.id, name = draft.name.trim(), waypointIds = emptyList(), note = draft.note.trim().ifEmpty { null }, timeStamp = draft.timeStamp, isOnMap = draft.isOnMap)
        viewModelScope.launch {
            busy { repository.saveRoute(_state.value.dbPath, route, draft.stops) }?.let { saved ->
                _state.update { it.copy(editor = null, selectedRouteId = saved.id, message = uiText(Res.string.nav_waypoint_saved, saved.name)) }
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
                .onSuccess { _state.update { it.copy(isBusy = false, message = uiText(Res.string.nav_created_empty)) } }
                .onFailure { error -> _state.update { it.copy(isBusy = false, error = error.toUiText()) } }
            reload()
        }
    }

    /** Uses a smartnav.db from elsewhere on this computer as the master copy. */
    fun importFromDisk() {
        viewModelScope.launch {
            val picked = pathPicker.pickFile() ?: return@launch
            busy { repository.importDatabase(picked.path, _state.value.dbPath, deleteSource = false) }?.let {
                _state.update { it.copy(message = uiText(Res.string.nav_imported, picked.name)) }
            }
        }
    }

    /** Copies a device's database to this computer; asks first when that would replace one. */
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
                    waypointIds = state.checkedWaypoints,
                    routeIds = state.checkedRoutes,
                ),
            )
        }
    }

    /**
     * Sends from the Send dialog, which is itself the confirmation. Add and update sends the ticked
     * waypoints (on the Routes tab, routes with their waypoints), or all of them when none is ticked;
     * Replace everything sends the database.
     */
    fun send(devices: List<UsbDevice>, mode: SendMode) {
        val state = _state.value
        val data = state.data ?: return
        if (devices.isEmpty() || !state.hasDatabase || state.isBusy) return
        val push = when (mode) {
            SendMode.ReplaceEverything -> NavigationConfirmation.PushToDevices(devices)
            SendMode.AddAndUpdate -> if (state.tab == NavigationTab.Routes) {
                val ids = state.checkedRoutes.ifEmpty { data.routes.map { it.id }.toSet() }
                NavigationConfirmation.PushSelected(
                    devices,
                    waypoints = emptyList(),
                    routes = data.routes.filter { it.id in ids }.map { it.name },
                    broughtAlong = emptyList(),
                    routeIds = ids,
                )
            } else {
                val ids = state.checkedWaypoints.ifEmpty { data.waypoints.map { it.id }.toSet() }
                NavigationConfirmation.PushSelected(
                    devices,
                    waypoints = data.waypoints.filter { it.id in ids }.map { it.name },
                    routes = emptyList(),
                    broughtAlong = emptyList(),
                    waypointIds = ids,
                )
            }
        }
        val busy = devices.filter { isTransferring(it) }
        if (busy.isEmpty()) {
            startPush(push, queuedBehind = emptyList())
        } else {
            _state.update { it.copy(confirmation = NavigationConfirmation.TransferInProgress(busy.map { d -> d.label }, push)) }
        }
    }

    fun confirm(accept: Boolean) {
        val confirmation = _state.value.confirmation ?: return
        _state.update { it.copy(confirmation = null) }
        if (!accept) return
        when (confirmation) {
            is NavigationConfirmation.DeleteWaypoint -> viewModelScope.launch {
                busy { repository.deleteWaypoints(_state.value.dbPath, listOf(confirmation.waypoint.id)) }?.let {
                    _state.update { s -> s.copy(editor = null, selectedWaypointId = null, message = uiText(Res.string.nav_item_deleted, confirmation.waypoint.name)) }
                }
            }
            is NavigationConfirmation.DeleteRoute -> viewModelScope.launch {
                busy { repository.deleteRoutes(_state.value.dbPath, listOf(confirmation.route.id)) }?.let {
                    _state.update { s -> s.copy(editor = null, selectedRouteId = null, message = uiText(Res.string.nav_item_deleted, confirmation.route.name)) }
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
        val note = if (queuedBehind.isEmpty()) null else uiText(Res.string.nav_queued_pushes, queuedBehind.joinToString())
        when (push) {
            is NavigationConfirmation.PushToDevices -> pushTo(push.devices, note)
            is NavigationConfirmation.PushSelected -> pushSelectedTo(
                push.devices,
                // A push without ids sends what is ticked.
                waypoints = if (push.waypointIds.isEmpty() && push.routeIds.isEmpty()) _state.value.checkedWaypoints else push.waypointIds,
                routes = if (push.waypointIds.isEmpty() && push.routeIds.isEmpty()) _state.value.checkedRoutes else push.routeIds,
                note = note,
            )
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
                val waypoints = confirmation.waypoints.size.takeIf { it > 0 }?.let { n -> uiPlural(Res.plurals.count_waypoint, n) }
                val routes = confirmation.routes.size.takeIf { it > 0 }?.let { n -> uiPlural(Res.plurals.count_route, n) }
                val what = if (waypoints != null && routes != null) uiText(Res.string.common_x_and_y, waypoints, routes) else waypoints ?: routes ?: UiText.Raw("")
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
                        message = uiText(Res.string.nav_deleted_local, what),
                    )
                }
            }
        }
    }

    private fun pullFrom(device: UsbDevice) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, editor = null, message = null, error = null) }
            pull(device.id, _state.value.dbPath)
                .onSuccess { _state.update { it.copy(isBusy = false, message = uiText(Res.string.nav_pulled, device.label)) } }
                .onFailure { error -> _state.update { it.copy(isBusy = false, error = uiText(Res.string.nav_pull_failed, device.label, error.toUiText())) } }
            reload()
        }
    }

    /** Each device has its own USB link, so they are updated at the same time. */
    private fun pushTo(devices: List<UsbDevice>, note: UiText? = null) {
        val path = _state.value.dbPath
        viewModelScope.launch {
            _state.update { it.copy(sync = it.sync + devices.associate { d -> d.id to DeviceSync.Pushing }, message = note, error = null) }
            val results = coroutineScope { devices.map { device -> async { device to push(device.id, path) } }.awaitAll() }
            val failed = results.filter { it.second.isFailure }
            _state.update { state ->
                state.copy(
                    sync = state.sync + results.associate { (device, result) ->
                        device.id to result.fold({ DeviceSync.Pushed(now()) }, { DeviceSync.Failed(it.toUiText(Res.string.nav_push_failed)) })
                    },
                    message = if (failed.isEmpty()) uiText(Res.string.nav_pushed, plural(devices.size)) else null,
                    error = if (failed.isEmpty()) null else perDevice(failed) { it.exceptionOrNull()?.toUiText() },
                )
            }
            rereadAfterPush(results.filter { it.second.isSuccess }.map { it.first })
        }
    }

    /** Adds the ticked items to each device's own database, which keeps everything else it has. */
    private fun pushSelectedTo(devices: List<UsbDevice>, waypoints: Set<Long>, routes: Set<Long>, note: UiText? = null) {
        val state = _state.value
        viewModelScope.launch {
            _state.update { it.copy(sync = it.sync + devices.associate { d -> d.id to DeviceSync.Pushing }, message = note, error = null) }
            val results = coroutineScope {
                devices.map { device -> async { device to pushSelected(device.id, state.dbPath, waypoints, routes) } }.awaitAll()
            }
            val failed = results.filter { it.second.isFailure }
            _state.update { current ->
                current.copy(
                    sync = current.sync + results.associate { (device, result) ->
                        device.id to result.fold({ DeviceSync.Pushed(now()) }, { DeviceSync.Failed(it.toUiText(Res.string.nav_push_failed)) })
                    },
                    // Ticks stay after a failure, so the same items can be tried again.
                    checkedWaypoints = if (failed.isEmpty()) emptySet() else current.checkedWaypoints,
                    checkedRoutes = if (failed.isEmpty()) emptySet() else current.checkedRoutes,
                    message = results.filter { it.second.isSuccess }.takeIf { it.isNotEmpty() }
                        ?.let { pushed -> perDevice(pushed) { it.getOrNull()?.toUiText() } },
                    error = if (failed.isEmpty()) null else perDevice(failed) { it.exceptionOrNull()?.toUiText() },
                )
            }
            rereadAfterPush(results.filter { it.second.isSuccess }.map { it.first })
        }
    }

    /** A device read before a push is read again, so the list compares with what it has now. */
    private fun rereadAfterPush(pushed: List<UsbDevice>) {
        pushed.filter { it.id in _state.value.deviceCopies }.forEach { readDevice(it.id) }
    }

    /** Runs a database change, then reloads. Returns its value, or null after showing why it failed. */
    private suspend fun <T> busy(action: suspend () -> Result<T>): T? {
        _state.update { it.copy(isBusy = true, message = null, error = null) }
        val result = action()
        reload()
        _state.update { it.copy(isBusy = false, error = result.exceptionOrNull()?.toUiText() ?: it.error) }
        return result.getOrNull()
    }

    private fun plural(count: Int): UiText = uiPlural(Res.plurals.count_device, count)

    /** One "Device: what happened." per device, as one line. */
    private fun <T> perDevice(results: List<Pair<UsbDevice, Result<T>>>, what: (Result<T>) -> UiText?): UiText =
        UiText.Joined(results.map { (device, result) -> uiText(Res.string.nav_device_line, device.label, what(result) ?: "") })

    /** One after the highest <prefix><n> in use, or 1. */
    private fun nextSerial(names: List<String>, prefix: String): Int =
        names.mapNotNull { name -> name.takeIf { it.startsWith(prefix, ignoreCase = true) }?.drop(prefix.length)?.toIntOrNull() }.maxOrNull()?.plus(1) ?: 1

    companion object {
        /** SmartNav's names for waypoints and routes made on the map: WP_<n> and Route<n>. */
        const val WAYPOINT_PREFIX = "WP_"
        const val ROUTE_PREFIX = "Route"
    }
}
