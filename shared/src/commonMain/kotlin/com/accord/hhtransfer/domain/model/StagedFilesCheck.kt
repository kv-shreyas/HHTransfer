package com.accord.hhtransfer.domain.model

/**
 * Whether every staged database, map and password file ([files]) is on a device, each in its own
 * folder there and not empty: the maps and passwords the same size as here, the database holding
 * every staged waypoint, route and zone ([database]). It has no expected value: it passes when the
 * groups that count ([StagedGroup.counted]: not the database, which is only reported) have no
 * [problems]. [problems] is null when it couldn't be checked (the
 * files here or the device's folders couldn't be listed), which fails it. [database] is null when no
 * database is staged, or it isn't there to compare (one of [problems] says so).
 */
data class StagedFilesCheck(
    val files: List<StagedFile>,
    val problems: List<StagedFileProblem>?,
    val database: DatabaseCheck? = null,
) {
    /** Whether every group that counts toward the result ([StagedGroup.counted]) passes; the database doesn't count. */
    val passed: Boolean get() = problems != null && StagedGroup.counted.all(::passed)

    fun filesIn(group: StagedGroup): List<StagedFile> = files.filter { it.group == group }

    /** [group]'s problems; null when nothing could be checked. */
    fun problemsIn(group: StagedGroup): List<StagedFileProblem>? = problems?.filter { it.file.group == group }

    fun passed(group: StagedGroup): Boolean =
        problemsIn(group)?.isEmpty() == true && (group != StagedGroup.Database || database?.passed != false)
}
