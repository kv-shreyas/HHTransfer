package com.accord.hhtransfer.presentation.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    // Switching between devices comes back to the folder you were in on each one.
    private val lastPaths = mutableMapOf<String, String>()

    /** Shows [deviceId]'s files, or nothing when it is null. */
    fun showDevice(deviceId: String?) {
        val current = _state.value
        if (deviceId == current.deviceId) return
        current.deviceId?.let { lastPaths[it] = current.currentPath }
        loadJob?.cancel()
        val path = deviceId?.let { lastPaths[it] } ?: initialPath
        // A device starts with its own history, but keeps the order and layout chosen.
        _state.value = FileBrowserUiState(currentPath = path, deviceId = deviceId, sort = current.sort, view = current.view)
        if (deviceId != null) open(path)
    }

    /** Opens the folder at [path]; Back returns to the one open now. */
    fun open(path: String) = load(path) { state ->
        if (path == state.currentPath) state else state.copy(backStack = state.backStack + state.currentPath, forwardStack = emptyList())
    }

    fun refresh() = load(_state.value.currentPath) { it }

    fun navigateUp() = open(RemotePath.parent(_state.value.currentPath))

    /** The folder open before this one. */
    fun back() {
        val state = _state.value
        val previous = state.backStack.lastOrNull() ?: return
        load(previous) { it.copy(backStack = it.backStack.dropLast(1), forwardStack = it.forwardStack + it.currentPath) }
    }

    /** The folder Back left. */
    fun forward() {
        val state = _state.value
        val next = state.forwardStack.lastOrNull() ?: return
        load(next) { it.copy(forwardStack = it.forwardStack.dropLast(1), backStack = it.backStack + it.currentPath) }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    /** Orders by [column]; the same column again turns the order round. */
    fun sortBy(column: FileSortColumn) = _state.update { it.copy(sort = it.sort.next(column)) }

    fun setView(view: FileView) = _state.update { it.copy(view = view) }

    /** Selects the item at [path], or clears the selection with null. */
    fun select(path: String?) = _state.update { it.copy(selectedPath = path) }

    /**
     * Lists [path] and, once it has loaded, applies [history] to the state as it was (Back and Forward
     * move only after the folder opened). A new folder starts with no search and nothing selected; a
     * refresh keeps both while the selected item is still there.
     */
    private fun load(path: String, history: (FileBrowserUiState) -> FileBrowserUiState) {
        val deviceId = _state.value.deviceId ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, message = null) }
            listFiles(deviceId, path)
                .onSuccess { files ->
                    _state.update { state ->
                        val moved = path != state.currentPath
                        history(state).copy(
                            currentPath = path,
                            files = files,
                            isLoading = false,
                            query = if (moved) "" else state.query,
                            selectedPath = state.selectedPath.takeIf { !moved && files.any { f -> f.path == it } },
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, message = error.toUiText()) }
                }
        }
    }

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
