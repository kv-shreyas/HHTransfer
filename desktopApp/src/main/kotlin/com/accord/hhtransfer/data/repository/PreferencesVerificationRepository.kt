package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.ExpectedVersions
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.domain.model.VersionField
import com.accord.hhtransfer.domain.repository.VerificationPreferencesRepository
import java.util.prefs.Preferences

/** Keeps what Verification last checked (each version entered, staged files and BIST) and its running file in the user's Java preferences, next to the settings. */
class PreferencesVerificationRepository(
    private val prefs: Preferences? = runCatching { Preferences.userRoot().node(NODE) }.getOrNull(),
) : VerificationPreferencesRepository {

    override fun plan(): VerificationPlan? {
        val node = prefs ?: return null
        val read = { key: String -> runCatching { node.get(key, null) }.getOrNull() }
        val versions = VersionField.entries.associateWith { read(it.name) }
        val bist = read(BIST)
        val staged = read(STAGED)
        if (bist == null && staged == null && versions.values.all { it == null }) return null
        return VerificationPlan(
            versions = versions.entries.fold(ExpectedVersions()) { expected, (field, value) -> expected.with(field, value.orEmpty()) },
            stagedFiles = staged?.toBooleanStrictOrNull() ?: VerificationPlan().stagedFiles,
            bist = bist?.toBooleanStrictOrNull() ?: VerificationPlan().bist,
        )
    }

    override fun savePlan(plan: VerificationPlan) {
        val node = prefs ?: return
        runCatching {
            VersionField.entries.forEach { field -> node.put(field.name, plan.versions.of(field)) }
            node.put(STAGED, plan.stagedFiles.toString())
            node.put(BIST, plan.bist.toString())
            node.flush()
        }
    }

    override fun runningFile(): String? = prefs?.let { runCatching { it.get(RUNNING_FILE, null) }.getOrNull() }?.takeIf { it.isNotBlank() }

    override fun saveRunningFile(path: String) {
        val node = prefs ?: return
        runCatching {
            node.put(RUNNING_FILE, path)
            node.flush()
        }
    }

    private companion object {
        const val NODE = "com/accord/hhtransfer/verification"
        const val BIST = "bist"
        const val STAGED = "stagedFiles"
        const val RUNNING_FILE = "runningFile"
    }
}
