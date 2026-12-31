package com.accord.hhtransfer.presentation.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.DeviceVerification
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.domain.model.VersionField
import com.accord.hhtransfer.domain.model.VerificationExportMode
import com.accord.hhtransfer.domain.model.VerificationRecord
import com.accord.hhtransfer.domain.model.VerificationSources
import com.accord.hhtransfer.domain.usecase.LoadVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.VerifyDeviceUseCase
import com.accord.hhtransfer.domain.usecase.ExportVerificationUseCase
import com.accord.hhtransfer.domain.usecase.LoadVerificationRunningFileUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationRunningFileUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.vf_added
import com.accord.hhtransfer.resources.vf_saved

/**
 * The Verification tool: checks the OS, SmartNav and receiver firmware versions of each ticked device
 * against the ones entered, and (when on) that the staged database, maps and passwords are on it at the
 * same size and BIST finds it healthy, and says whether each device
 * passed. What is checked is kept for the next run of the app. The results are exported to an Excel
 * workbook, filed by serial number: by default the running file, chosen once and added to each time.
 */
class VerificationToolViewModel(
    private val verifyDevice: VerifyDeviceUseCase,
    loadPlan: LoadVerificationPlanUseCase,
    private val savePlan: SaveVerificationPlanUseCase,
    private val exportResults: ExportVerificationUseCase,
    loadRunningFile: LoadVerificationRunningFileUseCase,
    private val saveRunningFile: SaveVerificationRunningFileUseCase,
    private val picker: LocalPathPicker,
    private val formatter: DisplayFormatter,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(VerificationToolUiState(plan = loadPlan(), runningFile = loadRunningFile()))
    val state: StateFlow<VerificationToolUiState> = _state.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    fun setExpected(field: VersionField, value: String) =
        _state.update { it.copy(plan = it.plan.copy(versions = it.plan.versions.with(field, value))) }

    fun setBist(on: Boolean) = _state.update { it.copy(plan = it.plan.copy(bist = on)) }

    fun setStagedFiles(on: Boolean) = _state.update { it.copy(plan = it.plan.copy(stagedFiles = on)) }

    /** Checks every one of [devices] against the plan as it is now, the staged files taken from [sources]: Verify. */
    fun verify(devices: List<UsbDevice>, sources: VerificationSources) {
        val plan = _state.value.plan
        if (plan.isEmpty || devices.isEmpty()) return
        savePlan(plan)
        // Results against another plan would read as this one's.
        _state.update { it.copy(verifiedAgainst = plan, runs = emptyMap()) }
        devices.forEach { verify(it, plan, sources) }
    }

    /** Checks each of [devices] not checked yet against the last Verify's plan: what the tool does as devices are ticked. */
    fun verifyNew(devices: List<UsbDevice>, sources: VerificationSources) {
        val plan = _state.value.verifiedAgainst ?: return
        devices.filter { it.id !in _state.value.runs }.forEach { verify(it, plan, sources) }
    }

    /** Checks [device] against the last Verify's plan (the one entered, before any): its card's button. */
    fun verify(device: UsbDevice, sources: VerificationSources) {
        val plan = _state.value.verifiedAgainst ?: _state.value.plan.takeUnless { it.isEmpty } ?: return
        if (_state.value.verifiedAgainst == null) {
            savePlan(plan)
            _state.update { it.copy(verifiedAgainst = plan) }
        }
        verify(device, plan, sources)
    }

    /** Adds [devices]' results to the running file, asking where it goes the first time: Export's default. */
    fun exportToRunningFile(devices: List<UsbDevice>) = export(devices, VerificationExportMode.AddToRunningFile) {
        _state.value.runningFile ?: chooseRunningFile()
    }

    /** Picks another running file, then adds [devices]' results to it. */
    fun changeRunningFile(devices: List<UsbDevice>) = export(devices, VerificationExportMode.AddToRunningFile) { chooseRunningFile() }

    /** Saves [devices]' results alone as a workbook where the person chooses; the running file stays as it is. */
    fun exportToNewFile(devices: List<UsbDevice>) = export(devices, VerificationExportMode.NewFile) {
        picker.pickSaveLocation(FILE_NAME)?.path?.let(::asWorkbook)
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private suspend fun chooseRunningFile(): String? {
        val path = picker.pickFileToAddTo(FILE_NAME)?.path?.let(::asWorkbook) ?: return null
        saveRunningFile(path)
        _state.update { it.copy(runningFile = path) }
        return path
    }

    private fun export(devices: List<UsbDevice>, mode: VerificationExportMode, target: suspend () -> String?) {
        val runs = _state.value.runs
        val records = devices.mapNotNull { device ->
            (runs[device.id] as? LiveRead.Read)?.let { VerificationRecord(device.label, formatter.date(it.atEpochMs), it.value) }
        }
        if (records.isEmpty() || _state.value.isExporting) return
        viewModelScope.launch {
            val path = target() ?: return@launch
            _state.update { it.copy(isExporting = true, message = null) }
            val name = fileNameOf(path)
            val message = exportResults(path, records, mode).fold(
                onSuccess = { inFile ->
                    when (mode) {
                        VerificationExportMode.AddToRunningFile -> uiText(Res.string.vf_added, records.size, name, inFile)
                        VerificationExportMode.NewFile -> uiText(Res.string.vf_saved, records.size, name)
                    }
                },
                onFailure = { it.toUiText() },
            )
            _state.update { it.copy(isExporting = false, message = message) }
        }
    }

    private fun verify(device: UsbDevice, plan: VerificationPlan, sources: VerificationSources) {
        jobs[device.id]?.cancel()
        _state.update { it.copy(runs = it.runs + (device.id to LiveRead.Reading)) }
        jobs[device.id] = viewModelScope.launch { show(device.id, verifyDevice(device.id, plan, sources)) }
    }

    private fun show(deviceId: String, result: Result<DeviceVerification>) {
        val run = result.fold({ LiveRead.Read(it, clock()) }, { LiveRead.Failed(it.toUiText()) })
        _state.update { it.copy(runs = it.runs + (deviceId to run)) }
    }

    /** [path], ending in .xlsx: the picker takes whatever name is typed. */
    private fun asWorkbook(path: String): String = if (path.endsWith(EXTENSION, ignoreCase = true)) path else path + EXTENSION

    private companion object {
        const val EXTENSION = ".xlsx"
        const val FILE_NAME = "verification-results$EXTENSION"
    }
}
