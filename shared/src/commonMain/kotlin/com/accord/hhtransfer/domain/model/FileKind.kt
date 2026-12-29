package com.accord.hhtransfer.domain.model

/** What a file holds, going by its extension: decides its icon, its Type, and whether it can be previewed. */
enum class FileKind {
    Folder,
    Image,
    Video,
    Audio,
    Pdf,
    Document,
    Spreadsheet,
    Presentation,
    Text,
    Archive,
    Apk,
    Map,
    Database,
    Other,
    ;

    companion object {
        /** The kind of the file called [name]; a folder is always [Folder]. */
        fun of(name: String, isDirectory: Boolean): FileKind {
            if (isDirectory) return Folder
            return BY_EXTENSION[extensionOf(name)] ?: Other
        }

        fun of(file: RemoteFile): FileKind = of(file.name, file.isDirectory)

        /** "jpg" for "IMG_0042.JPG"; empty when the name has none (or only starts with a dot). */
        fun extensionOf(name: String): String {
            val dot = name.lastIndexOf('.')
            return if (dot <= 0 || dot == name.lastIndex) "" else name.substring(dot + 1).lowercase()
        }

        private val BY_EXTENSION: kotlin.collections.Map<String, FileKind> = listOf(
            Image to "jpg jpeg png gif bmp webp heic heif tif tiff svg ico",
            Video to "mp4 m4v mov avi mkv webm 3gp wmv mpg mpeg",
            Audio to "mp3 wav ogg oga m4a aac flac amr opus wma",
            Pdf to "pdf",
            Document to "doc docx odt rtf pages",
            Spreadsheet to "xls xlsx ods csv tsv numbers",
            Presentation to "ppt pptx odp key",
            Text to "txt log md json xml html htm ini cfg conf properties yml yaml nmea",
            Archive to "zip rar 7z tar gz tgz bz2 xz obb",
            Apk to "apk xapk apks aab",
            FileKind.Map to "map mbtiles gpx kml kmz shp geojson sqlitedb poi ghz",
            Database to "db sqlite sqlite3 realm",
        ).flatMap { (kind, extensions) -> extensions.split(' ').map { it to kind } }.toMap()
    }
}
