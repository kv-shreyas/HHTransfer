package com.accord.hhtransfer.platform

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.repository.SettingsRepository
import java.io.File

/**
 * Gets the work directory ready at start. The first time this version runs, this computer's own
 * data is moved out of the SmartNav staging folder into it, so staging keeps only what Clone sends:
 * the database folder (smartnav.db with its backups) and fetched track logs.
 *
 * Nothing is merged or overwritten: a folder the work directory already has is left alone in both
 * places. The move happens once; after that the chosen work directory is remembered.
 */
object WorkDirectorySetup {
    private const val TAG = "WorkDirectory"

    fun prepare(settings: SettingsRepository, defaultStaging: String, defaultWorkDirectory: String, logger: AppLogger) {
        val saved = settings.load()
        val work = File(saved.workDirectory ?: defaultWorkDirectory)
        if (!work.isDirectory && !work.mkdirs()) logger.w(TAG, "Couldn't create the work directory ${work.path}")
        if (saved.workDirectory != null) return

        val staging = File(saved.workspacePath ?: defaultStaging)
        if (staging.canonicalPath != work.canonicalPath) {
            for (name in SmartNavLayout.workDirectoryFolders) move(File(staging, name), File(work, name), logger)
        }
        settings.save(saved.copy(workDirectory = work.path))
    }

    private fun move(source: File, target: File, logger: AppLogger) {
        if (!source.exists()) return
        if (target.exists()) {
            logger.i(TAG, "Left ${source.path} where it is: ${target.path} already exists")
            return
        }
        // A plain rename when both are on one disk; otherwise copy, and delete the original only once copied.
        val moved = source.renameTo(target) || (source.copyRecursively(target, overwrite = false) && source.deleteRecursively())
        if (moved) logger.i(TAG, "Moved ${source.path} to ${target.path}") else logger.w(TAG, "Couldn't move ${source.path} to ${target.path}")
    }
}
