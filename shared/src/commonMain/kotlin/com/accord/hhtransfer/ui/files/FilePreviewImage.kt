package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.files.FilePreviewsUiState
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import com.accord.hhtransfer.presentation.files.previewKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [file]'s thumbnail while it is on screen: asked for as it appears and let go as it leaves, so only
 * the photos in view are fetched. Null for files that have no picture.
 */
@Composable
internal fun thumbnailOf(file: RemoteFile, previews: FilePreviewsViewModel, state: FilePreviewsUiState): FilePreview? {
    val previewable = remember(file) { previews.canPreview(file) }
    if (!previewable) return null
    DisposableEffect(previewKey(file)) {
        previews.want(file)
        onDispose { previews.release(file) }
    }
    return state.thumbnailOf(file) ?: FilePreview.Loading
}

/** [bytes] decoded off the main thread; null until then, and for no bytes. */
@Composable
internal fun decoded(bytes: ByteArray?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, bytes) {
        value = bytes?.let { withContext(Dispatchers.Default) { decodeImage(it) } }
    }
    return image
}

/** A small square for a row: the photo itself, or the kind's picture on its colour. */
@Composable
internal fun FileBadge(file: RemoteFile, preview: FilePreview?, size: Dp) {
    val kind = FileKind.of(file)
    val tone = kind.tone()
    val image = decoded((preview as? FilePreview.Ready)?.bytes)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.25f)).background(tone.container),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(kind.icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(size * 0.58f))
        }
    }
}

/**
 * The top of a grid tile: the photo filling it, or the kind's picture large on its colour with the
 * extension in a corner, and a spinner while the photo is on its way.
 */
@Composable
internal fun FilePreviewArea(file: RemoteFile, preview: FilePreview?, modifier: Modifier) {
    val kind = FileKind.of(file)
    val tone = kind.tone()
    val image = decoded((preview as? FilePreview.Ready)?.bytes)
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(tone.container), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(kind.icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(40.dp))
            val extension = FileKind.extensionOf(file.name).uppercase()
            if (!file.isDirectory && extension.isNotEmpty()) {
                Text(
                    extension.take(6),
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, color = tone.content,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (preview == FilePreview.Loading) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(14.dp),
                    color = tone.content, strokeWidth = 2.dp,
                )
            }
        }
    }
}
