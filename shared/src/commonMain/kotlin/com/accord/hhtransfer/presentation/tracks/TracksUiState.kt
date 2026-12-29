package com.accord.hhtransfer.presentation.tracks

import com.accord.hhtransfer.domain.model.DeviceTrack
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.presentation.common.UiText
import kotlinx.coroutines.flow.update

/** Copying track logs from the devices: how many downloads are done, and how it ended. */
sealed interface TrackFetchState {
    data object Idle : TrackFetchState
    data class Running(val done: Int, val total: Int) : TrackFetchState
    data object Done : TrackFetchState
    data class Failed(val failed: Int, val total: Int) : TrackFetchState
}

/** What a device holds in its `tracks` folder, once listed. [folder] is its folder in the workspace. */
sealed interface DeviceTracksState {
    data object Listing : DeviceTracksState
    data class Listed(val folder: String, val tracks: List<DeviceTrack>) : DeviceTracksState
    data class Failed(val reason: UiText) : DeviceTracksState
}

/**
 * The track being replayed, without its position: that is [TracksViewModel.replayIndex], which
 * changes many times a second and is kept apart so only what draws it has to update.
 */
data class ReplaySession(
    val file: TrackFile,
    val playing: Boolean = true,
    val speed: Int = 1,
)

/**
 * The Tracks screen. [visible] are the tracks switched on to be drawn (SmartNav's "view on map");
 * [replay] is the one being replayed. Tracks are read once and kept in [loaded].
 */
data class TracksUiState(
    val workspaceTracks: List<TrackFile> = emptyList(),
    /** Tracks opened from elsewhere on disk, listed after the workspace's. */
    val openedTracks: List<TrackFile> = emptyList(),
    val loaded: Map<String, Track> = emptyMap(),
    val visible: Set<String> = emptySet(),
    val loading: Set<String> = emptySet(),
    val errors: Map<String, UiText> = emptyMap(),
    val replay: ReplaySession? = null,
    /** A replay that just reached its end and closed, for the "finished" message, until dismissed. */
    val completedReplay: TrackFile? = null,
    val fetch: TrackFetchState = TrackFetchState.Idle,
    val pickError: UiText? = null,
    /** Workspace tracks waiting on the "delete?" answer. */
    val pendingDelete: List<TrackFile> = emptyList(),
    /** Why the last delete didn't remove everything, until the next one. */
    val deleteError: UiText? = null,
    /** The track the map should move to, and a counter so asking twice moves it again. */
    val focusPath: String? = null,
    val focusRequest: Int = 0,
    /** Each connected device's tracks, by device ID, once asked; not there means not listed yet. */
    val deviceTracks: Map<String, DeviceTracksState> = emptyMap(),
    /** The list shown: this computer's tracks (null), or a device's by its ID. */
    val source: String? = null,
    /** The track whose details are shown beside the map. */
    val selectedPath: String? = null,
) {
    val selected: TrackFile? get() = selectedPath?.let { path -> allTracks.firstOrNull { it.path == path } }

    /** [deviceId]'s tracks not on this computer yet, or none while it isn't listed. */
    fun newOn(deviceId: String): List<DeviceTrack> {
        val listed = deviceTracks[deviceId] as? DeviceTracksState.Listed ?: return emptyList()
        return listed.tracks.filterNot { TrackLayout.isOnComputer(it, listed.folder, workspaceTracks) }
    }

    fun isOnComputer(deviceId: String, track: DeviceTrack): Boolean {
        val listed = deviceTracks[deviceId] as? DeviceTracksState.Listed ?: return false
        return TrackLayout.isOnComputer(track, listed.folder, workspaceTracks)
    }

    val allTracks: List<TrackFile> get() = workspaceTracks + openedTracks.filter { opened -> workspaceTracks.none { it.path == opened.path } }

    fun isVisible(file: TrackFile) = file.path in visible

    /** Tracks in the workspace can be deleted; ones opened from elsewhere are only taken off the list. */
    fun isInWorkspace(file: TrackFile) = workspaceTracks.any { it.path == file.path }

    val visibleTracks: List<Track> get() = visible.mapNotNull { loaded[it] }

    val replayTrack: Track? get() = replay?.let { loaded[it.file.path] }

    val focusTrack: Track? get() = focusPath?.let { loaded[it] }
}
