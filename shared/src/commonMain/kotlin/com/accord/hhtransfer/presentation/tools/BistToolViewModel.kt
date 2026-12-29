package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.RunBistUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The BIST tool: SmartNav's built-in self-test on each ticked device, run once as it's ticked (as
 * SmartNav runs it on opening its BIST screen) and again on Run again.
 */
class BistToolViewModel(
    private val runBist: RunBistUseCase,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(BistToolUiState())
    val state: StateFlow<BistToolUiState> = _state.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    /** Tests each of [devices] not tested yet: what the tool does as devices are ticked. */
    fun runNew(devices: List<UsbDevice>) =
        devices.filter { it.id !in _state.value.runs }.forEach(::run)

    /** Tests every one of [devices] again now: Run again. */
    fun run(devices: List<UsbDevice>) = devices.forEach(::run)

    fun run(device: UsbDevice) {
        if (jobs[device.id]?.isActive == true) return
        // Each run starts afresh: an old result would read as this one's.
        _state.update { it.copy(runs = it.runs + (device.id to LiveRead.Reading)) }
        jobs[device.id] = viewModelScope.launch { show(device.id, runBist(device.id)) }
    }

    private fun show(deviceId: String, result: Result<BistReport>) {
        val run = result.fold({ LiveRead.Read(it, clock()) }, { LiveRead.Failed(it.toUiText()) })
        _state.update { it.copy(runs = it.runs + (deviceId to run)) }
    }
}
