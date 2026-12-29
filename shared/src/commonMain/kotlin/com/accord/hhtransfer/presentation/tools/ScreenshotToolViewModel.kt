package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.ListDeviceScreenshotsUseCase
import com.accord.hhtransfer.domain.usecase.LoadFilePreviewUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.files.FileViewer
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.ss_count
import com.accord.hhtransfer.resources.ss_queued
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Screenshot tool. Fetching lists each device's screenshots (nothing on the device changes) and
 * ticks them all; thumbnails are made only for those on screen, one at a time and the latest shown
 * first; saving queues the ticked ones in Transfers, into a folder chosen on this computer.
 */
class ScreenshotToolViewModel(
    private val listScreenshots: ListDeviceScreenshotsUseCase,
    private val loadPreview: LoadFilePreviewUseCase,
    private val pathPicker: LocalPathPicker,
    private val transfers: TransferScheduler,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(ScreenshotToolUiState())
    val state: StateFlow<ScreenshotToolUiState> = _state.asStateFlow()

    // On screen and still without a thumbnail, by screenshot key; the last added is made first.
    private val wanted = LinkedHashMap<String, Pair<String, RemoteFile>>()
    private var worker: Job? = null
    private var viewerJob: Job? = null

    // ---- Fetching

    fun fetch(devices: List<UsbDevice>) = devices.forEach(::fetch)

    fun fetch(device: UsbDevice) {
        if (_state.value.isFetching(device.id)) return
        _state.update { it.copy(fetches = it.fetches + (device.id to ScreenshotFetch.Fetching)) }
        viewModelScope.launch {
            val result = listScreenshots(device.id)
            _state.update { state ->
                val fetch = result.fold({ ScreenshotFetch.Fetched(it, clock()) }, { ScreenshotFetch.Failed(it.toUiText()) })
                val ticked = result.getOrNull()?.let { found -> state.ticked + (device.id to found.mapTo(mutableSetOf()) { it.path }) } ?: state.ticked
                state.copy(fetches = state.fetches + (device.id to fetch), ticked = ticked)
            }
        }
    }

    // ---- Ticking

    fun toggle(deviceId: String, file: RemoteFile) = _state.update { state ->
        val paths = state.ticked[deviceId].orEmpty()
        state.copy(ticked = state.ticked + (deviceId to if (file.path in paths) paths - file.path else paths + file.path))
    }

    /** Ticks every one of [deviceId]'s screenshots, or (with [ticked] false) none. */
    fun tickAll(deviceId: String, ticked: Boolean) = _state.update { state ->
        val paths = if (ticked) state.screenshotsOf(deviceId).mapTo(mutableSetOf()) { it.path } else emptySet()
        state.copy(ticked = state.ticked + (deviceId to paths))
    }

    // ---- Thumbnails

    /** [file] on [deviceId] has come on screen: make its thumbnail, if it can have one and has none yet. */
    fun want(deviceId: String, file: RemoteFile) {
        if (!loadPreview.canPreview(file)) return
        val key = screenshotKey(deviceId, file)
        if (key in _state.value.thumbnails) return
        wanted.remove(key)
        wanted[key] = deviceId to file
        if (worker?.isActive != true) worker = viewModelScope.launch { makeThumbnails() }
    }

    fun release(deviceId: String, file: RemoteFile) {
        wanted.remove(screenshotKey(deviceId, file))
    }

    private suspend fun makeThumbnails() {
        while (true) {
            val key = wanted.keys.lastOrNull() ?: return
            val (deviceId, file) = wanted.remove(key) ?: continue
            if (key in _state.value.thumbnails) continue
            setThumbnail(key, FilePreview.Loading)
            val preview = loadPreview(deviceId, file, PreviewSize.Thumbnail).fold({ FilePreview.Ready(it) }, { FilePreview.Unavailable })
            setThumbnail(key, preview)
        }
    }

    // Only so many are kept in memory: past that, the oldest go (and are made again from disk if needed).
    private fun setThumbnail(key: String, preview: FilePreview) = _state.update { state ->
        val others = state.thumbnails - key
        val kept = if (others.size >= MAX_THUMBNAILS) others.entries.drop(others.size - MAX_THUMBNAILS + 1).associate { it.toPair() } else others
        state.copy(thumbnails = kept + (key to preview))
    }

    // ---- Looking at one

    /** Opens [file] large, showing its thumbnail until the large picture comes. */
    fun openViewer(deviceId: String, file: RemoteFile) {
        if (!loadPreview.canPreview(file)) return
        viewerJob?.cancel()
        val placeholder = (_state.value.thumbnailOf(deviceId, file) as? FilePreview.Ready)?.bytes
        _state.update { it.copy(viewer = ScreenshotViewer(deviceId, FileViewer(file, FilePreview.Loading, placeholder))) }
        viewerJob = viewModelScope.launch {
            val image = loadPreview(deviceId, file, PreviewSize.Large).fold({ FilePreview.Ready(it) }, { FilePreview.Unavailable })
            _state.update { state ->
                val open = state.viewer
                if (open == null || open.deviceId != deviceId || open.viewer.file != file) state
                else state.copy(viewer = open.copy(viewer = open.viewer.copy(image = image)))
            }
        }
    }

    fun closeViewer() {
        viewerJob?.cancel()
        _state.update { it.copy(viewer = null) }
    }

    // ---- Saving

    /**
     * Queues the screenshots ticked on [devices] to be saved into a folder chosen here. From more than
     * one device, each name starts with its device's, so screenshots of the same name don't collide.
     */
    fun save(devices: List<UsbDevice>) {
        val picks = devices.associateWith { _state.value.tickedOf(it.id) }.filterValues { it.isNotEmpty() }
        if (picks.isEmpty()) return
        viewModelScope.launch {
            val folder = pathPicker.pickDirectory() ?: return@launch
            picks.forEach { (device, files) ->
                files.forEach { file ->
                    val name = if (picks.size > 1) "${safeName(device.label)}_${file.name}" else file.name
                    transfers.enqueue(device.id, TransferRequest.FetchFile(file.path, "${folder.path}/$name", name))
                }
            }
            queued(picks.values.sumOf { it.size }, folder)
        }
    }

    /** Queues one screenshot to be saved where the person chooses. */
    fun saveOne(deviceId: String, file: RemoteFile) {
        viewModelScope.launch {
            val target = pathPicker.pickSaveLocation(file.name) ?: return@launch
            transfers.enqueue(deviceId, TransferRequest.FetchFile(file.path, target.path, target.name))
            queued(1, target)
        }
    }

    private fun queued(count: Int, where: LocalPath) =
        _state.update { it.copy(message = uiText(Res.string.ss_queued, uiPlural(Res.plurals.ss_count, count), where.name)) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun safeName(label: String) = label.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { "device" }

    private companion object {
        const val MAX_THUMBNAILS = 400
    }
}
