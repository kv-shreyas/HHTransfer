package com.accord.hhtransfer.data.map

import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/**
 * The one rule for what a combined raster tile looks like, used by both the preview and the save so
 * they always match.
 *
 * [tiles] are the tiles the maps have at one spot, top map first, each with its map's opacity:
 * - A map at full opacity covers everything below it, so its tile is used as it is.
 * - A tile only one map has is used as it is, whatever that map's opacity.
 * - Otherwise the lowest tile that shows (the first fully opaque one, or the bottom one) is the base,
 *   and each see-through tile above it is drawn over it at its opacity.
 */
internal object TileBlender {

    /** Whether [tiles] need mixing, or one of them can be used as it is. */
    fun needsBlend(opacities: List<Float>): Boolean = opacities.size > 1 && opacities.first() < 1f

    /** The tiles that show: down to and including the first fully opaque one. */
    fun visible(opacities: List<Float>): Int = opacities.indexOfFirst { it >= 1f }.let { if (it < 0) opacities.size else it + 1 }

    fun blend(tiles: List<Pair<ByteArray, Float>>): ByteArray? {
        if (tiles.isEmpty()) return null
        if (!needsBlend(tiles.map { it.second })) return tiles.first().first
        val shown = tiles.take(visible(tiles.map { it.second }))
        // Bottom up. A tile that isn't a readable image is left out rather than spoiling the rest.
        val images = shown.asReversed().mapNotNull { (bytes, opacity) -> decode(bytes)?.let { it to opacity } }
        val base = images.firstOrNull()?.first ?: return tiles.first().first
        if (images.size == 1) return encode(base)

        val out = BufferedImage(base.width, base.height, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(base, 0, 0, out.width, out.height, null)
            images.drop(1).forEach { (image, opacity) ->
                g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity.coerceIn(0f, 1f))
                g.drawImage(image, 0, 0, out.width, out.height, null)
            }
        } finally {
            g.dispose()
        }
        return encode(out)
    }

    private fun decode(bytes: ByteArray): BufferedImage? = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull()

    /** PNG, so see-through parts stay see-through. */
    private fun encode(image: BufferedImage): ByteArray = ByteArrayOutputStream().use { out ->
        ImageIO.write(image, "png", out)
        out.toByteArray()
    }
}
