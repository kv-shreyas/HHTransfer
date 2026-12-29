package com.accord.hhtransfer.client.data.mirror

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.mirror.MirrorFrame
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoll
import com.accord.hhtransfer.client.domain.repo.ScreenMirror
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Mirrors the screen as scrcpy does, without its adb server: a virtual display that copies the built-in
 * screen (AUTO_MIRROR, which the system user may make without asking anyone: CAPTURE_VIDEO_OUTPUT, and
 * CAPTURE_SECURE_VIDEO_OUTPUT so secure windows show too) draws into an [ImageReader]. The next picture
 * is made into a JPEG while the last one is on its way to the host, so a request is answered at once; but
 * only one ahead, so a still screen, or one the host isn't keeping up with, costs nothing more.
 *
 * The display follows the screen as it turns. Mirroring stops by itself once the host has stopped asking
 * for [IDLE_STOP_MS] (the desktop closed or unplugged), so the virtual display never outlives it.
 */
@Singleton
class AndroidScreenMirror @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : ScreenMirror {

    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val thread = HandlerThread("ScreenMirror").apply { start() }
    private val handler = Handler(thread.looper)

    /** Bumped whenever a picture is ready to send. */
    private val readied = MutableStateFlow(0L)

    @Volatile
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var maxSize = DEFAULT_MAX_SIZE
    private var seq = 0

    /** The next picture, made ahead and not sent yet. */
    private var ready: MirrorFrame? = null

    /** The last picture sent, sent again if the host asks for one before it. */
    private var last: MirrorFrame? = null

    @Volatile
    private var lastAskedMs = 0L

    private val idleCheck = object : Runnable {
        override fun run() {
            if (SystemClock.elapsedRealtime() - lastAskedMs >= IDLE_STOP_MS) {
                logger.i(TAG, "The host stopped asking for the screen; stopping the mirror")
                stop()
            } else {
                handler.postDelayed(this, IDLE_CHECK_MS)
            }
        }
    }

    @Synchronized
    override fun start(maxSize: Int): Boolean {
        this.maxSize = maxSize.coerceIn(MIN_MAX_SIZE, MAX_MAX_SIZE)
        lastAskedMs = SystemClock.elapsedRealtime()
        if (display != null) return true.also { fitToScreen() }
        return try {
            val size = target()
            val imageReader = newReader(size)
            display = displayManager.createVirtualDisplay(NAME, size.width, size.height, size.densityDpi, imageReader.surface, FLAGS)
            reader = imageReader
            handler.postDelayed(idleCheck, IDLE_CHECK_MS)
            logger.i(TAG, "Mirroring the screen at ${size.width}x${size.height}")
            true
        } catch (error: Exception) {
            logger.e(TAG, "Couldn't start mirroring the screen", error)
            stop()
            false
        }
    }

    override suspend fun poll(afterSeq: Int, waitMs: Long): MirrorPoll {
        lastAskedMs = SystemClock.elapsedRealtime()
        if (display == null) return MirrorPoll.NotRunning
        val seen = readied.value
        take(afterSeq)?.let { return MirrorPoll.Frame(it) }
        withTimeoutOrNull(waitMs) { readied.first { it != seen } }
        return take(afterSeq)?.let { MirrorPoll.Frame(it) } ?: if (display == null) MirrorPoll.NotRunning else MirrorPoll.Unchanged
    }

    /**
     * The picture made ahead, or the last one again if the host hasn't had it (it asked again after a lost
     * reply, or came back). Taking one starts on the next while this one travels.
     */
    @Synchronized
    private fun take(afterSeq: Int): MirrorFrame? {
        val frame = ready?.also {
            ready = null
            last = it
        } ?: last?.takeIf { it.seq > afterSeq } ?: return null
        handler.post(::makeAhead)
        return frame
    }

    @Synchronized
    override fun stop() {
        handler.removeCallbacks(idleCheck)
        display?.release()
        reader?.close()
        display = null
        reader = null
        ready = null
        last = null
    }

    /**
     * On the mirror's thread: makes the newest picture drawn into the next one to send, unless one is
     * already waiting. Runs as each picture is drawn, and as each is taken.
     */
    @Synchronized
    private fun makeAhead() {
        if (display == null || ready != null) return
        try {
            fitToScreen()
            val image = reader?.acquireLatestImage() ?: return
            val (width, height) = image.width to image.height
            val jpeg = image.use(::toJpeg)
            ready = MirrorFrame(++seq, width, height, jpeg)
            readied.update { it + 1 }
        } catch (error: Exception) {
            logger.e(TAG, "Couldn't make a picture of the screen", error)
        }
    }

    /** Turns the virtual display with the screen: a new size, and a reader to match. */
    private fun fitToScreen() {
        val current = display ?: return
        val size = target()
        val old = reader ?: return
        if (old.width == size.width && old.height == size.height) return
        val imageReader = newReader(size)
        current.resize(size.width, size.height, size.densityDpi)
        current.surface = imageReader.surface
        reader = imageReader
        old.close()
        logger.i(TAG, "The screen turned; mirroring at ${size.width}x${size.height}")
    }

    private fun newReader(size: DisplaySize): ImageReader =
        ImageReader.newInstance(size.width, size.height, PixelFormat.RGBA_8888, MAX_IMAGES).apply {
            setOnImageAvailableListener({ makeAhead() }, handler)
        }

    /** The screen scaled so its longest side is at most [maxSize], in even pixels as encoders like. */
    private fun target(): DisplaySize {
        val screen = DisplaySize.of(context)
        val scale = min(1f, maxSize.toFloat() / max(screen.width, screen.height))
        fun even(pixels: Int) = max(2, (pixels * scale).toInt() and 1.inv())
        return DisplaySize(even(screen.width), even(screen.height), screen.densityDpi)
    }

    private fun toJpeg(image: Image): ByteArray {
        val plane = image.planes[0]
        // Rows may be padded past the picture's width.
        val rowPixels = plane.rowStride / plane.pixelStride
        val padded = Bitmap.createBitmap(rowPixels, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(plane.buffer)
        val bitmap = if (rowPixels == image.width) padded else Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (bitmap !== padded) bitmap.recycle()
            padded.recycle()
            out.toByteArray()
        }
    }

    private companion object {
        const val TAG = "ScreenMirror"
        const val NAME = "HHTransfer screen mirror"
        const val FLAGS = DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR or DisplayManager.VIRTUAL_DISPLAY_FLAG_SECURE
        const val MAX_IMAGES = 2
        const val JPEG_QUALITY = 70
        const val DEFAULT_MAX_SIZE = 1024
        const val MIN_MAX_SIZE = 320
        const val MAX_MAX_SIZE = 1920
        const val IDLE_CHECK_MS = 2_000L
        const val IDLE_STOP_MS = 10_000L
    }
}
