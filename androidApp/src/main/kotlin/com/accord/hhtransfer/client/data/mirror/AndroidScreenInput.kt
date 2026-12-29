package com.accord.hhtransfer.client.data.mirror

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.mirror.MirrorKey
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoint
import com.accord.hhtransfer.client.domain.model.mirror.MirrorTouchAction
import com.accord.hhtransfer.client.domain.repo.ScreenInput
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Touches, pinches, scrolls and button presses from the host, injected as scrcpy injects them: into
 * whatever is on screen, which the system user may do (INJECT_EVENTS). Calls wait until the event is
 * delivered, so they must not run on the main thread.
 */
@Singleton
class AndroidScreenInput @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : ScreenInput {

    private val instrumentation = Instrumentation()

    /** When the gesture under way began: every event of one gesture carries it. */
    private var downTime = 0L

    @Synchronized
    override fun touch(action: MirrorTouchAction, at: MirrorPoint): Boolean = attempt("Touch failed") {
        val now = SystemClock.uptimeMillis()
        if (action == MirrorTouchAction.Down) downTime = now
        val motionAction = when (action) {
            MirrorTouchAction.Down -> MotionEvent.ACTION_DOWN
            MirrorTouchAction.Move -> MotionEvent.ACTION_MOVE
            MirrorTouchAction.Up -> MotionEvent.ACTION_UP
        }
        inject(motionAction, listOf(at), now)
    }

    /**
     * Two fingers as Android expects them: the first down, then the second (POINTER_DOWN); both moving; the
     * second up (POINTER_UP), then the first.
     */
    @Synchronized
    override fun pinch(action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Boolean = attempt("Pinch failed") {
        val now = SystemClock.uptimeMillis()
        val both = listOf(first, second)
        when (action) {
            MirrorTouchAction.Down -> {
                downTime = now
                inject(MotionEvent.ACTION_DOWN, listOf(first), now)
                inject(MotionEvent.ACTION_POINTER_DOWN or SECOND_POINTER, both, now)
            }
            MirrorTouchAction.Move -> inject(MotionEvent.ACTION_MOVE, both, now)
            MirrorTouchAction.Up -> {
                inject(MotionEvent.ACTION_POINTER_UP or SECOND_POINTER, both, now)
                inject(MotionEvent.ACTION_UP, listOf(first), now)
            }
        }
    }

    override fun scroll(at: MirrorPoint, horizontal: Float, vertical: Float): Boolean = attempt("Scroll failed") {
        val now = SystemClock.uptimeMillis()
        val (x, y) = pixels(at)
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
        val coords = MotionEvent.PointerCoords().apply {
            this.x = x
            this.y = y
            setAxisValue(MotionEvent.AXIS_HSCROLL, horizontal)
            setAxisValue(MotionEvent.AXIS_VSCROLL, vertical)
        }
        send(MotionEvent.obtain(now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(properties), arrayOf(coords), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0))
    }

    override fun press(key: MirrorKey): Boolean = attempt("Pressing $key failed") {
        instrumentation.sendKeyDownUpSync(key.keyCode)
    }

    /** A touchscreen event with a finger at each of [points], the nth having pointer id n. */
    private fun inject(action: Int, points: List<MirrorPoint>, now: Long) {
        val properties = Array(points.size) { index ->
            MotionEvent.PointerProperties().apply {
                id = index
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(points.size) { index ->
            val (x, y) = pixels(points[index])
            MotionEvent.PointerCoords().apply {
                this.x = x
                this.y = y
                pressure = 1f
                size = 1f
            }
        }
        send(MotionEvent.obtain(downTime, now, action, points.size, properties, coords, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0))
    }

    private fun send(event: MotionEvent) {
        try {
            instrumentation.sendPointerSync(event)
        } finally {
            event.recycle()
        }
    }

    /** [point] on the screen as it is now, in pixels. */
    private fun pixels(point: MirrorPoint): Pair<Float, Float> {
        val screen = DisplaySize.of(context)
        return point.x.coerceIn(0f, 1f) * (screen.width - 1) to point.y.coerceIn(0f, 1f) * (screen.height - 1)
    }

    private inline fun attempt(failure: String, block: () -> Unit): Boolean = try {
        block()
        true
    } catch (error: Exception) {
        logger.e(TAG, failure, error)
        false
    }

    private val MirrorKey.keyCode: Int
        get() = when (this) {
            MirrorKey.Back -> KeyEvent.KEYCODE_BACK
            MirrorKey.Home -> KeyEvent.KEYCODE_HOME
            MirrorKey.Recents -> KeyEvent.KEYCODE_APP_SWITCH
            MirrorKey.Power -> KeyEvent.KEYCODE_POWER
        }

    private companion object {
        const val TAG = "ScreenInput"

        /** The second finger's index, in a POINTER_DOWN or POINTER_UP action. */
        const val SECOND_POINTER = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
    }
}
