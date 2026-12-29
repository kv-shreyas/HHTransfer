package com.accord.hhtransfer.presentation.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.usecase.LoadFilePreviewUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pictures of the photos on the shown device. Thumbnails are made only for photos on screen, one at a
 * time and the latest shown first, so a long folder never holds up the device's link for long; a photo
 * scrolled away before its turn is skipped. The viewer shows one photo large.
 */
class FilePreviewsViewModel(private val loadPreview: LoadFilePreviewUseCase) : ViewModel() {

    private val _state = MutableStateFlow(FilePreviewsUiState())
    val state: StateFlow<FilePreviewsUiState> = _state.asStateFlow()

    private var deviceId: String? = null

    // On screen and still without a thumbnail, by preview key; the last added is made first.
    private val wanted = LinkedHashMap<String, RemoteFile>()
    private var worker: Job? = null
    private var viewerJob: Job? = null

    fun canPreview(file: RemoteFile): Boolean = loadPreview.canPreview(file)

    /** Previews [deviceId]'s photos; another device starts afresh. */
    fun showDevice(deviceId: String?) {
        if (deviceId == this.deviceId) return
        this.deviceId = deviceId
        wanted.clear()
        worker?.cancel()
        worker = null
        viewerJob?.cancel()
        _state.value = FilePreviewsUiState()
    }

    /** [file] has come on screen: make its thumbnail, if it can have one and has none yet. */
    fun want(file: RemoteFile) {
        if (deviceId == null || !canPreview(file)) return
        val key = previewKey(file)
        if (key in _state.value.thumbnails) return
        wanted.remove(key)
        wanted[key] = file
        if (worker?.isActive != true) worker = viewModelScope.launch { makeThumbnails() }
    }

    /** [file] has gone off screen: no need to make its thumbnail now. */
    fun release(file: RemoteFile) {
        wanted.remove(previewKey(file))
    }

    private suspend fun makeThumbnails() {
        while (true) {
            val device = deviceId ?: return
            val key = wanted.keys.lastOrNull() ?: return
            val file = wanted.remove(key) ?: continue
            if (key in _state.value.thumbnails) continue
            setThumbnail(key, FilePreview.Loading)
            val result = loadPreview(device, file, PreviewSize.Thumbnail)
            if (device != deviceId) return
            setThumbnail(key, result.fold({ FilePreview.Ready(it) }, { FilePreview.Unavailable }))
        }
    }

    // Only so many are kept in memory: past that, the oldest go (and are made again from disk if needed).
    private fun setThumbnail(key: String, preview: FilePreview) = _state.update { state ->
        val others = state.thumbnails - key
        val kept = if (others.size >= MAX_THUMBNAILS) others.entries.drop(others.size - MAX_THUMBNAILS + 1).associate { it.toPair() } else others
        state.copy(thumbnails = kept + (key to preview))
    }

    /** Opens [file] in the viewer, showing its thumbnail until the large picture comes. */
    fun openViewer(file: RemoteFile) {
        val device = deviceId ?: return
        if (!canPreview(file)) return
        viewerJob?.cancel()
        val placeholder = (_state.value.thumbnailOf(file) as? FilePreview.Ready)?.bytes
        _state.update { it.copy(viewer = FileViewer(file, FilePreview.Loading, placeholder)) }
        viewerJob = viewModelScope.launch {
            val image = loadPreview(device, file, PreviewSize.Large).fold({ FilePreview.Ready(it) }, { FilePreview.Unavailable })
            _state.update { state -> if (state.viewer?.file != file) state else state.copy(viewer = state.viewer.copy(image = image)) }
        }
    }

    fun closeViewer() {
        viewerJob?.cancel()
        _state.update { it.copy(viewer = null) }
    }

    private companion object {
        const val MAX_THUMBNAILS = 400
    }
}
