package com.accord.hhtransfer.domain.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A waypoint as SmartNav stores it in smartnav.db. [id] is 0 for one that isn't saved yet. */
data class Waypoint(
    val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val category: WaypointCategory = WaypointCategory.Building,
    val subCategory: String? = category.subCategories.first(),
    val note: String? = null,
    val timeStamp: Long = 0,
    val isOnMap: Boolean = false,
) {
    val point: GeoPoint get() = GeoPoint(latitude, longitude)
}

/** A route: an ordered list of existing waypoints. [distanceMeters] is what SmartNav shows. */
data class NavRoute(
    val id: Long = 0,
    val name: String,
    val waypointIds: List<Long>,
    val distanceMeters: Double = 0.0,
    val note: String? = null,
    val timeStamp: Long = 0,
    val isOnMap: Boolean = false,
)

/** One point of a route being edited: a waypoint already saved, or a new point placed on the map. */
sealed interface RouteStop {
    data class Existing(val waypointId: Long) : RouteStop
    data class NewPoint(val point: GeoPoint) : RouteStop
}

data class NavigationData(val waypoints: List<Waypoint>, val routes: List<NavRoute>) {
    private val byId: Map<Long, Waypoint> by lazy { waypoints.associateBy { it.id } }

    fun waypoint(id: Long): Waypoint? = byId[id]

    fun routesUsing(waypointId: Long): List<NavRoute> = routes.filter { waypointId in it.waypointIds }

    fun pointsOf(route: NavRoute): List<Waypoint> = route.waypointIds.mapNotNull(byId::get)
}

private fun icons(prefix: String, last: Int) = (0..last).map { prefix + it.toString().padStart(2, '0') }

/**
 * SmartNav's eight waypoint categories (Category.kt) and the icons each offers (SubCategory.kt).
 * [id] is what the Category column holds; subcategories are stored by name.
 */
enum class WaypointCategory(val id: Int, val subCategories: List<String>) {
    Building(1, icons("Building", 5)),
    Civic(2, icons("Civic", 4)),
    Education(3, icons("Education", 5)),
    Emergency(4, icons("Emergency", 5)),
    Food(5, icons("Food", 4)),
    Sports(6, icons("Sports", 5)),
    Others(7, icons("Others", 5)),
    Worship(8, icons("Worship", 2)),
    ;

    companion object {
        fun of(id: Int): WaypointCategory = entries.firstOrNull { it.id == id } ?: Building
    }
}

/** The rules SmartNav applies, so what the desktop saves is something SmartNav would have saved. */
object NavigationRules {
    /** SmartNav's GeoUtils.distanceHaversine. */
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    const val MIN_ROUTE_POINTS = 2
    const val MAX_ROUTE_POINTS = 60
    const val MAX_NAME_LENGTH = 30

    /** Map-placed route points are named RWP_<n>, like SmartNav's Constants.RouteCreation. */
    const val ROUTE_POINT_PREFIX = "RWP_"
    /** SmartNav gives map-placed route points Category 1 and this icon. */
    const val ROUTE_POINT_SUBCATEGORY = "Building01"

    fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val dLat = (to.latitude - from.latitude).toRadians()
        val dLon = (to.longitude - from.longitude).toRadians()
        val a = sin(dLat / 2).pow(2) + cos(from.latitude.toRadians()) * cos(to.latitude.toRadians()) * sin(dLon / 2).pow(2)
        return EARTH_RADIUS_METERS * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /** The route's length: straight lines from point to point, in order, as SmartNav measures it. */
    fun routeDistance(points: List<GeoPoint>): Double = points.zipWithNext { a, b -> distanceMeters(a, b) }.sum()

    /** Why a waypoint or route name can't be used, or null if it can. Names are unique ignoring case. */
    fun nameProblem(name: String, takenNames: Collection<String>): ValidationProblem? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationProblem.NameBlank
            trimmed.length > MAX_NAME_LENGTH -> ValidationProblem.NameTooLong(MAX_NAME_LENGTH)
            takenNames.any { it.equals(trimmed, ignoreCase = true) } -> ValidationProblem.NameTaken(trimmed)
            else -> null
        }
    }

    /** Why a route's points can't be saved, or null if they can. A waypoint can be in a route once. */
    fun routeProblem(stops: List<RouteStop>): ValidationProblem? {
        val existing = stops.filterIsInstance<RouteStop.Existing>().map { it.waypointId }
        return when {
            stops.size < MIN_ROUTE_POINTS -> ValidationProblem.RouteTooFewPoints(MIN_ROUTE_POINTS)
            stops.size > MAX_ROUTE_POINTS -> ValidationProblem.RouteTooManyPoints(MAX_ROUTE_POINTS)
            existing.size != existing.toSet().size -> ValidationProblem.RouteRepeatsWaypoint
            else -> null
        }
    }

    fun coordinateProblem(latitude: Double?, longitude: Double?): ValidationProblem? = when {
        latitude == null || longitude == null -> ValidationProblem.CoordinatesMissing
        latitude !in -90.0..90.0 -> ValidationProblem.LatitudeOutOfRange
        longitude !in -180.0..180.0 -> ValidationProblem.LongitudeOutOfRange
        else -> null
    }

    /** The next free RWP_<n> number: one after the highest already used. */
    fun nextRoutePointNumber(names: Collection<String>): Int =
        names.mapNotNull { it.takeIf { n -> n.startsWith(ROUTE_POINT_PREFIX, ignoreCase = true) }?.drop(ROUTE_POINT_PREFIX.length)?.toIntOrNull() }
            .maxOrNull()?.plus(1) ?: 0

    /**
     * The name each of [stops] has, or gets when saved: a saved waypoint keeps its own ([nameOf]; null
     * when it was deleted), and each point placed on the map takes the next RWP_<n> after those in
     * [takenNames], in the route's order.
     */
    fun routePointNames(stops: List<RouteStop>, takenNames: Collection<String>, nameOf: (Long) -> String?): List<String?> {
        var next = nextRoutePointNumber(takenNames)
        return stops.map { stop ->
            when (stop) {
                is RouteStop.Existing -> nameOf(stop.waypointId)
                is RouteStop.NewPoint -> routePointName(next++)
            }
        }
    }

    fun routePointName(number: Int): String = "$ROUTE_POINT_PREFIX$number"

    private fun Double.toRadians() = this * kotlin.math.PI / 180.0
}

/** What adding waypoints and routes to another database did: matched by name, so each is either new or updated. */
data class MergeSummary(val waypointsAdded: Int = 0, val waypointsUpdated: Int = 0, val routesAdded: Int = 0, val routesUpdated: Int = 0) {
    override fun toString(): String = listOfNotNull(
        counted(waypointsAdded, "waypoint", "added"), counted(waypointsUpdated, "waypoint", "updated"),
        counted(routesAdded, "route", "added"), counted(routesUpdated, "route", "updated"),
    ).joinToString(", ").ifEmpty { "nothing changed" }

    private fun counted(count: Int, noun: String, verb: String) = if (count == 0) null else "$count $noun${if (count == 1) "" else "s"} $verb"
}

/** Where SmartNav keeps its database on the device, and the name a push uploads to before swapping it in. */
object SmartNavDatabase {
    const val FILE_NAME = "smartnav.db"
    const val INCOMING_NAME = "smartnav.db.incoming"
    const val WORKSPACE_DIR = "database"
    const val REMOTE_DIRECTORY = "${SmartNavLayout.APP_ROOT}/$WORKSPACE_DIR"
    /** Side files of an older SmartNav that used a write-ahead log; left beside a new file, SQLite would apply them to it. */
    val STALE_SIDE_FILES = listOf("$FILE_NAME-wal", "$FILE_NAME-shm")
}
