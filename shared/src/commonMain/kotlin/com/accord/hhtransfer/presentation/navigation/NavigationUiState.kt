package com.accord.hhtransfer.presentation.navigation

import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteComparison
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.WaypointComparison
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.common.UiText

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
        /** What is sent, by id: the ticked items when empty. */
        val waypointIds: Set<Long> = emptySet(),
        val routeIds: Set<Long> = emptySet(),
    ) : NavigationConfirmation

    /**
     * A push was confirmed, but [busy] devices (by label) are already transferring. Adding it to the
     * queue runs [push] anyway: it waits its turn on each device's link and starts once that device's
     * transfer is done.
     */
    data class TransferInProgress(val busy: List<String>, val push: NavigationConfirmation) : NavigationConfirmation
}

sealed interface DeviceSync {
    data object Pushing : DeviceSync
    data class Pushed(val atEpochMs: Long) : DeviceSync
    data class Failed(val reason: UiText) : DeviceSync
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
    /** Ticked in the lists, for pushing only these to the devices. */
    val checkedWaypoints: Set<Long> = emptySet(),
    val checkedRoutes: Set<Long> = emptySet(),
    val confirmation: NavigationConfirmation? = null,
    val sync: Map<String, DeviceSync> = emptyMap(),
    val message: UiText? = null,
    val error: UiText? = null,
    /** Whose waypoints the Waypoints list shows: this computer's when null, else that device's, read-only. */
    val source: String? = null,
    /** The devices read so far, by device id. */
    val deviceCopies: Map<String, DeviceCopy> = emptyMap(),
    /** For each device read, by device id: how each of this computer's waypoints (by id) stands there. */
    val comparisons: Map<String, Map<Long, WaypointComparison>> = emptyMap(),
    /** Ticked in a device's list, by that device's ids, to copy to this computer. */
    val checkedDeviceWaypoints: Set<Long> = emptySet(),
    /** The device's waypoint shown, read-only, beside the map. */
    val selectedDeviceWaypointId: Long? = null,
    val sort: WaypointSort = WaypointSort.NameAscending,
    val deviceFilter: DeviceFilter = DeviceFilter.Any,
    /** For each device read, by device id: how each of this computer's routes (by id) stands there. */
    val routeComparisons: Map<String, Map<Long, RouteComparison>> = emptyMap(),
    /** Ticked in a device's route list, by that device's ids, to copy to this computer. */
    val checkedDeviceRoutes: Set<Long> = emptySet(),
    /** The device's route shown, read-only, beside the map. */
    val selectedDeviceRouteId: Long? = null,
    val routeSort: RouteSort = RouteSort.NameAscending,
    val routeDistance: RouteDistance = RouteDistance.Any,
) {
    val waypoints: List<Waypoint> get() = data?.waypoints.orEmpty()
    val routes: List<NavRoute> get() = data?.routes.orEmpty()

    val visibleWaypoints: List<Waypoint>
        get() = waypoints.filter { matchesSearch(it) && matchesDevices(comparisons.values.map { m -> m[it.id]?.match }) }.sortedFor(sort)

    /** The device being viewed, once read. */
    val sourceCopy: DeviceCopy.Read? get() = source?.let { deviceCopies[it] as? DeviceCopy.Read }

    val deviceWaypoints: List<Waypoint> get() = sourceCopy?.navigation?.data?.waypoints.orEmpty()

    val visibleDeviceWaypoints: List<Waypoint> get() = deviceWaypoints.filter(::matchesSearch).sortedFor(sort)

    val selectedDeviceWaypoint: Waypoint? get() = selectedDeviceWaypointId?.let { sourceCopy?.navigation?.data?.waypoint(it) }

    private fun matchesSearch(waypoint: Waypoint): Boolean =
        (categoryFilter == null || waypoint.category == categoryFilter) && waypoint.name.contains(query.trim(), ignoreCase = true)

    /** [found] is how the item stands on each device read (null where it couldn't be compared). */
    private fun matchesDevices(found: List<WaypointMatch?>): Boolean {
        if (deviceFilter == DeviceFilter.Any || found.isEmpty()) return true
        val matches = found.filterNotNull()
        return when (deviceFilter) {
            DeviceFilter.Any -> true
            DeviceFilter.Differs -> WaypointMatch.Differs in matches
            DeviceFilter.Missing -> WaypointMatch.Missing in matches
            DeviceFilter.Same -> matches.isNotEmpty() && matches.all { it == WaypointMatch.Same }
        }
    }

    val visibleRoutes: List<NavRoute>
        get() = routes.filter { matchesRouteSearch(it) && matchesDevices(routeComparisons.values.map { m -> m[it.id]?.match }) }.sortedRoutes(routeSort)

    val deviceRoutes: List<NavRoute> get() = sourceCopy?.navigation?.data?.routes.orEmpty()

    val visibleDeviceRoutes: List<NavRoute> get() = deviceRoutes.filter(::matchesRouteSearch).sortedRoutes(routeSort)

    val selectedDeviceRoute: NavRoute? get() = selectedDeviceRouteId?.let { id -> deviceRoutes.firstOrNull { it.id == id } }

    private fun matchesRouteSearch(route: NavRoute): Boolean =
        route.name.contains(query.trim(), ignoreCase = true) && route.distanceMeters >= routeDistance.fromMeters && route.distanceMeters < routeDistance.belowMeters

    val isPushing: Boolean get() = sync.values.any { it is DeviceSync.Pushing }

    val checkedCount: Int get() = checkedWaypoints.size + checkedRoutes.size

    /** The points of the route being edited, for the map and the distance. Points not saved yet are included. */
    fun draftPoints(draft: RouteDraft): List<GeoPoint> = draft.stops.mapNotNull { stop ->
        when (stop) {
            is RouteStop.Existing -> data?.waypoint(stop.waypointId)?.point
            is RouteStop.NewPoint -> stop.point
        }
    }

    /**
     * What each point of the route being edited is called: a waypoint's own name (null if it was
     * deleted), or for a point placed on the map the RWP_<n> it will be saved as.
     */
    fun draftPointNames(draft: RouteDraft): List<String?> =
        NavigationRules.routePointNames(draft.stops, waypoints.map { it.name }) { id -> data?.waypoint(id)?.name }

    /** The RWP_<n> the next point placed on the map will be named. */
    fun nextDraftPointName(draft: RouteDraft): String =
        NavigationRules.routePointName(NavigationRules.nextRoutePointNumber(waypoints.map { it.name } + draftPointNames(draft).filterNotNull()))

    /** Names of existing waypoints, other than the one being edited, for the duplicate check. */
    fun takenWaypointNames(exceptId: Long): List<String> = waypoints.filter { it.id != exceptId }.map { it.name }

    fun takenRouteNames(exceptId: Long): List<String> = routes.filter { it.id != exceptId }.map { it.name }
}

internal fun String.toCoordinate(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** Six decimals: about 10 cm, as precise as a handheld GPS fix. */
internal fun Double.coordinate(): String {
    val scaled = kotlin.math.round(this * 1_000_000).toLong()
    val sign = if (scaled < 0) "-" else ""
    val abs = kotlin.math.abs(scaled)
    return "$sign${abs / 1_000_000}.${(abs % 1_000_000).toString().padStart(6, '0')}"
}

private fun List<Waypoint>.sortedFor(sort: WaypointSort): List<Waypoint> = when (sort) {
    WaypointSort.NameAscending -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    WaypointSort.NameDescending -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name })
    WaypointSort.Newest -> sortedByDescending { it.timeStamp }
}

private fun List<NavRoute>.sortedRoutes(sort: RouteSort): List<NavRoute> = when (sort) {
    RouteSort.NameAscending -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    RouteSort.NameDescending -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name })
    RouteSort.MostPoints -> sortedByDescending { it.waypointIds.size }
    RouteSort.Farthest -> sortedByDescending { it.distanceMeters }
}
