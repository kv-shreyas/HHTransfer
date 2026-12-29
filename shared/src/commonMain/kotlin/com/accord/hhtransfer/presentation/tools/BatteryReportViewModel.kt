package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.NamedBatteryReport
import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.ExportBatteryReportUseCase
import com.accord.hhtransfer.domain.usecase.LoadRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.SaveRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.WatchBatteryReportUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.br_exported
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Battery report tool: each ticked device's battery watched live while the tool is open (see
 * [LiveDeviceWatcher]), and what was read saved as a CSV file on this computer.
 */
class BatteryReportViewModel(
    watchReport: WatchBatteryReportUseCase,
    loadRefreshRate: LoadRefreshRateUseCase,
    saveRefreshRate: SaveRefreshRateUseCase,
    private val exportReport: ExportBatteryReportUseCase,
    private val pathPicker: LocalPathPicker,
    clock: () -> Long,
) : ViewModel() {

    private val watcher = LiveDeviceWatcher<BatteryReport>(
        Tool.BatteryReport, viewModelScope, watchReport::invoke, loadRefreshRate, saveRefreshRate, clock,
    )

    private val _state = MutableStateFlow(BatteryReportUiState(live = watcher.state.value))
    val state: StateFlow<BatteryReportUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { watcher.state.collect { live -> _state.update { it.copy(live = live) } } }
    }

    fun watch(devices: List<UsbDevice>) = watcher.watch(devices)

    fun stopWatching() = watcher.stopAll()

    /** Reads every one of [devices] again now and goes on watching them: Read again. */
    fun read(devices: List<UsbDevice>) = devices.forEach(::read)

    fun read(device: UsbDevice) = watcher.read(device.id)

    fun setRefreshRate(rate: RefreshRate) = watcher.setRefreshRate(rate)

    /** Saves what was read from [devices] (those with a report) as a CSV file where the person chooses. */
    fun export(devices: List<UsbDevice>) {
        val reads = _state.value.live.reads
        val reports = devices.mapNotNull { device ->
            (reads[device.id] as? LiveRead.Read)?.let { NamedBatteryReport(device.label, it.atEpochMs, it.value) }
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
