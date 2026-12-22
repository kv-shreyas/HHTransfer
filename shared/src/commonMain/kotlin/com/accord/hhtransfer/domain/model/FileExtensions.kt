package com.accord.hhtransfer.domain.model

/**
 * File extensions the app reads and writes. The bare form (`"map"`) is for file pickers and
 * `File.extension` checks; the `*_SUFFIX` form (`".map"`) is for building and matching file names.
 */
object FileExtensions {
    /** Mapsforge vector map. Also matches SmartNav's `.shp.map` and `.enc.map` files. */
    const val VECTOR_MAP = "map"
    const val VECTOR_MAP_SUFFIX = ".$VECTOR_MAP"

    /** MBTiles raster map. */
    const val RASTER_MAP = "mbtiles"
    const val RASTER_MAP_SUFFIX = ".$RASTER_MAP"

    /** Mapsforge render theme and tag-mapping files. */
    const val XML = "xml"
    const val XML_SUFFIX = ".$XML"

    /** Firmware images and A/B OTA payloads. */
    const val BIN = "bin"
    const val BIN_SUFFIX = ".$BIN"

    /** Plain text, such as an OTA's payload_properties.txt. */
    const val TXT = "txt"
    const val TXT_SUFFIX = ".$TXT"

    /** Android package. */
    const val APK = "apk"
    const val APK_SUFFIX = ".$APK"
}
