package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.common.UiText

/** [deviceId] is the device being browsed, or null when none is connected. */
data class FileBrowserUiState(
    val currentPath: String,
    val deviceId: String? = null,
    val files: List<RemoteFile> = emptyList(),
    val isLoading: Boolean = false,
    val message: UiText? = null,
    /** What is typed in the folder's search; only names containing it show. */
    val query: String = "",
    val sort: FileSort = FileSort(),
    val view: FileView = FileView.List,
    /** The item clicked once, by path. */
    val selectedPath: String? = null,
    /** Folders visited before this one, newest last, for Back. */
    val backStack: List<String> = emptyList(),
    /** Folders left by Back, newest last, for Forward. */
    val forwardStack: List<String> = emptyList(),
) {
    /** The folder's contents as shown: matching the search, folders first, in the chosen order. */
    val shown: List<RemoteFile>
        get() {
            val text = query.trim()
            return files.filter { text.isEmpty() || it.name.contains(text, ignoreCase = true) }.sortedWith(sort.comparator())
        }

    val selected: RemoteFile? get() = files.firstOrNull { it.path == selectedPath }

    val canGoBack: Boolean get() = backStack.isNotEmpty()

    val canGoForward: Boolean get() = forwardStack.isNotEmpty()

    /** The open folder's own name, or null at the top of the device. */
    val folderName: String? get() = currentPath.trimEnd('/').substringAfterLast('/').takeIf { it.isNotEmpty() }
}
