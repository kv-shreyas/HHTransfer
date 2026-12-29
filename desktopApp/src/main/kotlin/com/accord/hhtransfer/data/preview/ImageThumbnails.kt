package com.accord.hhtransfer.data.preview

import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.roundToInt

/** Makes small JPEG pictures of an image, the right way up, for showing it without its full size. */
internal class ImageThumbnails {

    /** The extensions this computer can read pictures from. */
    val readableExtensions: Set<String> = ImageIO.getReaderFileSuffixes().mapTo(mutableSetOf()) { it.lowercase() }

    /**
     * A picture of [bytes] no longer than each of [sizes] on its longer side (never larger than the
     * image itself), keyed by that size. Null when the bytes are not an image this computer can read.
     */
    fun make(bytes: ByteArray, sizes: List<Int>): Map<Int, ByteArray>? {
        val image = decode(bytes, sizes.max()) ?: return null
        val orientation = JpegOrientation.of(bytes)
        return sizes.associateWith { size -> encode(upright(scaled(image, size), orientation)) }
    }

    /** Decoded at a fraction of its size when it is much larger than needed, to save memory. */
    private fun decode(bytes: ByteArray, largest: Int): BufferedImage? = runCatching {
        ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { input ->
            val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return null
            try {
                reader.input = input
                val longer = max(reader.getWidth(0), reader.getHeight(0))
                val param = reader.defaultReadParam
                val step = max(1, longer / (largest * 2))
                if (step > 1) param.setSourceSubsampling(step, step, 0, 0)
                reader.read(0, param)
            } finally {
                reader.dispose()
            }
        }
    }.getOrNull()

    /** On white (JPEG has no see-through parts), smoothly scaled down to fit [size]. */
    private fun scaled(image: BufferedImage, size: Int): BufferedImage {
        val scale = minOf(1.0, size.toDouble() / max(image.width, image.height))
        val width = max(1, (image.width * scale).roundToInt())
        val height = max(1, (image.height * scale).roundToInt())
        return draw(width, height) { g -> g.drawImage(image, 0, 0, width, height, null) }
    }

    /** Turned and flipped as the photo's [orientation] says, so it is the way it was taken. */
    private fun upright(image: BufferedImage, orientation: Int): BufferedImage {
        val w = image.width.toDouble()
        val h = image.height.toDouble()
        val transform = when (orientation) {
            2 -> AffineTransform(-1.0, 0.0, 0.0, 1.0, w, 0.0)
            3 -> AffineTransform(-1.0, 0.0, 0.0, -1.0, w, h)
            4 -> AffineTransform(1.0, 0.0, 0.0, -1.0, 0.0, h)
            5 -> AffineTransform(0.0, 1.0, 1.0, 0.0, 0.0, 0.0)
            6 -> AffineTransform(0.0, 1.0, -1.0, 0.0, h, 0.0)
            7 -> AffineTransform(0.0, -1.0, -1.0, 0.0, h, w)
            8 -> AffineTransform(0.0, -1.0, 1.0, 0.0, 0.0, w)
            else -> return image
        }
        val sideways = orientation >= 5
        return draw(if (sideways) image.height else image.width, if (sideways) image.width else image.height) { g -> g.drawImage(image, transform, null) }
    }

    private fun draw(width: Int, height: Int, paint: (java.awt.Graphics2D) -> Unit): BufferedImage {
        val out = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = out.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0, 0, width, height)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            paint(g)
        } finally {
            g.dispose()
        }
        return out
    }

    private fun encode(image: BufferedImage): ByteArray = ByteArrayOutputStream().use { out ->
        ImageIO.write(image, "jpg", out)
        out.toByteArray()
    }
}
