package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.preview.ImageThumbnails
import com.accord.hhtransfer.data.preview.JpegOrientation
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ImageThumbnailsTest {

    /** A [width]×[height] JPEG, with an EXIF Orientation of [orientation] when given. */
    private fun jpeg(width: Int, height: Int, orientation: Int? = null, littleEndian: Boolean = false): ByteArray {
        val plain = ByteArrayOutputStream().use { out ->
            ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", out)
            out.toByteArray()
        }
        if (orientation == null) return plain
        fun u16(value: Int) = if (littleEndian) byteArrayOf(value.toByte(), (value shr 8).toByte()) else byteArrayOf((value shr 8).toByte(), value.toByte())
        fun u32(value: Int) = if (littleEndian) u16(value) + u16(value shr 16) else u16(value shr 16) + u16(value)
        val tiff = (if (littleEndian) "II".toByteArray() else "MM".toByteArray()) + u16(42) + u32(8) +
            u16(1) + u16(0x0112) + u16(3) + u32(1) + u16(orientation) + u16(0) + u32(0)
        val exif = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff
        val app1 = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), ((exif.size + 2) shr 8).toByte(), (exif.size + 2).toByte()) + exif
        // Straight after the start-of-image marker.
        return plain.copyOfRange(0, 2) + app1 + plain.copyOfRange(2, plain.size)
    }

    private fun sizeOf(bytes: ByteArray): Pair<Int, Int> = ImageIO.read(ByteArrayInputStream(bytes)).let { it.width to it.height }

    @Test
    fun theOrientationIsReadFromEitherByteOrder() {
        assertEquals(6, JpegOrientation.of(jpeg(8, 4, orientation = 6)))
        assertEquals(8, JpegOrientation.of(jpeg(8, 4, orientation = 8, littleEndian = true)))
        assertEquals(JpegOrientation.NORMAL, JpegOrientation.of(jpeg(8, 4)))
        assertEquals(JpegOrientation.NORMAL, JpegOrientation.of(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun picturesAreScaledToFitAndNeverEnlarged() {
        val pictures = assertNotNull(ImageThumbnails().make(jpeg(1000, 500), listOf(320, 1600)))
        assertEquals(320 to 160, sizeOf(pictures.getValue(320)))
        assertEquals(1000 to 500, sizeOf(pictures.getValue(1600)))
    }

    @Test
    fun aPhotoTakenSidewaysComesOutUpright() {
        val pictures = assertNotNull(ImageThumbnails().make(jpeg(400, 200, orientation = 6), listOf(320)))
        assertEquals(160 to 320, sizeOf(pictures.getValue(320)))
    }

    @Test
    fun bytesThatAreNoPictureGiveNone() {
        assertNull(ImageThumbnails().make("not a picture".toByteArray(), listOf(320)))
    }
}
