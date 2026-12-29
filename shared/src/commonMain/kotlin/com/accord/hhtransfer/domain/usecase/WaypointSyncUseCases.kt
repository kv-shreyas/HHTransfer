package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.DeviceNavigation
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.RouteComparison
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointComparison
import com.accord.hhtransfer.domain.model.WaypointDifference
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import kotlin.math.abs

/**
 * Reads a device's waypoints and routes: its smartnav.db is copied to [cacheRoot] and opened from
 * there. The device is not changed. [cacheRoot] is the Waypoints page's own, apart from Device
 * management's, whose copies may hold edits not saved yet.
 */
class LoadDeviceNavigationUseCase(
    private val fetch: FetchDeviceDatabaseUseCase,
    private val database: NavigationDataRepository,
    private val cacheRoot: String,
) {
    suspend operator fun invoke(deviceId: String): Result<DeviceNavigation> {
        val path = fetch(deviceId, cacheRoot).getOrElse { return Result.failure(it) }
        return database.load(path).map { DeviceNavigation(deviceId, path, it) }
    }
}

/**
 * How each of this computer's waypoints stands on a device: the same, different, or not there at all.
 * They are matched by name, ignoring case, as a push matches them.
 */
class CompareWaypointsUseCase {
    /** Keyed by the id of each of [local]. */
    operator fun invoke(local: List<Waypoint>, device: List<Waypoint>): Map<Long, WaypointComparison> {
        val byName = device.associateBy { it.name.trim().lowercase() }
        return local.associate { it.id to compare(it, byName[it.name.trim().lowercase()]) }
    }

    private fun compare(local: Waypoint, other: Waypoint?): WaypointComparison {
        other ?: return WaypointComparison(WaypointMatch.Missing)
        val differences = buildSet {
            if (abs(local.latitude - other.latitude) > COORDINATE || abs(local.longitude - other.longitude) > COORDINATE) add(WaypointDifference.Position)
            if (abs(local.altitude - other.altitude) > ALTITUDE) add(WaypointDifference.Altitude)
            if (local.category != other.category || local.subCategory != other.subCategory) add(WaypointDifference.Symbol)
            if (local.note.orEmpty().trim() != other.note.orEmpty().trim()) add(WaypointDifference.Note)
        }
        return WaypointComparison(if (differences.isEmpty()) WaypointMatch.Same else WaypointMatch.Differs, differences)
    }

    private companion object {
        /** Coordinates are saved to six decimals, so anything closer is the same place. */
        const val COORDINATE = 0.000_001
        const val ALTITUDE = 0.05
    }
}

/**
 * Adds waypoints and routes from a device's copy ([devicePath]) to this computer's database ([dbPath]).
 * A route brings its waypoints. Those with a name already here update it; everything else here stays.
 */
class CopyNavigationFromDeviceUseCase(private val database: NavigationDataRepository) {
    suspend operator fun invoke(devicePath: String, dbPath: String, waypointIds: Collection<Long>, routeIds: Collection<Long> = emptyList()): Result<MergeSummary> =
        database.mergeInto(devicePath, dbPath, waypointIds, routeIds)
}

/**
 * How each of this computer's routes stands on a device, matched by name ignoring case. A route is the
 * same when its points, in order, have the same names and places there.
 */
class CompareRoutesUseCase {
    /** Keyed by the id of each of [local]'s routes. */
    operator fun invoke(local: NavigationData, device: NavigationData): Map<Long, RouteComparison> {
        val byName = device.routes.associateBy { it.name.trim().lowercase() }
        return local.routes.associate { route ->
            val other = byName[route.name.trim().lowercase()]
            route.id to if (other == null) RouteComparison(WaypointMatch.Missing) else compare(local.pointsOf(route), device.pointsOf(other))
        }
    }

    private fun compare(points: List<Waypoint>, other: List<Waypoint>): RouteComparison {
        val differing = points.zip(other).count { (a, b) -> !samePoint(a, b) } + abs(points.size - other.size)
        return RouteComparison(if (differing == 0) WaypointMatch.Same else WaypointMatch.Differs, differing)
    }

    private fun samePoint(a: Waypoint, b: Waypoint): Boolean =
        a.name.trim().equals(b.name.trim(), ignoreCase = true) && abs(a.latitude - b.latitude) <= COORDINATE && abs(a.longitude - b.longitude) <= COORDINATE

    private companion object {
        const val COORDINATE = 0.000_001
    }
}
