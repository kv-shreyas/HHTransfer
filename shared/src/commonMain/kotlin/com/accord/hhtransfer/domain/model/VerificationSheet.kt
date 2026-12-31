package com.accord.hhtransfer.domain.model

/**
 * Verification results as a sheet: a row per device, filed under its serial number. A check that
 * failed reads `FAILED: …` (with what was expected), the Result column PASSED or FAILED, and Failed
 * checks names what failed; those cells ([isFailed]) are highlighted, and failed rows come first.
 */
object VerificationSheet {

    val HEADER: List<String> = listOf(
        "Serial no.", "Device", "Verified at", "Result", "Failed checks",
        "OS version", "SmartNav app version", "Firmware version", "Database", "Maps", "Password", "BIST",
    )

    private const val PASSED = "PASSED"
    private const val FAILED = "FAILED"
    private const val NOT_CHECKED = "Not checked"
    private const val RESULT_COLUMN = 3
    private const val FAILED_CHECKS_COLUMN = 4
    private const val FIRST_STAGED_COLUMN = 8

    /** At most this many files are named in a cell; the rest are counted. */
    private const val PROBLEMS_NAMED = 10

    /** [records] alone, header first. */
    fun rowsOf(records: List<VerificationRecord>): List<List<String>> = merge(null, records)

    /**
     * [existing] (a sheet written here before, header first; null for none) with [records] put in: a
     * device already in it has its row replaced, a new one is added. Header first, failed rows next.
     */
    fun merge(existing: List<List<String>>?, records: List<VerificationRecord>): List<List<String>> {
        val rows = LinkedHashMap<String, List<String>>()
        existing.orEmpty()
            .filterNot { it == HEADER || it.all(String::isBlank) }
            .forEach { row -> rows[keyOf(row)] = row }
        records.forEach { record -> rows[record.key] = rowOf(record) }
        return listOf(HEADER) + rows.values.sortedWith(compareBy<List<String>> { it.getOrNull(RESULT_COLUMN) != FAILED }.thenBy { keyOf(it) })
    }

    /** How many devices [rows] (header first) hold. */
    fun deviceCount(rows: List<List<String>>): Int = rows.count { it != HEADER && it.any(String::isNotBlank) }

    /** Whether the cell at [column] of a device row holding [text] is one to highlight: a failure. */
    fun isFailed(column: Int, text: String): Boolean = when (column) {
        RESULT_COLUMN -> text == FAILED
        FAILED_CHECKS_COLUMN -> text.isNotBlank()
        else -> text.startsWith("$FAILED:")
    }

    private fun rowOf(record: VerificationRecord): List<String> {
        val verification = record.verification
        val failed = VersionField.entries
            .filter { field -> verification.checks.any { it.field == field && !it.passed } }
            .map { HEADER[FAILED_CHECKS_COLUMN + 1 + it.ordinal] } +
            StagedGroup.counted.filter { group -> verification.staged?.let { !it.passed(group) } == true }.map { HEADER[FIRST_STAGED_COLUMN + it.ordinal] } +
            listOfNotNull(HEADER.last().takeIf { verification.bist?.passed == false })
        return listOf(
            verification.serialNumber.orEmpty(),
            record.device,
            record.verifiedAt,
            if (verification.passed) PASSED else FAILED,
            failed.joinToString(", "),
        ) + VersionField.entries.map { field -> versionCell(verification.checks.firstOrNull { it.field == field }) } +
            StagedGroup.entries.map { stagedCell(verification.staged, it) } + bistCell(verification.bist)
    }

    /** [group]'s staged files on the device: all matching, or the ones missing, empty or another size, by file name. */
    private fun stagedCell(staged: StagedFilesCheck?, group: StagedGroup): String {
        val files = staged?.filesIn(group).orEmpty()
        val problems = staged?.problemsIn(group)
        return when {
            staged == null -> NOT_CHECKED
            problems == null -> "$FAILED: couldn't check"
            files.isEmpty() -> "Nothing staged"
            problems.isEmpty() && group == StagedGroup.Database && staged.database != null -> databaseCell(staged.database)
            problems.isEmpty() -> "All ${files.size} match"
            else -> {
                val named = problems.take(PROBLEMS_NAMED).joinToString("; ") { problem ->
                    val what = when (problem.issue) {
                        StagedFileIssue.Missing -> "missing"
                        StagedFileIssue.Empty -> "empty (${problem.deviceSizeBytes} bytes on device, ${problem.file.sizeBytes} staged)"
                        StagedFileIssue.SizeDiffers -> "${problem.deviceSizeBytes} bytes on device, ${problem.file.sizeBytes} staged"
                    }
                    "${problem.file.fileName}: $what"
                }
                val more = (problems.size - PROBLEMS_NAMED).takeIf { it > 0 }?.let { "; and $it more" }.orEmpty()
                "$FAILED: ${problems.size} of ${files.size} not matching ($named$more)"
            }
        }
    }

    /** What the staged database holds, kind by kind: all present on the device, or what isn't, by name. */
    private fun databaseCell(database: DatabaseCheck): String {
        val items = database.items ?: return "$FAILED: ${database.failure?.let(::failureText) ?: "couldn't read the databases"}"
        val staged = items.sumOf { it.staged }
        if (database.passed) return "All $staged present (${items.joinToString(", ") { "${it.kind.sheetName} ${it.staged}" }})"
        var named = 0
        val listed = items.filterNot { it.passed }.joinToString("; ") { item ->
            val names = item.missing.take((PROBLEMS_NAMED - named).coerceAtLeast(0)).also { named += it.size }
            "${item.kind.sheetName}: " + names.joinToString(", ").ifEmpty { "${item.missing.size}" }
        }
        val more = (database.missing - named).takeIf { it > 0 }?.let { "; and $it more" }.orEmpty()
        return "$FAILED: ${database.missing} of $staged missing ($listed$more)"
    }

    /** Why the databases couldn't be compared, in a few words. */
    private fun failureText(failure: DatabaseReadFailure): String {
        val what = when (failure.step) {
            DatabaseReadStep.ReadStaged -> "couldn't read the staged database"
            DatabaseReadStep.FetchDevice -> "couldn't copy the device's database"
            DatabaseReadStep.ReadDevice -> "couldn't read the device's database"
        }
        val problem = (failure.error as? HostError.Invalid)?.problem
        val why = when (problem) {
            is ValidationProblem.DatabaseUnsupported ->
                "it is SmartNav database version ${problem.version ?: "unknown"}, HHTransfer reads versions ${problem.supported.joinToString(", ")}"
            is ValidationProblem.DatabaseUnreadable -> problem.detail
            is ValidationProblem.DeviceDatabaseFetchFailed -> problem.detail
            else -> failure.error.message
        }
        return if (why.isNullOrBlank()) what else "$what: $why"
    }

    private val DatabaseItemKind.sheetName: String
        get() = when (this) {
            DatabaseItemKind.Waypoints -> "waypoints"
            DatabaseItemKind.Routes -> "routes"
            DatabaseItemKind.GridZones -> "grid zones"
            DatabaseItemKind.IgrsZones -> "IGRS zones"
        }

    private fun versionCell(check: VersionCheck?): String = when {
        check == null -> NOT_CHECKED
        check.passed -> check.actual.orEmpty()
        else -> "$FAILED: ${check.actual ?: "not read"} (expected ${check.expected})"
    }

    private fun bistCell(bist: BistVerification?): String {
        val report = bist?.report
        return when {
            bist == null -> NOT_CHECKED
            report == null -> "$FAILED: couldn't run"
            bist.passed -> "Healthy"
            else -> "$FAILED: Unhealthy (${report.problems} ${if (report.problems == 1) "problem" else "problems"})"
        }
    }

    /** A row's serial number, or its device's name when it has none: as [VerificationRecord.key]. */
    private fun keyOf(row: List<String>): String = row.getOrNull(0)?.takeIf { it.isNotBlank() } ?: row.getOrNull(1).orEmpty()
}
