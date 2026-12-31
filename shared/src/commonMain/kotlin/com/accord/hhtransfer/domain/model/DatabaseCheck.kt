package com.accord.hhtransfer.domain.model

/**
 * Whether everything in the staged smartnav.db (its waypoints, routes, grid zones and IGRS zones,
 * [items], a check per kind) is in the device's, by name. The device's may hold more. [items] is
 * null when they couldn't be compared, which fails it; [failure] then says why.
 */
data class DatabaseCheck(val items: List<DatabaseItemCheck>?, val failure: DatabaseReadFailure? = null) {
    val passed: Boolean get() = items != null && items.all { it.passed }

    val missing: Int get() = items.orEmpty().sumOf { it.missing.size }

    companion object {
        fun failed(step: DatabaseReadStep, error: Throwable) = DatabaseCheck(null, DatabaseReadFailure(step, error))
    }
}
