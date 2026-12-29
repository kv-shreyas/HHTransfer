package com.accord.hhtransfer.domain.model

/** How one of this computer's waypoints or routes stands on a phone. They are matched by name, as SmartNav does. */
enum class WaypointMatch { Same, Differs, Missing }

/** What part of a waypoint is not the same on a phone as on this computer. */
enum class WaypointDifference { Position, Altitude, Symbol, Note }

data class WaypointComparison(val match: WaypointMatch, val differences: Set<WaypointDifference> = emptySet())

/** How a route stands on a phone; [differingPoints] counts the places along it that are not the same there. */
data class RouteComparison(val match: WaypointMatch, val differingPoints: Int = 0)

/** A phone's waypoints and routes, read from a copy of its smartnav.db at [path]. The phone is not changed. */
data class DeviceNavigation(val deviceId: String, val path: String, val data: NavigationData)
