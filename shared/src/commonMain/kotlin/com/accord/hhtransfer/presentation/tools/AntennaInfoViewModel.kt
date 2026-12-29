package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.LoadRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.SaveRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.WatchAntennaInfoUseCase
import kotlinx.coroutines.flow.StateFlow

/**
 * The Antenna info tool: each ticked device's antenna (the Antenna section of SmartNav's Battery test)
 * watched live while the tool is open (see [LiveDeviceWatcher]).
 */
class AntennaInfoViewModel(
    watchAntenna: WatchAntennaInfoUseCase,
    loadRefreshRate: LoadRefreshRateUseCase,
    saveRefreshRate: SaveRefreshRateUseCase,
    clock: () -> Long,
) : ViewModel() {

    private val watcher = LiveDeviceWatcher<AntennaInfo>(
        Tool.AntennaInfo, viewModelScope, watchAntenna::invoke, loadRefreshRate, saveRefreshRate, clock,
    )

    /** The tool's whole state: there is nothing it says besides its devices' reads. */
    val state: StateFlow<LiveToolState<AntennaInfo>> = watcher.state

    fun watch(devices: List<UsbDevice>) = watcher.watch(devices)

    fun stopWatching() = watcher.stopAll()

    /** Reads every one of [devices] again now and goes on watching them: Read again. */
    fun read(devices: List<UsbDevice>) = devices.forEach(::read)

    fun read(device: UsbDevice) = watcher.read(device.id)

    fun setRefreshRate(rate: RefreshRate) = watcher.setRefreshRate(rate)

    override fun onCleared() = stopWatching()
}
