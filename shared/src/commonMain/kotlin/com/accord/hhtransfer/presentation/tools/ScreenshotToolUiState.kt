package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.files.previewKey

/**
 * The Screenshot tool: each device's fetch, the screenshots ticked to save (by device, by path), the
 * thumbnails made so far (by [screenshotKey]), the one open large, and what was last queued.
 */
data class ScreenshotToolUiState(
    val fetches: Map<String, ScreenshotFetch> = emptyMap(),
    val ticked: Map<String, Set<String>> = emptyMap(),
    val thumbnails: Map<String, FilePreview> = emptyMap(),
    val viewer: ScreenshotViewer? = null,
    val message: UiText? = null,
) {
    fun screenshotsOf(deviceId: String): List<RemoteFile> = (fetches[deviceId] as? ScreenshotFetch.Fetched)?.screenshots.orEmpty()

    /** [deviceId]'s screenshots ticked to save, in the order shown. */
    fun tickedOf(deviceId: String): List<RemoteFile> {
        val paths = ticked[deviceId].orEmpty()
        return screenshotsOf(deviceId).filter { it.path in paths }
    }

    fun isTicked(deviceId: String, file: RemoteFile): Boolean = file.path in ticked[deviceId].orEmpty()

    fun tickedCount(deviceIds: Collection<String>): Int = deviceIds.sumOf { tickedOf(it).size }

    fun isFetching(deviceId: String): Boolean = fetches[deviceId] == ScreenshotFetch.Fetching

    fun thumbnailOf(deviceId: String, file: RemoteFile): FilePreview? = thumbnails[screenshotKey(deviceId, file)]
}

/** Which thumbnail is [file]'s on [deviceId]: two devices can each have a file at the same path. */
fun screenshotKey(deviceId: String, file: RemoteFile): String = "$deviceId|${previewKey(file)}"
