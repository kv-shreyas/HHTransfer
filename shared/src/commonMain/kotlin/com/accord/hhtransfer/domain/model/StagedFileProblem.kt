package com.accord.hhtransfer.domain.model

/** A staged [file] not as it should be on a device, and why; [deviceSizeBytes] is null when it's missing there. */
data class StagedFileProblem(val file: StagedFile, val deviceSizeBytes: Long?, val issue: StagedFileIssue) {
    val isMissing: Boolean get() = issue == StagedFileIssue.Missing

    companion object {
        /**
         * What is wrong with [file] at [deviceSizeBytes] on the device (null: not there); null when
         * nothing is. Its size is compared only when [compareSize] (not for a database, whose size
         * changes as SmartNav uses it: what it holds is compared instead).
         */
        fun of(file: StagedFile, deviceSizeBytes: Long?, compareSize: Boolean = true): StagedFileProblem? {
            val issue = when {
                deviceSizeBytes == null -> StagedFileIssue.Missing
                deviceSizeBytes == 0L || file.sizeBytes == 0L -> StagedFileIssue.Empty
                compareSize && deviceSizeBytes != file.sizeBytes -> StagedFileIssue.SizeDiffers
                else -> return null
            }
            return StagedFileProblem(file, deviceSizeBytes, issue)
        }
    }
}
