package com.accord.hhtransfer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.accord.hhtransfer.presentation.port.LocalPath

/**
 * Takes files and folders dragged onto it from the computer's file manager: [onHover] says whether
 * some are over it, and [onDrop] gets them, as the file picker would, when they are let go.
 * Nothing is taken while [enabled] is false.
 */
@Composable
internal expect fun Modifier.fileDropTarget(
    enabled: Boolean = true,
    onHover: (Boolean) -> Unit = {},
    onDrop: (List<LocalPath>) -> Unit,
): Modifier
