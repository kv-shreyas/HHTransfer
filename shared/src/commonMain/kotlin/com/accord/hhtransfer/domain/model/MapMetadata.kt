package com.accord.hhtransfer.domain.model

/** Everything a map file says about itself, in sections for reading: what it is, where, which zooms. */
data class MapMetadata(val file: OfflineMapFile, val sections: List<MetadataSection>) {
    /** As plain text, for copying into a message or a ticket. */
    fun asText(): String = buildString {
        appendLine(file.name)
        appendLine(file.path)
        sections.forEach { section ->
            appendLine()
            appendLine("[${section.title}]")
            section.note?.let { appendLine(it) }
            section.entries.forEach { appendLine("${it.label}: ${it.value}") }
        }
    }.trimEnd()
}

/** A group of details; [note] says what they are when that isn't obvious. */
data class MetadataSection(val title: String, val entries: List<MetadataEntry>, val note: String? = null)

/** One detail. [code] values (paths, raw keys, numbers) are shown in a fixed-width font. */
data class MetadataEntry(val label: String, val value: String, val code: Boolean = false)
