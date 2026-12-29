package com.accord.hhtransfer.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import com.accord.hhtransfer.presentation.port.LocalPath
import java.io.File
import java.net.URI

/** On the desktop: files dragged from Explorer, Finder or a Linux file manager arrive as file: URIs. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal actual fun Modifier.fileDropTarget(
    enabled: Boolean,
    onHover: (Boolean) -> Unit,
    onDrop: (List<LocalPath>) -> Unit,
): Modifier {
    val hover by rememberUpdatedState(onHover)
    val drop by rememberUpdatedState(onDrop)
    val target = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = hover(true)
            override fun onExited(event: DragAndDropEvent) = hover(false)
            override fun onEnded(event: DragAndDropEvent) = hover(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                hover(false)
                val files = (event.dragData() as? DragData.FilesList)?.readFiles().orEmpty()
                    .mapNotNull { uri -> runCatching { File(URI(uri)) }.getOrNull() }
                    .filter { it.exists() }
                if (files.isEmpty()) return false
                drop(files.map { LocalPath(it.absolutePath, it.name, if (it.isFile) it.length() else 0, isDirectory = it.isDirectory) })
                return true
            }
        }
    }
    if (!enabled) return this
    return dragAndDropTarget(shouldStartDragAndDrop = { it.dragData() is DragData.FilesList }, target = target)
}
