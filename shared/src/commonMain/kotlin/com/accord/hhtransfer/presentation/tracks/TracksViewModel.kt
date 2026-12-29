package com.accord.hhtransfer.presentation.tracks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.DeviceTrack
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.DeleteWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.ListDeviceTracksUseCase
import com.accord.hhtransfer.domain.usecase.ListWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.LoadTrackUseCase
import com.accord.hhtransfer.domain.usecase.PlanTrackFetchUseCase
import com.accord.hhtransfer.domain.usecase.TrackReplayTiming
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiPlural
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.input_could_not_delete
import com.accord.hhtransfer.resources.tracks_couldnt_read
import com.accord.hhtransfer.resources.tracks_not_a_track
import com.accord.hhtransfer.resources.tracks_not_deleted
import com.accord.hhtransfer.resources.tracks_picker_title
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * View and replay SmartNav track logs, as SmartNav does: switch tracks on to see them, and replay one
 * at its recorded pace or faster, with pause and seek. Tracks come from the workspace (fetched from the
 * devices into it) or from anywhere on disk.
 */
class TracksViewModel(
    private val listTracks: ListWorkspaceTracksUseCase,
    private val loadTrack: LoadTrackUseCase,
    private val planFetch: PlanTrackFetchUseCase,
    private val deleteTracks: DeleteWorkspaceTracksUseCase,
    private val transfers: TransferScheduler,
    private val pathPicker: LocalPathPicker,
    private val listDeviceTracks: ListDeviceTracksUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(TracksUiState())
    val state: StateFlow<TracksUiState> = _state.asStateFlow()

    private val _replayIndex = MutableStateFlow(0)

    /** The point the replay has reached. Read it where it is drawn, not where the screen is laid out. */
    val replayIndex: StateFlow<Int> = _replayIndex.asStateFlow()

    private var workspacePath: String? = null
    private var replayJob: Job? = null
    private var fetchIds: List<Long> = emptyList()

    init {
        viewModelScope.launch { transfers.items.collect(::onTransfersChanged) }
    }

    // ---- The list

    /** Lists the tracks in [path]'s `tracks` folder. */
    fun refresh(path: String) {
        workspacePath = path
        viewModelScope.launch {
            val files = listTracks(path)
            _state.update { it.copy(workspaceTracks = files) }
        }
    }

    /** Copies the track logs from [devices] into the workspace; the list refreshes once they are in. */
    fun fetchFromDevices(devices: List<UsbDevice>) {
        val path = workspacePath ?: return
        if (devices.isEmpty() || _state.value.fetch is TrackFetchState.Running) return
        startFetch(planFetch(path, devices))
    }

    // ---- Devices

    /**
     * Lists the tracks on each of [devices] not listed yet (or that failed), so their tabs can say how
     * many are new; devices no longer connected are forgotten.
     */
    fun listDevices(devices: List<UsbDevice>) {
        val ids = devices.map { it.id }.toSet()
        _state.update { state ->
            state.copy(
                deviceTracks = state.deviceTracks.filterKeys(ids::contains),
                source = state.source?.takeIf { it in ids },
            )
        }
        devices.filter { _state.value.deviceTracks[it.id].let { s -> s == null || s is DeviceTracksState.Failed } }.forEach(::listDevice)
    }

    /** Lists [device]'s tracks again. */
    fun listDevice(device: UsbDevice) {
        if (_state.value.deviceTracks[device.id] == DeviceTracksState.Listing) return
        _state.update { it.copy(deviceTracks = it.deviceTracks + (device.id to DeviceTracksState.Listing)) }
        viewModelScope.launch {
            val result = listDeviceTracks(device.id)
            _state.update { state ->
                if (device.id !in state.deviceTracks) return@update state // disconnected meanwhile
                val listed = result.fold(
                    onSuccess = { DeviceTracksState.Listed(TrackLayout.deviceFolder(device), it) },
                    onFailure = { DeviceTracksState.Failed(it.toUiText()) },
                )
                state.copy(deviceTracks = state.deviceTracks + (device.id to listed))
            }
        }
    }

    /** Shows this computer's tracks (null) or [deviceId]'s. */
    fun showSource(deviceId: String?) = _state.update { it.copy(source = deviceId) }

    /** Copies just [tracks] from [device] into its folder here; the list refreshes once they are in. */
    fun fetchTracks(device: UsbDevice, tracks: List<DeviceTrack>) {
        val path = workspacePath ?: return
        if (tracks.isEmpty() || _state.value.fetch is TrackFetchState.Running) return
        startFetch(planFetch.tracks(path, device, tracks))
    }

    /**
     * The tracks on [devices] that are not on this computer yet; a device not listed yet has its whole
     * `tracks` folder copied, as before.
     */
    fun fetchNewFrom(devices: List<UsbDevice>) {
        val path = workspacePath ?: return
        if (devices.isEmpty() || _state.value.fetch is TrackFetchState.Running) return
        val state = _state.value
        val (listed, unlisted) = devices.partition { state.deviceTracks[it.id] is DeviceTracksState.Listed }
        val requests = listed.flatMap { planFetch.tracks(path, it, state.newOn(it.id)) } + planFetch(path, unlisted)
        if (requests.isNotEmpty()) startFetch(requests)
    }

    private fun startFetch(requests: List<Pair<String, TransferRequest>>) {
        fetchIds = requests.map { (deviceId, request) -> transfers.enqueue(deviceId, request) }
        _state.update { it.copy(fetch = TrackFetchState.Running(0, fetchIds.size)) }
        onTransfersChanged(transfers.items.value)
    }

    // ---- Selection

    /** Shows [file]'s details beside the map, reading it if it hasn't been. */
    fun select(file: TrackFile) {
        _state.update { it.copy(selectedPath = file.path) }
        if (file.path !in _state.value.loaded) withTrack(file) {}
    }

    /** Closes the details beside the map; the track stays on the map and in the list. */
    fun clearSelection() = _state.update { it.copy(selectedPath = null) }

    fun openFromDisk() {
        viewModelScope.launch {
            val picked = pathPicker.pickFile(getString(Res.string.tracks_picker_title), setOf(TrackLayout.EXTENSION)) ?: return@launch
            if (!TrackLayout.isTrack(picked.name)) {
                _state.update { it.copy(pickError = uiText(Res.string.tracks_not_a_track, picked.name)) }
                return@launch
            }
            val file = TrackFile(picked.name, picked.path, picked.sizeBytes, location = picked.path.substringBeforeLast('/', ""))
            _state.update { state ->
                state.copy(pickError = null, openedTracks = if (state.openedTracks.any { it.path == file.path }) state.openedTracks else state.openedTracks + file)
            }
            setVisible(file, true)
            _state.update { it.copy(selectedPath = file.path, source = null) }
        }
    }

    // ---- Deleting

    /** Asks before deleting [files] from the workspace; only workspace tracks are taken. */
    fun askDelete(files: List<TrackFile>) {
        val inWorkspace = files.filter { _state.value.isInWorkspace(it) }
        if (inWorkspace.isNotEmpty()) _state.update { it.copy(pendingDelete = inWorkspace, deleteError = null) }
    }

    fun confirmDelete(accept: Boolean) {
        val files = _state.value.pendingDelete
        _state.update { it.copy(pendingDelete = emptyList()) }
        val path = workspacePath
        if (!accept || files.isEmpty() || path == null) return
        viewModelScope.launch {
            val result = deleteTracks(path, files)
            forget(result.deleted)
            _state.update { state ->
                state.copy(
                    workspaceTracks = state.workspaceTracks.filterNot { file -> result.deleted.any { it.path == file.path } },
                    deleteError = result.failed.entries.firstOrNull()?.let { (file, error) ->
                        val reason = error.toUiText(uiText(Res.string.input_could_not_delete, file.name))
                        if (result.failed.size == 1) reason else uiPlural(Res.plurals.tracks_not_deleted, result.failed.size, result.failed.size, reason)
                    },
                )
            }
            refresh(path)
        }
    }

    /** Takes a track opened from elsewhere off the list; the file itself is left alone. */
    fun removeFromList(file: TrackFile) {
        forget(listOf(file))
        _state.update { state -> state.copy(openedTracks = state.openedTracks.filterNot { it.path == file.path }) }
    }

    fun dismissDeleteError() = _state.update { it.copy(deleteError = null) }

    /** Stops showing and replaying [files], and lets go of what was read from them. */
    private fun forget(files: List<TrackFile>) {
        val paths = files.map { it.path }.toSet()
        if (_state.value.replay?.file?.path in paths) stopJob()
        _state.update { state ->
            state.copy(
                loaded = state.loaded - paths,
                visible = state.visible - paths,
                errors = state.errors - paths,
                replay = state.replay?.takeUnless { it.file.path in paths },
                completedReplay = state.completedReplay?.takeUnless { it.path in paths },
                focusPath = state.focusPath?.takeUnless { it in paths },
                selectedPath = state.selectedPath?.takeUnless { it in paths },
            )
        }
    }

    // ---- View on map

    /** Switches drawing [file] on the map on or off. */
    fun setVisible(file: TrackFile, visible: Boolean) {
        if (!visible) {
            _state.update { it.copy(visible = it.visible - file.path) }
            return
        }
        withTrack(file) { _state.update { it.copy(visible = it.visible + file.path).focusedOn(file) } }
    }

    // ---- Replay

    /** Replays [file] from its first point at the recorded pace. */
    fun startReplay(file: TrackFile) {
        stopJob()
        withTrack(file) {
            _replayIndex.value = 0
            _state.update { it.copy(replay = ReplaySession(file), completedReplay = null).focusedOn(file) }
            runReplay()
        }
    }

    fun play() {
        val replay = _state.value.replay ?: return
        if (replay.playing) return
        _state.update { it.copy(replay = replay.copy(playing = true)) }
        runReplay()
    }

    /**
     * The list's replay button for [file]: pauses it while it plays, resumes it while paused, and
     * otherwise starts replaying it from the beginning.
     */
    fun toggleReplay(file: TrackFile) {
        val replay = _state.value.replay
        when {
            replay?.file?.path != file.path -> startReplay(file)
            replay.playing -> pause()
            else -> play()
        }
    }

    fun dismissCompletedReplay() = _state.update { it.copy(completedReplay = null) }

    fun pause() {
        stopJob()
        _state.update { state -> state.copy(replay = state.replay?.copy(playing = false)) }
    }

    /** Moves the replay to point [index]; it carries on from there if it was playing. */
    fun seekTo(index: Int) {
        val replay = _state.value.replay ?: return
        val track = _state.value.replayTrack ?: return
        stopJob()
        _replayIndex.value = index.coerceIn(0, track.lastIndex)
        if (replay.playing) runReplay()
    }

    fun setSpeed(speed: Int) {
        require(speed in TrackReplayTiming.SPEEDS) { "Speed $speed isn't one of ${TrackReplayTiming.SPEEDS}" }
        // The running replay reads the speed before each step, so a change applies from the next point.
        _state.update { state -> state.copy(replay = state.replay?.copy(speed = speed)) }
    }

    fun stopReplay() {
        stopJob()
        _state.update { it.copy(replay = null) }
    }

    // ---- Internals

    private fun TracksUiState.focusedOn(file: TrackFile) = copy(focusPath = file.path, focusRequest = focusRequest + 1)

    /** Runs [then] once [file] is read; a failure is kept against the file. */
    private fun withTrack(file: TrackFile, then: () -> Unit) {
        if (file.path in _state.value.loading) return
        _state.update { it.copy(loading = it.loading + file.path, errors = it.errors - file.path) }
        viewModelScope.launch {
            // The repository keeps tracks it has read, so this is quick for a track seen before.
            val result = loadTrack(file)
            _state.update { state ->
                result.fold(
                    onSuccess = { state.copy(loaded = state.loaded + (file.path to it), loading = state.loading - file.path) },
                    onFailure = { state.copy(loading = state.loading - file.path, errors = state.errors + (file.path to it.toUiText(uiText(Res.string.tracks_couldnt_read, file.name)))) },
                )
            }
            if (result.isSuccess) then()
        }
    }

    private fun runReplay() {
        stopJob()
        replayJob = viewModelScope.launch {
            while (isActive) {
                val replay = _state.value.replay ?: return@launch
                val track = _state.value.loaded[replay.file.path] ?: return@launch
                val index = _replayIndex.value
                if (index >= track.lastIndex) {
                    // Like SmartNav: a replay that reaches the end closes, and says it finished.
                    _state.update { it.copy(replay = null, completedReplay = replay.file) }
                    return@launch
                }
                delay(TrackReplayTiming.delayAfter(track, index, replay.speed))
                _replayIndex.value = index + 1
            }
        }
    }

    private fun stopJob() {
        replayJob?.cancel()
        replayJob = null
    }

    private fun onTransfersChanged(items: List<TransferItem>) {
        if (fetchIds.isEmpty()) return
        val mine = items.filter { it.id in fetchIds }
        val done = mine.count { it.status.isFinished }
        val failed = mine.count { it.status is TransferStatus.Failed || it.status is TransferStatus.Cancelled }
        val fetch = when {
            done < fetchIds.size -> TrackFetchState.Running(done, fetchIds.size)
            failed > 0 -> TrackFetchState.Failed(failed, fetchIds.size)
            else -> TrackFetchState.Done
        }
        val wasRunning = _state.value.fetch is TrackFetchState.Running
        _state.update { it.copy(fetch = fetch) }
        if (wasRunning && fetch !is TrackFetchState.Running) workspacePath?.let(::refresh)
    }

    override fun onCleared() = stopJob()
}
