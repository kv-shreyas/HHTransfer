package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.usecase.SaveBatteryRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.LoadBatteryRefreshRateUseCase
import com.accord.hhtransfer.domain.model.BatteryRefreshRate
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.ExportBatteryReportUseCase
import com.accord.hhtransfer.domain.model.NamedBatteryReport
import com.accord.hhtransfer.domain.usecase.WatchBatteryReportUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.br_exported
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Battery report tool. While it is open each ticked device's battery is watched, as SmartNav's
 * Battery test follows its own: every change the device reports replaces what is shown. It also saves
 * what was read as a CSV file on this computer.
 */
class BatteryReportViewModel(
    private val watchReport: WatchBatteryReportUseCase,
    loadRefreshRate: LoadBatteryRefreshRateUseCase,
    private val saveRefreshRate: SaveBatteryRefreshRateUseCase,
    private val exportReport: ExportBatteryReportUseCase,
    private val pathPicker: LocalPathPicker,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(BatteryReportUiState(refreshRate = loadRefreshRate()))
    val state: StateFlow<BatteryReportUiState> = _state.asStateFlow()

    private val watches = mutableMapOf<String, Job>()

    /**
     * Watches exactly [devices]: starts on each not watched yet (except one whose read failed, until
     * [read] tries it again) and stops on any no longer among them. What the tool does as devices are ticked.
     */
    fun watch(devices: List<UsbDevice>) {
        val ids = devices.map { it.id }.toSet()
        (watches.keys - ids).forEach(::stopWatching)
        devices.filter { it.id !in watches && _state.value.reads[it.id] !is BatteryRead.Failed }.forEach { startWatching(it.id) }
    }

    /** Reads each device every [rate] from now on, and next time too; the watches running go on at it. */
    fun setRefreshRate(rate: BatteryRefreshRate) {
        if (rate == _state.value.refreshRate) return
        saveRefreshRate(rate)
        _state.update { it.copy(refreshRate = rate) }
        watches.keys.toList().forEach { id ->
            watches.remove(id)?.cancel()
            startWatching(id)
        }
    }

    /** Stops every watch, keeping what was read: leaving the tool. */
    fun stopWatching() = watches.keys.toList().forEach(::stopWatching)

    /** Reads every one of [devices] again now and goes on watching them: Read again. */
    fun read(devices: List<UsbDevice>) = devices.forEach(::read)

    /** Reads [device] again now and goes on watching it: Read again, or Try again after a failure. */
    fun read(device: UsbDevice) {
        stopWatching(device.id)
        startWatching(device.id)
    }

    private fun startWatching(deviceId: String) {
        // What was read stays up while it's read again; only a device with nothing to show says Reading.
        _state.update { state ->
            val shown = state.reads[deviceId] as? BatteryRead.Read
            state.copy(
                reads = state.reads + (deviceId to (shown ?: BatteryRead.Reading)),
                watching = state.watching + deviceId,
            )
        }
        watches[deviceId] = viewModelScope.launch {
            watchReport(deviceId, _state.value.refreshRate.intervalMs).collect { result ->
                val read = result.fold({ BatteryRead.Read(it, clock()) }, { BatteryRead.Failed(it.toUiText()) })
                _state.update { state ->
                    // A watch started again gives what is shown again first: it hasn't changed, so neither has its time.
                    val same = (state.reads[deviceId] as? BatteryRead.Read)?.takeIf { read is BatteryRead.Read && it.report == read.report }
                    state.copy(
                        reads = state.reads + (deviceId to (same ?: read)),
                        watching = if (read is BatteryRead.Failed) state.watching - deviceId else state.watching,
                    )
                }
            }
        }
    }

    private fun stopWatching(deviceId: String) {
        watches.remove(deviceId)?.cancel()
        _state.update { state ->
            // A device dropped before its first answer goes back to not read.
            val reads = if (state.reads[deviceId] == BatteryRead.Reading) state.reads - deviceId else state.reads
            state.copy(reads = reads, watching = state.watching - deviceId)
        }
    }

    /** Saves what was read from [devices] (those with a report) as a CSV file where the person chooses. */
    fun export(devices: List<UsbDevice>) {
        val reports = devices.mapNotNull { device ->
            (_state.value.reads[device.id] as? BatteryRead.Read)?.let { NamedBatteryReport(device.label, it.atEpochMs, it.report) }
        }
        if (reports.isEmpty()) return
        viewModelScope.launch {
            val target = pathPicker.pickSaveLocation(FILE_NAME) ?: return@launch
            val result = exportReport(target.path, reports)
            _state.update { state ->
                state.copy(message = result.fold({ uiText(Res.string.br_exported, target.name) }, { it.toUiText() }))
            }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    override fun onCleared() = stopWatching()

    private companion object {
        const val FILE_NAME = "battery-report.csv"
    }
}
