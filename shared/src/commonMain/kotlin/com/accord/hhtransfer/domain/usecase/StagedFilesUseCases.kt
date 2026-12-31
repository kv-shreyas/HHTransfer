package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.StagedFile
import com.accord.hhtransfer.domain.model.StagedFileProblem
import com.accord.hhtransfer.domain.model.StagedGroup
import com.accord.hhtransfer.domain.model.VerificationSources
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/**
 * The database, maps and passwords staged on this computer, as they are now, each with where it goes
 * on a device: the maps and passwords as a push sends their staging folders, smartnav.db as Waypoints
 * & routes sends it. A folder not there holds nothing.
 */
class FindStagedFilesUseCase(private val workspace: LocalWorkspaceRepository) {
    suspend operator fun invoke(sources: VerificationSources): Result<List<StagedFile>> {
        val staging = workspace.listFolders(sources.workspacePath).getOrElse { return Result.failure(it) }
        val inStaging = listOf(StagedGroup.Maps, StagedGroup.Password).flatMap { group ->
            val folder = staging.firstOrNull { it.name == group.folderName } ?: return@flatMap emptyList()
            val base = RemotePath.join(SmartNavLayout.remoteParentFor(folder.name), folder.name)
            folder.contentFiles.map { file ->
                val directory = if (file.relativeDirectory.isEmpty()) base else RemotePath.join(base, file.relativeDirectory)
                StagedFile(group, file.path, directory, file.name, file.sizeBytes)
            }
        }
        // The work directory may have no database folder yet: then none is staged.
        val database = workspace.listFolders(sources.workDirectory).getOrElse { return Result.failure(it) }
            .firstOrNull { it.name == StagedGroup.Database.folderName }?.contentFiles.orEmpty()
            .filter { it.relativeDirectory.isEmpty() && it.name == SmartNavDatabase.FILE_NAME }
            .map { StagedFile(StagedGroup.Database, it.path, SmartNavDatabase.REMOTE_DIRECTORY, it.name, it.sizeBytes) }
        return Result.success(database + inStaging)
    }
}

/**
 * Which of [files] aren't on a device as they are here: missing from their folder there, empty, or
 * (other than the database, whose contents are compared instead) another size (see [StagedFileProblem.of]). A folder not on the device holds none of them; losing
 * the device fails the check.
 */
class CheckStagedFilesOnDeviceUseCase(private val remote: RemoteFileRepository) {
    suspend operator fun invoke(deviceId: String, files: List<StagedFile>): Result<List<StagedFileProblem>> {
        val problems = mutableListOf<StagedFileProblem>()
        for ((directory, inDirectory) in files.groupBy { it.remoteDirectory }) {
            val sizes = remote.list(deviceId, directory).fold(
                onSuccess = { listing -> listing.filterNot { it.isDirectory }.associate { it.name to it.sizeBytes } },
                onFailure = { error -> if (error.isConnectionError()) return Result.failure(error) else emptyMap() },
            )
            inDirectory.mapNotNullTo(problems) { file ->
                StagedFileProblem.of(file, sizes[file.fileName], compareSize = file.group != StagedGroup.Database)
            }
        }
        return Result.success(problems)
    }
}
