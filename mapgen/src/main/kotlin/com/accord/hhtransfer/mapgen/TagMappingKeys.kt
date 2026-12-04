package com.accord.hhtransfer.mapgen

import java.io.File
import java.util.zip.ZipFile

/**
 * The OpenStreetMap keys a map-writer tag mapping lists: all that can reach the map. Anything with
 * none of them can be left out before writing, and the map comes out the same.
 */
internal object TagMappingKeys {

    /** From [tagMapping] when one is chosen, else the writer's own inside [writerJar]; null when neither can be read. */
    fun of(tagMapping: String?, writerJar: String?): Set<String>? {
        val xml = runCatching {
            if (tagMapping != null) File(tagMapping).readText()
            else ZipFile(writerJar!!).use { zip -> zip.getEntry("tag-mapping.xml")?.let { zip.getInputStream(it).bufferedReader().readText() } }
        }.getOrNull() ?: return null
        return parse(xml).takeIf { it.isNotEmpty() }
    }

    fun parse(xml: String): Set<String> =
        Regex("""<osm-tag\b[^>]*?\bkey\s*=\s*["']([^"']+)["']""").findAll(xml).map { it.groupValues[1] }.toSet()
}
