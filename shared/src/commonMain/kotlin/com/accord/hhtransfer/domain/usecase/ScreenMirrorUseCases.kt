package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MirrorFrame
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorPoll
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.ScreenMirrorRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * A device's screen, picture by picture while collected: mirroring starts, each new picture is asked for
 * as soon as the last arrives (the device waits a moment for its screen to change), and mirroring stops
 * when collecting does. A device that stopped by itself is started again. Fails as the first request
 * that fails; a device that won't mirror is [ValidationProblem.DeviceMirrorNotStarted].
 */
class WatchScreenMirrorUseCase(private val repository: ScreenMirrorRepository) {
    operator fun invoke(deviceId: String, maxSize: Int = DEFAULT_MAX_SIZE): Flow<MirrorFrame> = flow {
        start(deviceId, maxSize)
        try {
            var seq = 0
            while (true) {
                when (val poll = repository.poll(deviceId, seq).getOrThrow()) {
                    is MirrorPoll.Frame -> {
                        seq = poll.frame.seq
                        emit(poll.frame)
                    }
                    MirrorPoll.Unchanged -> Unit
                    MirrorPoll.NotRunning -> {
                        start(deviceId, maxSize)
                        seq = 0
                    }
                }
            }
        } finally {
            withContext(NonCancellable) { repository.stop(deviceId) }
        }
    }

    private suspend fun start(deviceId: String, maxSize: Int) {
        if (!repository.start(deviceId, maxSize).getOrThrow()) throw HostError.Invalid(ValidationProblem.DeviceMirrorNotStarted)
    }

    companion object {
        /** The pictures' longest side: sharp on a desktop card, small enough to keep them coming quickly. */
        const val DEFAULT_MAX_SIZE = 1024
    }
}

/** One finger on a mirrored screen, kept on it. */
class SendMirrorTouchUseCase(private val repository: ScreenMirrorRepository) {
    suspend operator fun invoke(deviceId: String, action: MirrorTouchAction, at: MirrorPoint): Result<Unit> =
        repository.touch(deviceId, action, at.onScreen())
}

/** Two fingers on a mirrored screen, a pinch to zoom, each kept on it. */
class SendMirrorPinchUseCase(private val repository: ScreenMirrorRepository) {
    suspend operator fun invoke(deviceId: String, action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Result<Unit> =
        repository.pinch(deviceId, action, first.onScreen(), second.onScreen())
}

/** A mouse wheel turned over a mirrored screen. */
class SendMirrorScrollUseCase(private val repository: ScreenMirrorRepository) {
    suspend operator fun invoke(deviceId: String, at: MirrorPoint, horizontal: Float, vertical: Float): Result<Unit> =
        repository.scroll(deviceId, at.onScreen(), horizontal, vertical)
}

class PressMirrorKeyUseCase(private val repository: ScreenMirrorRepository) {
    suspend operator fun invoke(deviceId: String, key: MirrorKey): Result<Unit> = repository.press(deviceId, key)
}
