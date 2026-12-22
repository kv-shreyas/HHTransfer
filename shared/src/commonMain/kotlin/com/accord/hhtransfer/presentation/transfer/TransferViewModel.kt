package com.accord.hhtransfer.presentation.transfer

import com.accord.hhtransfer.resources.transfer_failed_fallback
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.UiText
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
    data class Failed(val reason: UiText) : TransferStatus
    data object Cancelled : TransferStatus

    val isFinished: Boolean get() = this is Completed || this is Failed || this is Cancelled
}

/** Accepts transfers to run in the shared queue shown on the Transfers screen. */
interface TransferScheduler {
    /** Every transfer this session, oldest first. */
    val items: StateFlow<List<TransferItem>>

    /** Queues [request] on [deviceId] and returns the new item's [TransferItem.id]. */
    fun enqueue(deviceId: String, request: TransferRequest): Long
}

/**
 * [deviceName] is captured when queued, so the row still makes sense after that phone is unplugged.
 * [queuedAtEpochMs] is when it was queued; [finishedAtEpochMs] is set once the transfer completes,
 * fails or is cancelled. Together they tell which transfers ran in the same go (see [DeviceTransferActivity.batch]).
 */
data class TransferItem(
    val id: Long,
    val deviceId: String,
    val deviceName: String,
    val request: TransferRequest,
    val status: TransferStatus = TransferStatus.Queued,
    val finishedAtEpochMs: Long? = null,
    val queuedAtEpochMs: Long = 0L,
)

/**
 * Each device has its own queue. Transfers to one device run one at a time, in order, while
 * different devices transfer in parallel.
 */
class TransferViewModel(
    private val repository: FileTransferRepository,
    private val pathPicker: LocalPathPicker,
    private val now: () -> Long = { 0L },
    private val deviceName: (deviceId: String) -> String = { it },
) : ViewModel(), TransferScheduler {

    private val _items = MutableStateFlow<List<TransferItem>>(emptyList())
    override val items: StateFlow<List<TransferItem>> = _items.asStateFlow()

    /** The device an upload finished on, so a screen showing that device can refresh. */
    private val _uploadCompleted = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val uploadCompleted: SharedFlow<String> = _uploadCompleted.asSharedFlow()

    private val queues = mutableMapOf<String, Channel<TransferItem>>()
    private var nextId = 0L

    fun sendFile(deviceId: String, remoteDirectory: String) = pickThenEnqueue(deviceId) {
        pathPicker.pickFile()?.let { TransferRequest.SendFile(it.path, remoteDirectory, it.name) }
    }

    fun sendDirectory(deviceId: String, remoteDirectory: String) = pickThenEnqueue(deviceId) {
        pathPicker.pickDirectory()?.let { TransferRequest.SendDirectory(it.path, remoteDirectory, it.name) }
    }

    fun download(deviceId: String, file: RemoteFile) = pickThenEnqueue(deviceId) {
        if (file.isDirectory) {
            pathPicker.pickDirectory()?.let { TransferRequest.FetchDirectory(file.path, it.path, file.name) }
        } else {
            pathPicker.pickSaveLocation(file.name)?.let { TransferRequest.FetchFile(file.path, it.path, file.name) }
        }
    }

    override fun enqueue(deviceId: String, request: TransferRequest): Long {
        val item = TransferItem(nextId++, deviceId, deviceName(deviceId), request, queuedAtEpochMs = now())
        _items.update { currentItems ->
            currentItems.filterNot { it.status.isFinished } + item
        }
        queueFor(deviceId).trySend(item)
        return item.id
    }

    fun cancel(id: Long) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        when (item.status) {
            TransferStatus.Queued -> setStatus(id, TransferStatus.Cancelled)
            is TransferStatus.Running -> repository.cancelActive(item.deviceId)
            else -> Unit
        }
    }

    fun clearFinished() = _items.update { items -> items.filterNot { it.status.isFinished } }

    private fun pickThenEnqueue(deviceId: String, pick: suspend () -> TransferRequest?) {
        viewModelScope.launch { pick()?.let { enqueue(deviceId, it) } }
    }

    private fun queueFor(deviceId: String): Channel<TransferItem> = queues.getOrPut(deviceId) {
        Channel<TransferItem>(Channel.UNLIMITED).also { queue ->
            viewModelScope.launch {
                for (item in queue) {
                    if (currentStatus(item.id) == TransferStatus.Queued) run(item)
                }
            }
        }
    }

    private suspend fun run(item: TransferItem) {
        val queued = TimeSource.Monotonic.markNow()
        // The clock starts at the first chunk, not here: execute first waits its turn on the phone's link
        // (behind a listing, a command or another transfer), and counting that wait made the speed shown
        // a fraction of the real one.
        var started: TimeSource.Monotonic.ValueTimeMark? = null
        setStatus(item.id, TransferStatus.Running(TransferProgress(0, 0), 0))
        // The SDK calls this on its own transfer thread for every chunk, and waits for it to return, so
        // whatever it does slows the transfer. Publish at most every PROGRESS_INTERVAL_MS (and always
        // the last chunk): each update copies the queue and redraws every screen showing it.
        var lastPublishedMs = -PROGRESS_INTERVAL_MS
        val result = repository.execute(item.deviceId, item.request) { progress ->
            val mark = started ?: TimeSource.Monotonic.markNow().also { started = it }
            val elapsedMs = mark.elapsedNow().inWholeMilliseconds
            val last = progress.totalBytes > 0 && progress.transferredBytes >= progress.totalBytes
            if (last || elapsedMs - lastPublishedMs >= PROGRESS_INTERVAL_MS) {
                lastPublishedMs = elapsedMs
                setStatus(item.id, TransferStatus.Running(progress, elapsedMs))
            }
        }
        val elapsedMs = (started ?: queued).elapsedNow().inWholeMilliseconds
        result
            .onSuccess {
                setStatus(item.id, TransferStatus.Completed(elapsedMs))
                if (item.request.direction == TransferDirection.Upload) _uploadCompleted.tryEmit(item.deviceId)
            }
            .onFailure { error ->
                val status = if (error is HostError.TransferCancelled) {
                    TransferStatus.Cancelled
                } else {
                    TransferStatus.Failed(error.toUiText(Res.string.transfer_failed_fallback))
                }
                setStatus(item.id, status)
            }
    }

    private fun currentStatus(id: Long) = _items.value.firstOrNull { it.id == id }?.status

    private fun setStatus(id: Long, status: TransferStatus) {
        val finishedAt = if (status.isFinished) now() else null
        _items.update { items ->
            items.map { if (it.id == id) it.copy(status = status, finishedAtEpochMs = finishedAt) else it }
        }
    }
}

/** How often a running transfer's progress is published: often enough to look live, rarely enough to cost nothing. */
private const val PROGRESS_INTERVAL_MS = 100L
