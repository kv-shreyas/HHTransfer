package com.accord.hhtransfer.domain.model

/**
 * The staged files Verification checks on a device, in the order it exports them, each from its own
 * folder. Only those that [countToResult] decide whether a device passes; the others are checked and
 * exported, for information.
 */
enum class StagedGroup(val folderName: String, val countToResult: Boolean = true) {
    /** SmartNav's smartnav.db, from the work directory, as Waypoints & routes sends it. */
    Database(SmartNavDatabase.WORKSPACE_DIR, countToResult = false),

    /** The staging folder's maps, every subfolder. */
    Maps(SmartNavLayout.MAPS_DIR),

    /** The staging folder's password files. */
    Password(SmartNavLayout.PASSWORD_DIR),
    ;

    companion object {
        /** The groups that decide whether a device passes. */
        val counted: List<StagedGroup> = entries.filter { it.countToResult }
    }
}
