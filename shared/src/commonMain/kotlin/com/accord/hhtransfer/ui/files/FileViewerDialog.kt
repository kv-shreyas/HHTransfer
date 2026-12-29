package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.files.FileViewer
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.fs_close
import com.accord.hhtransfer.resources.fs_download
import com.accord.hhtransfer.resources.fs_next
import com.accord.hhtransfer.resources.fs_preview_unavailable
import com.accord.hhtransfer.resources.fs_previous
import com.accord.hhtransfer.resources.fs_viewer_position
import org.jetbrains.compose.resources.stringResource

/**
 * One photo, large, on a dark sheet: its name and details, Download and Close above it, and the
 * folder's other photos either side (also with ← and →; Esc closes). The thumbnail stands in until
 * the large picture has come.
 */
@Composable
internal fun FileViewerDialog(
    viewer: FileViewer,
    /** The folder's photos, in the order shown, to step through. */
    photos: List<RemoteFile>,
    formatter: DisplayFormatter,
    onOpen: (RemoteFile) -> Unit,
    onDownload: (RemoteFile) -> Unit,
    onClose: () -> Unit,
) {
    val index = photos.indexOfFirst { it.path == viewer.file.path }
    val previous = if (index > 0) photos[index - 1] else null
    val next = if (index >= 0) photos.getOrNull(index + 1) else null
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.fillMaxWidth(0.9f).fillMaxHeight(0.9f)
                .focusRequester(focus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> previous?.let(onOpen) != null
                        Key.DirectionRight -> next?.let(onOpen) != null
                        Key.Escape -> true.also { onClose() }
                        else -> false
                    }
                },
            shape = RoundedCornerShape(16.dp),
            color = SHEET,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(viewer.file.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val details = listOfNotNull(
                            typeLabel(viewer.file),
                            formatter.size(viewer.file.sizeBytes),
                            viewer.file.lastModifiedEpochMs.takeIf { it > 0 }?.let(formatter::date),
                        )
                        Text(details.joinToString(" · "), color = MUTED, fontSize = 12.sp, maxLines = 1)
                    }
                    if (index >= 0 && photos.size > 1) Text(stringResource(Res.string.fs_viewer_position, index + 1, photos.size), color = MUTED, fontSize = 12.sp)
                    SheetButton(Icons.Outlined.Download, stringResource(Res.string.fs_download)) { onDownload(viewer.file) }
                    SheetButton(Icons.Outlined.Close, stringResource(Res.string.fs_close), onClose)
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 16.dp), contentAlignment = Alignment.Center) {
                    Picture(viewer)
                    if (previous != null) {
                        Box(Modifier.align(Alignment.CenterStart)) { SheetButton(Icons.Outlined.ChevronLeft, stringResource(Res.string.fs_previous)) { onOpen(previous) } }
                    }
                    if (next != null) {
                        Box(Modifier.align(Alignment.CenterEnd)) { SheetButton(Icons.Outlined.ChevronRight, stringResource(Res.string.fs_next)) { onOpen(next) } }
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

/** The large picture; until it comes, the thumbnail and a spinner; if it can't be had, why not. */
@Composable
private fun Picture(viewer: FileViewer) {
    val large = decoded((viewer.image as? FilePreview.Ready)?.bytes)
    val small = decoded(viewer.placeholder)
    val shown = large ?: small
    Box(Modifier.fillMaxSize().padding(horizontal = 56.dp), contentAlignment = Alignment.Center) {
        when {
            shown != null -> Image(shown, contentDescription = viewer.file.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            viewer.image == FilePreview.Unavailable -> Unavailable()
        }
        if (large == null && viewer.image == FilePreview.Loading) CircularProgressIndicator(Modifier.size(32.dp), color = Color.White, strokeWidth = 3.dp)
        if (shown != null && viewer.image == FilePreview.Unavailable) Box(Modifier.align(Alignment.BottomCenter)) { Unavailable() }
    }
}

@Composable
private fun Unavailable() {
    Column(
        Modifier.widthIn(max = 360.dp).background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.BrokenImage, contentDescription = null, tint = MUTED, modifier = Modifier.size(32.dp))
        Text(stringResource(Res.string.fs_preview_unavailable), color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/** A round light-on-dark button, named for screen readers. */
@Composable
private fun SheetButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

private val SHEET = Color(0xFF121615)
private val MUTED = Color.White.copy(alpha = 0.7f)
