package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile

/** How the file list is ordered: by [column], up or down. Folders always come before files. */
data class FileSort(val column: FileSortColumn = FileSortColumn.Name, val ascending: Boolean = true) {

    /** The same column again turns the order round; another column starts going up. */
    fun next(clicked: FileSortColumn): FileSort = if (clicked == column) copy(ascending = !ascending) else FileSort(clicked, true)

    fun comparator(): Comparator<RemoteFile> {
        val byName = compareBy<RemoteFile, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
        val byColumn: Comparator<RemoteFile> = when (column) {
            // Folders and files are already apart, so Type orders by extension within each.
            FileSortColumn.Name -> byName
            FileSortColumn.Type -> compareBy<RemoteFile, String>(String.CASE_INSENSITIVE_ORDER) { it.name.substringAfterLast('.', "") }.then(byName)
            FileSortColumn.Size -> compareBy<RemoteFile> { it.sizeBytes }.then(byName)
            FileSortColumn.Modified -> compareBy<RemoteFile> { it.lastModifiedEpochMs }.then(byName)
        }
        val ordered = if (ascending) byColumn else byColumn.reversed()
        return compareBy<RemoteFile> { !it.isDirectory }.then(ordered)
    }
}
