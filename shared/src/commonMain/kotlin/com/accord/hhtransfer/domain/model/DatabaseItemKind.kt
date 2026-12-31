package com.accord.hhtransfer.domain.model

/** What a SmartNav database holds that is staged for the devices, each kind found by its name. */
enum class DatabaseItemKind {
    Waypoints,
    Routes,
    GridZones,
    IgrsZones,
    ;

    /** The names of this kind's items in [navigation] and [extras]. */
    fun namesIn(navigation: NavigationData, extras: SmartNavExtras): List<String> = when (this) {
        Waypoints -> navigation.waypoints.map { it.name }
        Routes -> navigation.routes.map { it.name }
        GridZones -> extras.zones.map { it.name }
        IgrsZones -> extras.igrsZones.map { it.name }
    }
}
