package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.presentation.port.ExternalToolLauncher
import com.accord.hhtransfer.presentation.port.ExternalToolProcess
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * [unavailableReason] is null when the Flash Station can be started on this computer. [message] is a
 * one-off note for the sidebar (it stopped with an error, or it is already open), cleared after a while.
 */
data class FlashStationUiState(
    val unavailableReason: String? = null,
    val isRunning: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
) {
    val isAvailable: Boolean get() = unavailableReason == null
}

/**
 * The Handheld OS Flash Station: a separate program for flashing the handhelds' OS.
 * HHTransfer only starts it and watches it; it keeps running on its own when HHTransfer closes,
 * so a flash in progress is never cut off.
 */
class FlashStationViewModel(
    private val launcher: ExternalToolLauncher,
    private val logger: AppLogger,
) : ViewModel() {

    private val _state = MutableStateFlow(FlashStationUiState(unavailableReason = launcher.unavailableReason()))
    val state: StateFlow<FlashStationUiState> = _state.asStateFlow()

    private var process: ExternalToolProcess? = null
    private var messageJob: Job? = null

    /** Starts the Flash Station, or brings its window to the front when it is already running. */
    fun open() {
        val running = process?.takeIf { it.isAlive }
        if (running != null) {
            viewModelScope.launch {
                if (!running.bringToFront()) show("OS Flash Station is already open.", isError = false)
            }
            return
        }
        launcher.unavailableReason()?.let { reason ->
            _state.update { it.copy(unavailableReason = reason) }
            show(reason, isError = true)
            return
        }
        launcher.launch()
            .onSuccess { started ->
                logger.i(TAG, "Started the OS Flash Station")
                process = started
                _state.update { it.copy(isRunning = true, unavailableReason = null) }
                watch(started)
            }
            .onFailure { error ->
                logger.e(TAG, "Couldn't start the OS Flash Station", error)
                show("Couldn't start the OS Flash Station: ${error.message ?: "unknown error"}", isError = true)
            }
    }

    fun dismissMessage() {
        messageJob?.cancel()
        _state.update { it.copy(message = null) }
    }

    private fun watch(started: ExternalToolProcess) {
        viewModelScope.launch {
            while (started.isAlive) delay(POLL_MS.milliseconds)
            if (process === started) process = null
            _state.update { it.copy(isRunning = false) }
            val code = started.exitCode
            logger.i(TAG, "OS Flash Station closed (exit code $code)")
            if (code != null && code != 0) show("OS Flash Station stopped with exit code $code.", isError = true)
        }
    }

    private fun show(message: String, isError: Boolean) {
        messageJob?.cancel()
        _state.update { it.copy(message = message, isError = isError) }
        messageJob = viewModelScope.launch {
            delay(MESSAGE_MS.milliseconds)
            _state.update { it.copy(message = null) }
        }
    }

    private companion object {
        const val TAG = "FlashStation"
        const val POLL_MS = 1_000L
        const val MESSAGE_MS = 6_000L
    }
}
