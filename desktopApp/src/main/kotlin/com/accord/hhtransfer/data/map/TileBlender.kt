package com.accord.hhtransfer.data.map

import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/**
 * One map's tile at a spot: its image, its map's [opacity], and whether it [covers] what is below
 * (a raster tile or a fully drawn vector tile at full opacity; never a labels-only tile).
 */
internal data class LayerTile(val bytes: ByteArray, val opacity: Float, val covers: Boolean)

/**
 * The one rule for what a combined tile looks like, used by both the preview and the save so they
 * always match.
 *
 * [tiles] are the tiles the maps have at one spot, top map first:
 * - A tile that covers hides everything below it, so the top one, if it covers, is used as it is.
 * - A tile only one map has is used as it is.
 * - Otherwise the lowest tile that shows (the first that covers, or the bottom one) is the base, and
 *   each tile above it is drawn over it at its map's opacity.
 *
 * With a [size][blend], the result is that many pixels square whatever its tiles were: a smaller tile
 * is enlarged smoothly, so one file never mixes tile sizes.
 */
internal object TileBlender {

    fun blend(tiles: List<LayerTile>, size: Int? = null): ByteArray? {
        if (tiles.isEmpty()) return null
        if (tiles.size == 1 || tiles.first().covers) {
            val only = tiles.first().bytes
            // Used as it is, unless it has to be made another size.
            if (size == null || widthOf(only) == size) return only
            return decode(only)?.let { encode(drawn(listOf(it to 1f), size)) } ?: only
        }
        val shown = tiles.indexOfFirst { it.covers }.let { if (it < 0) tiles else tiles.take(it + 1) }
        // Bottom up. A tile that isn't a readable image is left out rather than spoiling the rest.
        val images = shown.asReversed().mapNotNull { tile -> decode(tile.bytes)?.let { it to tile.opacity } }
        val base = images.firstOrNull()?.first ?: return tiles.first().bytes
        if (images.size == 1 && (size == null || base.width == size)) return encode(base)
        return encode(drawn(images, size ?: base.width))
    }

    /** [images] bottom up, the first at full strength and each above it at its opacity, [size] pixels square. */
    private fun drawn(images: List<Pair<BufferedImage, Float>>, size: Int): BufferedImage {
        val out = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        try {
            // Bicubic, so an enlarged raster tile is smooth rather than blocky.
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            val base = images.first().first
            g.drawImage(base, 0, 0, out.width, out.height, null)
            images.drop(1).forEach { (image, opacity) ->
                g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity.coerceIn(0f, 1f))
                g.drawImage(image, 0, 0, out.width, out.height, null)
            }
        } finally {
            g.dispose()
        }
        return out
    }

    /** The image's width from its header, without decoding it. */
    private fun widthOf(bytes: ByteArray): Int? = runCatching {
        ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { input ->
            val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return null
            try {
                reader.input = input
                reader.getWidth(0)
            } finally {
                reader.dispose()
            }
        }
    }.getOrNull()

    private fun decode(bytes: ByteArray): BufferedImage? = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull()

    /** PNG, so see-through parts stay see-through. */
    private fun encode(image: BufferedImage): ByteArray = ByteArrayOutputStream().use { out ->
        ImageIO.write(image, "png", out)
        out.toByteArray()
    }
}
