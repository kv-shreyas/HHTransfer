package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.LoadRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.SaveRefreshRateUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What a live tool's ViewModel (Battery report, Antenna info) does with its devices, as SmartNav's
 * Battery test follows its readings: watches each ticked device with [watchDevice] at [tool]'s refresh
 * rate, and shows every change. Runs in the ViewModel's [scope].
 */
class LiveDeviceWatcher<T>(
    private val tool: Tool,
    private val scope: CoroutineScope,
    private val watchDevice: (deviceId: String, intervalMs: Long) -> Flow<Result<T>>,
    loadRefreshRate: LoadRefreshRateUseCase,
    private val saveRefreshRate: SaveRefreshRateUseCase,
    private val clock: () -> Long,
) {
    private val _state = MutableStateFlow(LiveToolState<T>(refreshRate = loadRefreshRate(tool)))
    val state: StateFlow<LiveToolState<T>> = _state.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    /**
     * Watches exactly [devices]: starts on each not watched yet (except one whose read failed, until
     * [read] tries it again) and stops on any no longer among them. What the tool does as devices are ticked.
     */
    fun watch(devices: List<UsbDevice>) {
        val ids = devices.map { it.id }.toSet()
        (jobs.keys - ids).forEach(::stop)
        ids.filter { it !in jobs && _state.value.reads[it] !is LiveRead.Failed }.forEach(::start)
    }

    /** Reads [deviceId] again now and goes on watching it: Read again, or Try again after a failure. */
    fun read(deviceId: String) {
        stop(deviceId)
        start(deviceId)
    }

    /** Stops every watch, keeping what was read: leaving the tool. */
    fun stopAll() = jobs.keys.toList().forEach(::stop)

    /** Reads each device every [rate] from now on, and next time too; the watches running go on at it. */
    fun setRefreshRate(rate: RefreshRate) {
        if (rate == _state.value.refreshRate) return
        saveRefreshRate(tool, rate)
        _state.update { it.copy(refreshRate = rate) }
        jobs.keys.toList().forEach { id ->
            jobs.remove(id)?.cancel()
            start(id)
        }
    }

    private fun start(deviceId: String) {
        // What was read stays up while it's read again; only a device with nothing to show says Reading.
        _state.update { state ->
            val shown = state.reads[deviceId] as? LiveRead.Read
            state.copy(reads = state.reads + (deviceId to (shown ?: LiveRead.Reading)), watching = state.watching + deviceId)
        }
        val intervalMs = _state.value.refreshRate.intervalMs
        jobs[deviceId] = scope.launch { watchDevice(deviceId, intervalMs).collect { onResult(deviceId, it) } }
    }

    private fun onResult(deviceId: String, result: Result<T>) {
        val read = result.fold({ LiveRead.Read(it, clock()) }, { LiveRead.Failed(it.toUiText()) })
        _state.update { state ->
            // A watch started again gives what is shown again first: it hasn't changed, so neither has its time.
            val same = (state.reads[deviceId] as? LiveRead.Read)?.takeIf { read is LiveRead.Read && it.value == read.value }
            state.copy(
                reads = state.reads + (deviceId to (same ?: read)),
                watching = if (read is LiveRead.Failed) state.watching - deviceId else state.watching,
            )
        }
    }

    private fun stop(deviceId: String) {
        jobs.remove(deviceId)?.cancel()
        _state.update { state ->
            // A device dropped before its first answer goes back to not read.
            val reads = if (state.reads[deviceId] == LiveRead.Reading) state.reads - deviceId else state.reads
            state.copy(reads = reads, watching = state.watching - deviceId)
        }
    }
}
