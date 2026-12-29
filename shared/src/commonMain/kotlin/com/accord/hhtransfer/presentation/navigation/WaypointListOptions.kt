package com.accord.hhtransfer.presentation.navigation

/** The order of the waypoint list. */
enum class WaypointSort { NameAscending, NameDescending, Newest }

/** Which waypoints or routes the list shows by how they stand on the devices read so far. */
enum class DeviceFilter {
    Any,

    /** On at least one device, but not the same there. */
    Differs,

    /** Not on at least one device. */
    Missing,

    /** The same on every device read. */
    Same,
}

/** How a send changes each device. */
enum class SendMode {
    /** Waypoints with the same name are updated; everything else on the device stays. */
    AddAndUpdate,

    /** The device gets exactly this computer's database. */
    ReplaceEverything,
}

/** The order of the route list. */
enum class RouteSort { NameAscending, NameDescending, MostPoints, Farthest }

/** Which routes the list shows by total distance. */
enum class RouteDistance(val fromMeters: Double, val belowMeters: Double) {
    Any(0.0, Double.MAX_VALUE),
    Under5Km(0.0, 5_000.0),
    From5To20Km(5_000.0, 20_000.0),
    Over20Km(20_000.0, Double.MAX_VALUE),
}
