package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MirrorFrame
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorPoll
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.ScreenMirrorRepository
import com.accord.hhtransfer.domain.usecase.PressMirrorKeyUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorPinchUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorScrollUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorTouchUseCase
import com.accord.hhtransfer.domain.usecase.WatchScreenMirrorUseCase
import com.accord.hhtransfer.presentation.tools.MirrorView
import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** A device answering polls from [polls] in turn, then waiting until it's left; a device id in [refusing] won't start. */
private class Mirror(polls: List<MirrorPoll>, val refusing: Set<String> = emptySet()) : ScreenMirrorRepository {
    /** Holds the first touch down until completed, as a busy link would. */
    var busyLink: CompletableDeferred<Unit>? = null

    private val queue = ArrayDeque(polls)
    val calls = mutableListOf<String>()

    override suspend fun start(deviceId: String, maxSize: Int): Result<Boolean> {
        calls += "start $deviceId"
        return Result.success(deviceId !in refusing)
    }

    override suspend fun poll(deviceId: String, afterSeq: Int): Result<MirrorPoll> {
        calls += "poll $deviceId after $afterSeq"
        return Result.success(queue.removeFirstOrNull() ?: awaitCancellation())
    }

    override suspend fun stop(deviceId: String): Result<Unit> = Result.success(Unit).also { calls += "stop $deviceId" }

    override suspend fun touch(deviceId: String, action: MirrorTouchAction, at: MirrorPoint): Result<Unit> {
        calls += "touch $deviceId $action ${at.x},${at.y}"
        if (action == MirrorTouchAction.Down) busyLink?.await()
        return Result.success(Unit)
    }

    override suspend fun pinch(deviceId: String, action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Result<Unit> =
        Result.success(Unit).also { calls += "pinch $deviceId $action ${first.x},${first.y} ${second.x},${second.y}" }

    override suspend fun scroll(deviceId: String, at: MirrorPoint, horizontal: Float, vertical: Float): Result<Unit> =
        Result.success(Unit).also { calls += "scroll $deviceId ${at.x},${at.y} by $horizontal,$vertical" }

    override suspend fun press(deviceId: String, key: MirrorKey): Result<Unit> = Result.success(Unit).also { calls += "press $deviceId $key" }
}

private fun frame(seq: Int) = MirrorFrame(seq, 2, 4, byteArrayOf(seq.toByte()))

private fun tool(mirror: Mirror) = ScreenMirrorViewModel(
    WatchScreenMirrorUseCase(mirror), SendMirrorTouchUseCase(mirror), SendMirrorPinchUseCase(mirror), SendMirrorScrollUseCase(mirror),
    PressMirrorKeyUseCase(mirror),
) { 1_000L }

private fun unit(id: String) = UsbDevice(id, "Unit $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenMirrorTest {
    private val main = UnconfinedTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(main)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun picturesAreAskedForAfterTheLastAndADeviceThatStoppedIsStartedAgain() = runTest {
        val mirror = Mirror(listOf(MirrorPoll.Frame(frame(1)), MirrorPoll.Unchanged, MirrorPoll.NotRunning, MirrorPoll.Frame(frame(1))))
        val frames = WatchScreenMirrorUseCase(mirror)("a").take(2).toList()
        assertEquals(listOf(1, 1), frames.map { it.seq })
        assertEquals(
            listOf("start a", "poll a after 0", "poll a after 1", "poll a after 1", "start a", "poll a after 0", "stop a"),
            mirror.calls,
        )
    }

    @Test
    fun aDeviceThatWontMirrorSaysSo() = runTest {
        val error = runCatching { WatchScreenMirrorUseCase(Mirror(emptyList(), refusing = setOf("a")))("a").toList() }.exceptionOrNull()
        assertEquals(ValidationProblem.DeviceMirrorNotStarted, assertIs<HostError.Invalid>(error).problem)
    }

    @Test
    fun theToolMirrorsTheTickedDevicesAndPlaysTheirInputInOrder() {
        val mirror = Mirror(listOf(MirrorPoll.Frame(frame(1))), refusing = setOf("b"))
        val tool = tool(mirror)
        tool.watch(listOf(unit("a"), unit("b")))
        assertEquals(1, assertIs<MirrorView.Showing>(tool.state.value.mirrors["a"]).frame.seq)
        assertIs<MirrorView.Failed>(tool.state.value.mirrors["b"])

        tool.touch(unit("a"), MirrorTouchAction.Down, MirrorPoint(0.5f, 2f))
        tool.pinch(unit("a"), MirrorTouchAction.Down, MirrorPoint(-0.2f, 0.5f), MirrorPoint(0.8f, 0.5f))
        tool.scroll(unit("a"), MirrorPoint(0.5f, 0.5f), 0f, -1f)
        tool.press(unit("a"), MirrorKey.Back)
        assertEquals(
            listOf("touch a Down 0.5,1.0", "pinch a Down 0.0,0.5 0.8,0.5", "scroll a 0.5,0.5 by 0.0,-1.0", "press a Back"),
            mirror.calls.filter { it.split(' ').first() in setOf("touch", "pinch", "scroll", "press") },
        )

        tool.maximize(unit("a"))
        assertEquals("a", tool.state.value.maximized)
        tool.restore()
        assertEquals(null, tool.state.value.maximized)
        tool.maximize(unit("a"))

        tool.stopWatching()
        assertEquals(emptyMap(), tool.state.value.mirrors)
        assertEquals(null, tool.state.value.maximized, "a mirror that's left isn't full screen any more")
        assert("stop a" in mirror.calls) { "a mirror that's left stops on the device" }
    }

    @Test
    fun movesThatPileUpWhileTheLinkIsBusyArePlayedAsTheLatest() {
        val mirror = Mirror(listOf(MirrorPoll.Frame(frame(1))))
        val busy = CompletableDeferred<Unit>().also { mirror.busyLink = it }
        val tool = tool(mirror)
        tool.watch(listOf(unit("a")))

        tool.touch(unit("a"), MirrorTouchAction.Down, MirrorPoint(0f, 0f))
        listOf(0.1f, 0.2f, 0.3f).forEach { tool.touch(unit("a"), MirrorTouchAction.Move, MirrorPoint(it, it)) }
        tool.touch(unit("a"), MirrorTouchAction.Up, MirrorPoint(0.3f, 0.3f))
        busy.complete(Unit)

        assertEquals(
            listOf("touch a Down 0.0,0.0", "touch a Move 0.3,0.3", "touch a Up 0.3,0.3"),
            mirror.calls.filter { it.startsWith("touch") },
        )
    }
}
