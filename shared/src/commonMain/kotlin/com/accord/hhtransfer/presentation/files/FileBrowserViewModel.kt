package com.accord.hhtransfer.presentation.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.toUiText

/** [deviceId] is the device being browsed, or null when none is connected. */
data class FileBrowserUiState(
    val currentPath: String,
    val deviceId: String? = null,
    val files: List<RemoteFile> = emptyList(),
    val isLoading: Boolean = false,
    val message: UiText? = null,
)

class FileBrowserViewModel(
    private val initialPath: String,
    private val repository: RemoteFileRepository,
    private val listFiles: ListRemoteFilesUseCase,
    private val createFolder: CreateRemoteFolderUseCase,
    private val renameFile: RenameRemoteFileUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(FileBrowserUiState(currentPath = initialPath))
    val state: StateFlow<FileBrowserUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    // Switching between phones comes back to the folder you were in on each one.
    private val lastPaths = mutableMapOf<String, String>()

    /** Shows [deviceId]'s files, or nothing when it is null. */
    fun showDevice(deviceId: String?) {
        val current = _state.value
        if (deviceId == current.deviceId) return
        current.deviceId?.let { lastPaths[it] = current.currentPath }
        loadJob?.cancel()
        val path = deviceId?.let { lastPaths[it] } ?: initialPath
        _state.value = FileBrowserUiState(currentPath = path, deviceId = deviceId)
        if (deviceId != null) open(path)
    }

    fun open(path: String) {
        val deviceId = _state.value.deviceId ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, message = null) }
            listFiles(deviceId, path)
                .onSuccess { files ->
                    _state.update { it.copy(currentPath = path, files = files, isLoading = false) }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, message = error.toUiText()) }
                }
        }
    }

    fun refresh() = open(_state.value.currentPath)

    fun navigateUp() = open(RemotePath.parent(_state.value.currentPath))

    fun createFolder(name: String) = mutate { deviceId -> createFolder(deviceId, _state.value.currentPath, name) }

    fun rename(file: RemoteFile, newName: String) = mutate { deviceId -> renameFile(deviceId, file.path, newName) }

    fun delete(file: RemoteFile) = mutate { deviceId -> repository.delete(deviceId, file.path) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun mutate(action: suspend (deviceId: String) -> Result<Unit>) {
        val deviceId = _state.value.deviceId ?: return
        viewModelScope.launch {
            action(deviceId)
                .onSuccess { refresh() }
                .onFailure { error -> _state.update { it.copy(message = error.toUiText()) } }
        }
    }
}
