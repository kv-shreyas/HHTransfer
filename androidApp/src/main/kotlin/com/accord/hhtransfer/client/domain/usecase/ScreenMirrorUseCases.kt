package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.mirror.MirrorKey
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoint
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoll
import com.accord.hhtransfer.client.domain.model.mirror.MirrorTouchAction
import com.accord.hhtransfer.client.domain.repo.ScreenInput
import com.accord.hhtransfer.client.domain.repo.ScreenMirror
import javax.inject.Inject

class StartScreenMirrorUseCase @Inject constructor(private val mirror: ScreenMirror) {
    operator fun invoke(maxSize: Int): Boolean = mirror.start(maxSize)
}

class PollScreenMirrorUseCase @Inject constructor(private val mirror: ScreenMirror) {
    suspend operator fun invoke(afterSeq: Int, waitMs: Long): MirrorPoll = mirror.poll(afterSeq, waitMs)
}

class StopScreenMirrorUseCase @Inject constructor(private val mirror: ScreenMirror) {
    operator fun invoke() = mirror.stop()
}

class SendScreenTouchUseCase @Inject constructor(private val input: ScreenInput) {
    operator fun invoke(action: MirrorTouchAction, at: MirrorPoint): Boolean = input.touch(action, at)
}

class SendScreenPinchUseCase @Inject constructor(private val input: ScreenInput) {
    operator fun invoke(action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Boolean = input.pinch(action, first, second)
}

class SendScreenScrollUseCase @Inject constructor(private val input: ScreenInput) {
    operator fun invoke(at: MirrorPoint, horizontal: Float, vertical: Float): Boolean = input.scroll(at, horizontal, vertical)
}

class PressScreenKeyUseCase @Inject constructor(private val input: ScreenInput) {
    operator fun invoke(key: MirrorKey): Boolean = input.press(key)
}
