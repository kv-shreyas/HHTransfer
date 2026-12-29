package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.PressMirrorKeyUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorPinchUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorScrollUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorTouchUseCase
import com.accord.hhtransfer.domain.usecase.WatchScreenMirrorUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Screen mirror tool, like scrcpy for every ticked device: each one's screen, live while the tool is
 * open, with how many pictures a second arrive; and touches, pinches, scrolls and button presses played
 * on it, a device's in the order they were made. Moves that pile up while the link is busy are played as the latest alone,
 * so a drag keeps up with the pointer.
 */
class ScreenMirrorViewModel(
    private val watchMirror: WatchScreenMirrorUseCase,
    private val sendTouch: SendMirrorTouchUseCase,
    private val sendPinch: SendMirrorPinchUseCase,
    private val sendScroll: SendMirrorScrollUseCase,
    private val pressKey: PressMirrorKeyUseCase,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(ScreenMirrorUiState())
    val state: StateFlow<ScreenMirrorUiState> = _state.asStateFlow()

    private val mirrors = mutableMapOf<String, Job>()

    /** Each device's touches and presses, played one after another. */
    private val inputs = mutableMapOf<String, Channel<MirrorInput>>()

    /** Mirrors exactly [devices]: new ones start, ones no longer among them stop. */
    fun watch(devices: List<UsbDevice>) {
        val ids = devices.map { it.id }.toSet()
        (mirrors.keys - ids).forEach(::forget)
        devices.filter { it.id !in mirrors }.forEach(::start)
    }

    fun stopWatching() = mirrors.keys.toList().forEach(::forget)

    /** Starts [devices]' mirrors afresh: Reconnect, and Try again. */
    fun restart(devices: List<UsbDevice>) = devices.forEach { device ->
        forget(device.id)
        start(device)
    }

    /** Shows [device]'s mirror across the whole page. */
    fun maximize(device: UsbDevice) {
        if (device.id in mirrors) _state.update { it.copy(maximized = device.id) }
    }

    /** Back to every device's mirror side by side. */
    fun restore() = _state.update { it.copy(maximized = null) }

    fun touch(device: UsbDevice, action: MirrorTouchAction, at: MirrorPoint) = play(device.id, MirrorInput.Touch(action, at))

    fun pinch(device: UsbDevice, action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint) =
        play(device.id, MirrorInput.Pinch(action, first, second))

    fun scroll(device: UsbDevice, at: MirrorPoint, horizontal: Float, vertical: Float) =
        play(device.id, MirrorInput.Scroll(at, horizontal, vertical))

    fun press(device: UsbDevice, key: MirrorKey) = play(device.id, MirrorInput.Press(key))

    private fun start(device: UsbDevice) {
        _state.update { it.copy(mirrors = it.mirrors + (device.id to MirrorView.Starting)) }
        val arrivals = ArrayDeque<Long>()
        // Noted before it runs, so its first picture already counts as this device's.
        val mirror = viewModelScope.launch(start = CoroutineStart.LAZY) {
            watchMirror(device.id)
                .catch { error -> show(device.id, MirrorView.Failed(error.toUiText())) }
                .collect { frame ->
                    val now = clock()
                    arrivals.addLast(now)
                    while (now - arrivals.first() >= FPS_WINDOW_MS) arrivals.removeFirst()
                    show(device.id, MirrorView.Showing(frame, arrivals.size))
                }
        }
        mirrors[device.id] = mirror
        mirror.start()
    }

    private fun forget(deviceId: String) {
        mirrors.remove(deviceId)?.cancel()
        inputs.remove(deviceId)?.close()
        _state.update { it.copy(mirrors = it.mirrors - deviceId, maximized = it.maximized.takeIf { id -> id != deviceId }) }
    }

    private fun play(deviceId: String, input: MirrorInput) {
        if (deviceId !in mirrors) return
        val queue = inputs.getOrPut(deviceId) {
            Channel<MirrorInput>(Channel.UNLIMITED).also { channel -> viewModelScope.launch { playAll(deviceId, channel) } }
        }
        queue.trySend(input)
    }

    /** Plays [channel]'s inputs in order, a run of moves as its latest alone. */
    private suspend fun playAll(deviceId: String, channel: Channel<MirrorInput>) {
        var carried: MirrorInput? = null
        while (true) {
            var next = carried ?: channel.receiveCatching().getOrNull() ?: return
            carried = null
            while (next.isMove) {
                val queued = channel.tryReceive().getOrNull() ?: break
                if (!queued.isMove) {
                    carried = queued
                    break
                }
                next = queued
            }
            deliver(deviceId, next)
        }
    }

    /** A touch or press that fails is let go: the mirror itself says when the device can't be reached. */
    private suspend fun deliver(deviceId: String, input: MirrorInput) {
        when (input) {
            is MirrorInput.Touch -> sendTouch(deviceId, input.action, input.at)
            is MirrorInput.Pinch -> sendPinch(deviceId, input.action, input.first, input.second)
            is MirrorInput.Scroll -> sendScroll(deviceId, input.at, input.horizontal, input.vertical)
            is MirrorInput.Press -> pressKey(deviceId, input.key)
        }
    }

    private fun show(deviceId: String, view: MirrorView) {
        // A device stopped meanwhile stays stopped.
        if (deviceId in mirrors) _state.update { it.copy(mirrors = it.mirrors + (deviceId to view)) }
    }

    private companion object {
        const val FPS_WINDOW_MS = 1_000L
    }
}
