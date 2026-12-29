package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.domain.model.TrackPoint
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.model.trackFiles
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.TrackFileRemover
import com.accord.hhtransfer.domain.repository.TrackRepository
import com.accord.hhtransfer.domain.usecase.DeleteWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.ListDeviceTracksUseCase
import com.accord.hhtransfer.domain.usecase.ListWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.LoadTrackUseCase
import com.accord.hhtransfer.domain.usecase.PlanTrackFetchUseCase
import com.accord.hhtransfer.domain.usecase.TrackReplayTiming
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.asUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.tracks.DeviceTracksState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.tracks_not_a_track
import com.accord.hhtransfer.ui.tracks.replayClock
import com.accord.hhtransfer.ui.tracks.trackDistance
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private const val T0 = 1_786_000_000_000L

/** Five points a second apart, heading east at 17° N. */
private fun fivePoints() = (0 until 5).map { TrackPoint(T0 + it * 1_000L, 17.0, 78.0 + it * 0.001) }

private class FakeTracks(private val broken: Set<String> = emptySet()) : TrackRepository {
    val reads = mutableListOf<String>()
    override suspend fun read(file: TrackFile): Result<Track> {
        reads += file.path
        if (file.path in broken) return Result.failure(HostError.InvalidInput("${file.name} has no positions to show."))
        return Result.success(Track(file, fivePoints()))
    }
}

/** Deletes from [workspace]'s tracks folder, as the real remover deletes from disk. */
private class FakeRemover(private val workspace: TracksWorkspace, private val locked: Set<String> = emptySet()) : TrackFileRemover {
    val deleted = mutableListOf<String>()
    override suspend fun delete(file: TrackFile): Result<Unit> {
        if (file.path in locked) return Result.failure(HostError.InvalidInput("Couldn't delete ${file.name}. Is it open in another program?"))
        deleted += file.path
        workspace.folders = workspace.folders.map { folder -> folder.copy(files = folder.files.filterNot { it.path == file.path }) }
        return Result.success(Unit)
    }
}

private class TracksWorkspace(var folders: List<LocalFolder> = emptyList()) : LocalWorkspaceRepository {
    override suspend fun listFolders(root: String) = Result.success(folders)
    override suspend fun readFolder(path: String) = Result.success(folders.first { it.path == path })
    override suspend fun existing(root: String, files: List<WorkspaceFile>) = emptyList<String>()
    override suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean) = Result.success(Unit)
    override suspend fun writeTemporary(fileName: String, contents: String) = Result.success("/tmp/$fileName")
    override suspend fun copyInto(sourcePath: String, directory: String) = Result.success(Unit)
}

private class Scheduler : TransferScheduler {
    override val items = MutableStateFlow<List<TransferItem>>(emptyList())
    override fun enqueue(deviceId: String, request: TransferRequest): Long {
        val id = items.value.size + 1L
        items.value = items.value + TransferItem(id, deviceId, "Device $deviceId", request)
        return id
    }
    fun finish(id: Long, status: TransferStatus = TransferStatus.Completed(1)) {
        items.value = items.value.map { if (it.id == id) it.copy(status = status) else it }
    }
}

private class OneTrackPicker(var next: LocalPath? = null) : LocalPathPicker {
    var asked: Set<String>? = null
    override suspend fun pickFile() = next
    override suspend fun pickFile(title: String, extensions: Set<String>): LocalPath? = next.also { asked = extensions }
    override suspend fun pickDirectory() = null
    override suspend fun pickSaveLocation(suggestedName: String) = null
}

private const val ROOT_TRACKS = TrackLayout.REMOTE_PATH

private fun device(id: String) = UsbDevice(id, "Device $id", true, ConnectionState.Connected)

private val tracksFolder = LocalFolder(
    "tracks", "/ws/tracks",
    listOf(
        LocalFile("Device_b/tracks", "b.ATF", "/ws/tracks/Device_b/tracks/b.ATF", 46),
        LocalFile("Device_a/meta", "a.atf.meta", "/ws/tracks/Device_a/meta/a.atf.meta", 33),
        LocalFile("Device_a", "a.atf", "/ws/tracks/Device_a/a.atf", 92),
    ),
)

@OptIn(ExperimentalCoroutinesApi::class)
class TrackTest {
    private val a = TrackFile("00038_T_13Aug26_123825_PM.atf", "/ws/tracks/Device_a/00038_T_13Aug26_123825_PM.atf")
    private val b = TrackFile("b.atf", "/ws/tracks/b.atf")

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** What each device has in SmartNav's tracks folder; a device not here has no folder. */
    private val deviceTracks = DeviceTracks()

    private class Setup(
        val vm: TracksViewModel,
        val tracks: FakeTracks,
        val scheduler: Scheduler,
        val workspace: TracksWorkspace,
        val picker: OneTrackPicker,
        val remover: FakeRemover,
    )

    /** The view model on the test's clock, so replay delays run on virtual time. */
    private fun TestScope.setup(broken: Set<String> = emptySet(), locked: Set<String> = emptySet()): Setup {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val tracks = FakeTracks(broken)
        val scheduler = Scheduler()
        val workspace = TracksWorkspace()
        val picker = OneTrackPicker()
        val remover = FakeRemover(workspace, locked)
        val vm = TracksViewModel(
            ListWorkspaceTracksUseCase(workspace), LoadTrackUseCase(tracks), PlanTrackFetchUseCase(), DeleteWorkspaceTracksUseCase(remover), scheduler, picker,
            ListDeviceTracksUseCase(deviceTracks),
        )
        return Setup(vm, tracks, scheduler, workspace, picker, remover)
    }

    // ---- Domain

    @Test
    fun durationAndDistanceAreWorkedOutTheWaySmartNavDoes() {
        val track = Track(a, fivePoints())
        assertEquals("00038_T_13Aug26_123825_PM", a.title)
        assertEquals(5_000, track.durationMs, "4 s between first and last, plus SmartNav's extra second")
        assertEquals(4_000, track.replayLengthMs)
        assertEquals(2_000, track.elapsedAt(2))
        // 0.004° of longitude at 17° N is about 425.5 m.
        assertEquals(425.5, track.distanceMeters, 1.0)
        assertEquals(78.004, track.bounds.east, 1e-9)
        assertFailsWith<IllegalArgumentException> { Track(a, emptyList()) }
    }

    @Test
    fun onlyAtfFilesAnywhereInTheTracksFolderAreListed() = runTest {
        assertEquals(listOf("a.atf", "b.ATF"), tracksFolder.trackFiles().map { it.name })
        assertEquals("tracks/Device_b/tracks", tracksFolder.trackFiles()[1].location)

        val workspace = TracksWorkspace(listOf(LocalFolder("maps", "/ws/maps", emptyList())))
        assertTrue(ListWorkspaceTracksUseCase(workspace)("/ws").isEmpty(), "no tracks folder, no tracks")
        workspace.folders = listOf(tracksFolder)
        assertEquals(2, ListWorkspaceTracksUseCase(workspace)("/ws").size)
    }

    @Test
    fun eachDevicesTracksAreFetchedIntoItsOwnFolder() {
        val plan = PlanTrackFetchUseCase()("/ws", listOf(device("a"), UsbDevice("b", "Tab S9 · Bus 2", true)))
        assertEquals(
            listOf(
                "a" to TransferRequest.FetchDirectory("${SmartNavLayout.APP_ROOT}/tracks", "/ws/tracks/Device_a", "tracks"),
                "b" to TransferRequest.FetchDirectory("${SmartNavLayout.APP_ROOT}/tracks", "/ws/tracks/Tab_S9_Bus_2", "tracks"),
            ),
            plan,
        )
    }

    @Test
    fun replayStepsFollowTheRecordedGapDividedBySpeedButNoFasterThanATenth() {
        val track = Track(a, listOf(TrackPoint(T0, 1.0, 1.0), TrackPoint(T0 + 3_000, 1.0, 1.0), TrackPoint(T0 + 3_050, 1.0, 1.0)))
        assertEquals(3_000, TrackReplayTiming.delayAfter(track, 0, 1))
        assertEquals(300, TrackReplayTiming.delayAfter(track, 0, 10))
        assertEquals(100, TrackReplayTiming.delayAfter(track, 1, 1), "50 ms gap, held to the minimum")
        assertEquals(0, TrackReplayTiming.delayAfter(track, 2, 1), "nothing after the last point")
        assertEquals("01:05", replayClock(65_000))
        assertEquals("02:00:05", replayClock(7_205_000))
        assertEquals("425 m", trackDistance(425.5))
        assertEquals("12.34 km", trackDistance(12_345.0))
    }

    // ---- The list and fetching

    @Test
    fun fetchingQueuesOneDownloadPerDeviceAndListsTheTracksWhenTheyAreIn() = runTest {
        val s = setup()
        s.vm.refresh("/ws")
        runCurrent()
        assertTrue(s.vm.state.value.workspaceTracks.isEmpty())

        s.vm.fetchFromDevices(listOf(device("a"), device("b")))
        runCurrent()
        assertEquals(TrackFetchState.Running(0, 2), s.vm.state.value.fetch)
        s.vm.fetchFromDevices(listOf(device("a")))
        assertEquals(2, s.scheduler.items.value.size, "no second fetch while one runs")

        s.workspace.folders = listOf(tracksFolder)
        s.scheduler.finish(1)
        runCurrent()
        assertEquals(TrackFetchState.Running(1, 2), s.vm.state.value.fetch)
        s.scheduler.finish(2)
        runCurrent()
        assertEquals(TrackFetchState.Done, s.vm.state.value.fetch)
        assertEquals(listOf("a.atf", "b.ATF"), s.vm.state.value.workspaceTracks.map { it.name }, "listed again once all are in")
    }

    @Test
    fun aDeviceTabSaysWhichTracksAreNewAndFetchesOnlyThose() = runTest {
        val s = setup()
        // Device a's old.atf was fetched before, into its own folder; Device b has one of the same name.
        s.workspace.folders = listOf(LocalFolder("tracks", "/ws/tracks", listOf(LocalFile("Device_b", "old.atf", "/ws/tracks/Device_b/old.atf"))))
        deviceTracks.files["a"] = listOf(
            RemoteFile("old.atf", "$ROOT_TRACKS/old.atf", false, 10, 1_000),
            RemoteFile("new.atf", "$ROOT_TRACKS/new.atf", false, 20, 2_000),
            RemoteFile("notes.txt", "$ROOT_TRACKS/notes.txt", false, 5, 3_000),
        )
        s.vm.refresh("/ws")
        s.vm.listDevices(listOf(device("a"), device("c")))
        runCurrent()

        val listed = s.vm.state.value.deviceTracks.getValue("a") as DeviceTracksState.Listed
        assertEquals(listOf("new.atf", "old.atf"), listed.tracks.map { it.name }, "tracks only, newest first")
        assertEquals(listOf("new.atf", "old.atf"), s.vm.state.value.newOn("a").map { it.name }, "Device b's old.atf is not Device a's")
        assertEquals(DeviceTracksState.Listed("Device_c", emptyList()), s.vm.state.value.deviceTracks["c"], "no tracks folder is no tracks")

        s.workspace.folders = listOf(LocalFolder("tracks", "/ws/tracks", listOf(LocalFile("Device_a", "old.atf", "/ws/tracks/Device_a/old.atf"))))
        s.vm.refresh("/ws")
        runCurrent()
        assertEquals(listOf("new.atf"), s.vm.state.value.newOn("a").map { it.name })

        s.vm.fetchNewFrom(listOf(device("a")))
        assertEquals(
            listOf<TransferRequest>(TransferRequest.FetchFile("$ROOT_TRACKS/new.atf", "/ws/tracks/Device_a/new.atf", "new.atf")),
            s.scheduler.items.value.map { it.request },
        )
    }

    @Test
    fun selectingATrackReadsItForItsDetails() = runTest {
        val s = setup()
        s.workspace.folders = listOf(tracksFolder)
        s.vm.refresh("/ws")
        runCurrent()
        val file = s.vm.state.value.workspaceTracks.first()
        s.vm.select(file)
        runCurrent()
        assertEquals(file, s.vm.state.value.selected)
        assertTrue(file.path in s.vm.state.value.loaded)
        assertTrue(file.path !in s.vm.state.value.visible, "selecting doesn't put it on the map")

        s.vm.clearSelection()
        assertNull(s.vm.state.value.selected, "closing the details")
        assertEquals(listOf(file), s.vm.state.value.workspaceTracks.take(1), "the track stays listed")
    }

    @Test
    fun aFailedDownloadIsReported() = runTest {
        val s = setup()
        s.vm.refresh("/ws")
        s.vm.fetchFromDevices(listOf(device("a")))
        s.scheduler.finish(1, TransferStatus.Failed("no tracks folder".asUiText()))
        runCurrent()
        assertEquals(TrackFetchState.Failed(1, 1), s.vm.state.value.fetch)
    }

    @Test
    fun aTrackOpenedFromDiskIsListedAndShownAndOtherFilesAreRefused() = runTest {
        val s = setup()
        s.picker.next = LocalPath("/home/me/notes.txt", "notes.txt")
        s.vm.openFromDisk()
        runCurrent()
        assertEquals(setOf("atf"), s.picker.asked)
        assertEquals(uiText(Res.string.tracks_not_a_track, "notes.txt"), s.vm.state.value.pickError)

        s.picker.next = LocalPath("/home/me/pos_log.atf", "pos_log.atf", 103_914)
        s.vm.openFromDisk()
        runCurrent()
        assertNull(s.vm.state.value.pickError)
        assertEquals(listOf("/home/me/pos_log.atf"), s.vm.state.value.allTracks.map { it.path })
        assertTrue("/home/me/pos_log.atf" in s.vm.state.value.visible)
    }

    // ---- View on map

    @Test
    fun switchingATrackOnShowsItAndMovesTheMapToIt() = runTest {
        val s = setup()
        s.vm.setVisible(a, true)
        runCurrent()
        assertTrue(s.vm.state.value.isVisible(a))
        assertEquals(a.path, s.vm.state.value.focusTrack?.file?.path)
        val focus = s.vm.state.value.focusRequest

        s.vm.setVisible(a, false)
        assertFalse(s.vm.state.value.isVisible(a))
        s.vm.setVisible(a, true)
        runCurrent()
        assertTrue(s.vm.state.value.focusRequest > focus, "switching on again moves the map again")
    }

    @Test
    fun aTrackThatCantBeReadStaysOffWithItsReason() = runTest {
        val s = setup(broken = setOf(b.path))
        s.vm.setVisible(b, true)
        runCurrent()
        assertFalse(s.vm.state.value.isVisible(b))
        assertEquals(UiText.Raw("b.atf has no positions to show."), s.vm.state.value.errors[b.path])
    }

    // ---- Replay

    @Test
    fun replayStepsMoveOnlyThePositionNotTheScreenState() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        runCurrent()
        val emitted = mutableListOf<TracksUiState>()
        val watcher = launch { s.vm.state.collect { emitted += it } }
        runCurrent()
        emitted.clear()

        advanceTimeBy(3_001)
        assertEquals(3, s.vm.replayIndex.value)
        assertTrue(emitted.isEmpty(), "the list and panel don't update while the replay moves")
        watcher.cancel()
    }

    @Test
    fun aReplayStepsAtTheRecordedPaceThenClosesAndSaysItFinished() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        runCurrent()
        assertEquals(0, s.vm.replayIndex.value)
        advanceTimeBy(1_001)
        assertEquals(1, s.vm.replayIndex.value, "points are a second apart")
        advanceTimeBy(2_000)
        assertEquals(a.path, s.vm.state.value.replay?.file?.path, "still replaying before the end")
        assertNull(s.vm.state.value.completedReplay)

        advanceTimeBy(1_001)
        runCurrent()
        assertNull(s.vm.state.value.replay, "the replay and its controls close at the end")
        assertEquals(a, s.vm.state.value.completedReplay, "for the finished message")

        s.vm.dismissCompletedReplay()
        assertNull(s.vm.state.value.completedReplay)
        s.vm.startReplay(a)
        runCurrent()
        assertEquals(0, s.vm.replayIndex.value, "replaying again starts at the beginning")
    }

    @Test
    fun startingAnotherReplayClearsTheFinishedMessage() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(a, s.vm.state.value.completedReplay)
        s.vm.startReplay(b)
        runCurrent()
        assertNull(s.vm.state.value.completedReplay)
    }

    @Test
    fun theListsReplayButtonStartsPausesAndResumes() = runTest {
        val s = setup()
        s.vm.toggleReplay(a)
        runCurrent()
        assertEquals(true, s.vm.state.value.replay?.playing, "starts")
        advanceTimeBy(1_001)

        s.vm.toggleReplay(a)
        assertEquals(false, s.vm.state.value.replay?.playing, "pauses")
        advanceTimeBy(5_000)
        assertEquals(1, s.vm.replayIndex.value)

        s.vm.toggleReplay(a)
        assertEquals(true, s.vm.state.value.replay?.playing, "resumes where it was")
        advanceTimeBy(1_001)
        assertEquals(2, s.vm.replayIndex.value)

        s.vm.toggleReplay(b)
        runCurrent()
        assertEquals(b.path, s.vm.state.value.replay?.file?.path, "another track's button replays that one from the start")
        assertEquals(0, s.vm.replayIndex.value)
    }

    @Test
    fun aFasterSpeedAppliesFromTheNextPoint() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        runCurrent()
        s.vm.setSpeed(5)
        advanceTimeBy(1_001)
        assertEquals(1, s.vm.replayIndex.value, "the step already waiting keeps its second")
        advanceTimeBy(201)
        assertEquals(2, s.vm.replayIndex.value, "1 s / 5 = 200 ms")
        assertFailsWith<IllegalArgumentException> { s.vm.setSpeed(3) }
    }

    @Test
    fun pausingHoldsThePlaceSeekingMovesItAndStoppingEndsIt() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        runCurrent()
        advanceTimeBy(1_001)
        s.vm.pause()
        advanceTimeBy(10_000)
        assertEquals(1, s.vm.replayIndex.value)

        s.vm.seekTo(3)
        advanceTimeBy(10_000)
        assertEquals(3, s.vm.replayIndex.value, "seeking while paused stays paused")
        s.vm.seekTo(99)
        assertEquals(4, s.vm.replayIndex.value, "past the end stops at the last point")

        s.vm.seekTo(0)
        s.vm.play()
        advanceTimeBy(1_001)
        assertEquals(1, s.vm.replayIndex.value)

        s.vm.stopReplay()
        assertNull(s.vm.state.value.replay)
        advanceTimeBy(10_000)
        assertEquals(1, s.vm.replayIndex.value, "a stopped replay doesn't move")
    }

    @Test
    fun theReplayedTrackIsntCountedAsSwitchedOn() = runTest {
        val s = setup()
        s.vm.startReplay(a)
        runCurrent()
        assertIs<Track>(s.vm.state.value.replayTrack)
        assertFalse(s.vm.state.value.isVisible(a), "replay and view on map are separate, as in SmartNav")
    }

    // ---- Deleting

    @Test
    fun onlyFilesInsideTheWorkspacesTracksFolderAreDeleted() = runTest {
        val workspace = TracksWorkspace(listOf(tracksFolder))
        val remover = FakeRemover(workspace)
        val inside = TrackFile("a.atf", "/ws/tracks/Device_a/a.atf")
        val elsewhere = TrackFile("pos_log.atf", "/home/me/pos_log.atf")
        val sneaky = TrackFile("x.atf", "/ws/tracks/../maps/x.atf")
        val lookalike = TrackFile("y.atf", "/ws/tracks_old/y.atf")
        val result = DeleteWorkspaceTracksUseCase(remover)("/ws/", listOf(inside, elsewhere, sneaky, lookalike))
        assertEquals(listOf(inside), result.deleted)
        assertEquals(setOf(elsewhere, sneaky, lookalike), result.failed.keys)
        assertEquals(listOf(inside.path), remover.deleted, "nothing outside the tracks folder was touched")
    }

    @Test
    fun deletingAsksFirstThenRemovesTheTrackEverywhere() = runTest {
        val s = setup()
        s.workspace.folders = listOf(tracksFolder)
        s.vm.refresh("/ws")
        runCurrent()
        val a = s.vm.state.value.workspaceTracks.first { it.name == "a.atf" }
        s.vm.setVisible(a, true)
        s.vm.startReplay(a)
        runCurrent()

        s.vm.askDelete(listOf(a))
        assertEquals(listOf(a), s.vm.state.value.pendingDelete)
        s.vm.confirmDelete(accept = false)
        runCurrent()
        assertTrue(s.remover.deleted.isEmpty(), "cancelling deletes nothing")
        assertTrue(s.vm.state.value.pendingDelete.isEmpty())

        s.vm.askDelete(listOf(a))
        s.vm.confirmDelete(accept = true)
        runCurrent()
        assertEquals(listOf(a.path), s.remover.deleted)
        val state = s.vm.state.value
        assertEquals(listOf("b.ATF"), state.workspaceTracks.map { it.name })
        assertFalse(state.isVisible(a))
        assertNull(state.replay, "a deleted track's replay stops")
        assertNull(state.loaded[a.path])
        advanceTimeBy(10_000)
        assertNull(s.vm.state.value.replay)
    }

    @Test
    fun deleteAllTakesOnlyWorkspaceTracksAndReportsOnesThatCouldntGo() = runTest {
        val s = setup(locked = setOf("/ws/tracks/Device_b/tracks/b.ATF"))
        s.workspace.folders = listOf(tracksFolder)
        s.vm.refresh("/ws")
        s.picker.next = LocalPath("/home/me/pos_log.atf", "pos_log.atf")
        s.vm.openFromDisk()
        runCurrent()
        assertEquals(3, s.vm.state.value.allTracks.size)

        s.vm.askDelete(s.vm.state.value.allTracks)
        assertEquals(2, s.vm.state.value.pendingDelete.size, "a track opened from elsewhere is never offered for deletion")
        s.vm.confirmDelete(accept = true)
        runCurrent()
        assertEquals(listOf("/ws/tracks/Device_a/a.atf"), s.remover.deleted)
        assertEquals(UiText.Raw("Couldn't delete b.ATF. Is it open in another program?"), s.vm.state.value.deleteError)
        assertEquals(listOf("b.ATF", "pos_log.atf"), s.vm.state.value.allTracks.map { it.name })
    }

    @Test
    fun aTrackOpenedFromElsewhereIsOnlyTakenOffTheList() = runTest {
        val s = setup()
        s.picker.next = LocalPath("/home/me/pos_log.atf", "pos_log.atf")
        s.vm.openFromDisk()
        runCurrent()
        val opened = s.vm.state.value.allTracks.single()
        assertFalse(s.vm.state.value.isInWorkspace(opened))
        s.vm.removeFromList(opened)
        assertTrue(s.vm.state.value.allTracks.isEmpty())
        assertFalse(s.vm.state.value.isVisible(opened))
        assertTrue(s.remover.deleted.isEmpty(), "the file itself is left alone")
    }
}

/** SmartNav's tracks folder on each device, by device ID. */
private class DeviceTracks : RemoteFileRepository {
    val files = mutableMapOf<String, List<RemoteFile>>()
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> =
        files[deviceId]?.let { Result.success(it) } ?: Result.failure(HostError.Unexpected(IllegalStateException("no such folder")))
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}
