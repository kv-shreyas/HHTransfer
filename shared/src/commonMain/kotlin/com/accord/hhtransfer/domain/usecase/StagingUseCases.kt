package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository

/**
 * Takes one file out of a staged package (its folder in the staging workspace), so it is no longer
 * pushed. Only the staging copy goes; the device is not touched.
 */
class RemoveStagedFileUseCase(private val files: LocalFileRepository) {
    suspend operator fun invoke(path: String): Result<Unit> = files.delete(path)
}

/**
 * Copies files or folders from this computer into a package's folder in the staging workspace, where
 * a push picks them up. Same-name files there are replaced. Stops at the first that can't be copied.
 */
class StageFilesUseCase(private val workspace: LocalWorkspaceRepository) {
    suspend operator fun invoke(paths: List<String>, directory: String): Result<Unit> {
        for (path in paths) workspace.copyInto(path, directory).onFailure { return Result.failure(it) }
        return Result.success(Unit)
    }
}
