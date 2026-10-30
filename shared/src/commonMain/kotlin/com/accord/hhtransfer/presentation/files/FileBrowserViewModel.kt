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

data class FileBrowserUiState(
    val currentPath: String,
    val files: List<RemoteFile> = emptyList(),
    val isLoading: Boolean = false,
    val message: String? = null,
)

class FileBrowserViewModel(
    initialPath: String,
    private val repository: RemoteFileRepository,
    private val listFiles: ListRemoteFilesUseCase,
    private val createFolder: CreateRemoteFolderUseCase,
    private val renameFile: RenameRemoteFileUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(FileBrowserUiState(currentPath = initialPath))
    val state: StateFlow<FileBrowserUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun open(path: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, message = null) }
            listFiles(path)
                .onSuccess { files ->
                    _state.update { it.copy(currentPath = path, files = files, isLoading = false) }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, message = error.message) }
                }
        }
    }

    fun refresh() = open(_state.value.currentPath)

    fun navigateUp() = open(RemotePath.parent(_state.value.currentPath))

    fun createFolder(name: String) = mutate { createFolder(_state.value.currentPath, name) }

    fun rename(file: RemoteFile, newName: String) = mutate { renameFile(file.path, newName) }

    fun delete(file: RemoteFile) = mutate { repository.delete(file.path) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun mutate(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action()
                .onSuccess { refresh() }
                .onFailure { error -> _state.update { it.copy(message = error.message) } }
        }
    }
}
