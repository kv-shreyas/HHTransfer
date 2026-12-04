package com.accord.hhtransfer.mapgen

/** What the tools print, and the tile maths they're given: details of the tools, kept with them. */

/** The percent GDAL's "0...10...20...30" progress has reached in [text], or null if it shows none. */
internal fun gdalPercent(text: String): Int? {
    if ("done" in text) return 100
    return Regex("(\\d{1,3})\\.\\.\\.").findAll(text).lastOrNull()?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
}

/** The last "45%" in [text], as osmium's --progress prints it. */
internal fun percentIn(text: String): Int? =
    Regex("(\\d{1,3})%").findAll(text).lastOrNull()?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)

/** Web Mercator metres per pixel at [zoom] for 256-pixel tiles: what an image is resampled to for that level. */
internal fun metresPerPixel(zoom: Int): Double = 156543.03392804097 / (1 shl zoom)

/** gdaladdo's factors to add the levels from [maxZoom] down to [minZoom]: 2, 4, 8… */
internal fun overviewFactors(minZoom: Int, maxZoom: Int): List<Int> = (1..(maxZoom - minZoom).coerceAtLeast(0)).map { 1 shl it }
