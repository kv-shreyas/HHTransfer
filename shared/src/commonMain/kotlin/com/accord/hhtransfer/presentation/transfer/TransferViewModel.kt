package com.accord.hhtransfer.presentation.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TransferStatus {
    data object Queued : TransferStatus
    data class Running(val progress: TransferProgress, val elapsedMs: Long) : TransferStatus
    data class Completed(val elapsedMs: Long) : TransferStatus
    data class Failed(val reason: String) : TransferStatus
    data object Cancelled : TransferStatus

    val isFinished: Boolean get() = this is Completed || this is Failed || this is Cancelled
}

data class TransferItem(val id: Long, val request: TransferRequest, val status: TransferStatus = TransferStatus.Queued)

class TransferViewModel(
    private val repository: FileTransferRepository,
    private val pathPicker: LocalPathPicker,
) : ViewModel() {

    private val _items = MutableStateFlow<List<TransferItem>>(emptyList())
    val items: StateFlow<List<TransferItem>> = _items.asStateFlow()

    private val _uploadCompleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val uploadCompleted: SharedFlow<Unit> = _uploadCompleted.asSharedFlow()

    private val queue = Channel<TransferItem>(Channel.UNLIMITED)
    private var nextId = 0L

    init {
        viewModelScope.launch {
            for (item in queue) {
                if (currentStatus(item.id) == TransferStatus.Queued) run(item)
            }
        }
    }

    fun sendFile(remoteDirectory: String) = pickThenEnqueue {
        pathPicker.pickFile()?.let { TransferRequest.SendFile(it.path, remoteDirectory, it.name) }
    }

    fun sendDirectory(remoteDirectory: String) = pickThenEnqueue {
        pathPicker.pickDirectory()?.let { TransferRequest.SendDirectory(it.path, remoteDirectory, it.name) }
    }

    fun download(file: RemoteFile) = pickThenEnqueue {
        if (file.isDirectory) {
            pathPicker.pickDirectory()?.let { TransferRequest.FetchDirectory(file.path, it.path, file.name) }
        } else {
            pathPicker.pickSaveLocation(file.name)?.let { TransferRequest.FetchFile(file.path, it.path, file.name) }
        }
    }

    fun enqueue(request: TransferRequest) {
        val item = TransferItem(nextId++, request)
        _items.update { it + item }
        queue.trySend(item)
    }

    fun cancel(id: Long) {
        when (currentStatus(id)) {
            TransferStatus.Queued -> setStatus(id, TransferStatus.Cancelled)
            is TransferStatus.Running -> repository.cancelActive()
            else -> Unit
        }
    }

    fun clearFinished() = _items.update { items -> items.filterNot { it.status.isFinished } }

    private fun pickThenEnqueue(pick: suspend () -> TransferRequest?) {
        viewModelScope.launch { pick()?.let(::enqueue) }
    }

    private suspend fun run(item: TransferItem) {
        val started = TimeSource.Monotonic.markNow()
        setStatus(item.id, TransferStatus.Running(TransferProgress(0, 0), 0))
        val result = repository.execute(item.request) { progress ->
            setStatus(item.id, TransferStatus.Running(progress, started.elapsedNow().inWholeMilliseconds))
        }
        val elapsedMs = started.elapsedNow().inWholeMilliseconds
        result
            .onSuccess {
                setStatus(item.id, TransferStatus.Completed(elapsedMs))
                if (item.request.direction == TransferDirection.Upload) _uploadCompleted.tryEmit(Unit)
            }
            .onFailure { error ->
                val status = if (error is HostError.TransferCancelled) {
                    TransferStatus.Cancelled
                } else {
                    TransferStatus.Failed(error.message ?: "Transfer failed.")
                }
                setStatus(item.id, status)
            }
    }

    private fun currentStatus(id: Long) = _items.value.firstOrNull { it.id == id }?.status

    private fun setStatus(id: Long, status: TransferStatus) = _items.update { items ->
        items.map { if (it.id == id) it.copy(status = status) else it }
    }
}
