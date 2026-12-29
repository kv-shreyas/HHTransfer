package com.accord.hhtransfer.ui.files

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_file
import com.accord.hhtransfer.resources.files_folder
import com.accord.hhtransfer.resources.fk_apk
import com.accord.hhtransfer.resources.fk_archive
import com.accord.hhtransfer.resources.fk_audio
import com.accord.hhtransfer.resources.fk_database
import com.accord.hhtransfer.resources.fk_document
import com.accord.hhtransfer.resources.fk_image
import com.accord.hhtransfer.resources.fk_map
import com.accord.hhtransfer.resources.fk_other
import com.accord.hhtransfer.resources.fk_pdf
import com.accord.hhtransfer.resources.fk_presentation
import com.accord.hhtransfer.resources.fk_spreadsheet
import com.accord.hhtransfer.resources.fk_text
import com.accord.hhtransfer.resources.fk_typed
import com.accord.hhtransfer.resources.fk_video
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The picture for each kind of file. */
internal val FileKind.icon: ImageVector
    get() = when (this) {
        FileKind.Folder -> Icons.Outlined.Folder
        FileKind.Image -> Icons.Outlined.Image
        FileKind.Video -> Icons.Outlined.Movie
        FileKind.Audio -> Icons.Outlined.AudioFile
        FileKind.Pdf -> Icons.Outlined.PictureAsPdf
        FileKind.Document -> Icons.Outlined.Description
        FileKind.Spreadsheet -> Icons.Outlined.TableChart
        FileKind.Presentation -> Icons.Outlined.Slideshow
        FileKind.Text -> Icons.AutoMirrored.Outlined.TextSnippet
        FileKind.Archive -> Icons.Outlined.FolderZip
        FileKind.Apk -> Icons.Outlined.Android
        FileKind.Map -> Icons.Outlined.Map
        FileKind.Database -> Icons.Outlined.Storage
        FileKind.Other -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }

/** The colours behind and of each kind's picture, so kinds tell apart at a glance. */
@Composable
internal fun FileKind.tone(): Tone {
    val colors = MaterialTheme.colorScheme
    val accent = Tone(colors.primaryContainer, colors.primary)
    return when (this) {
        FileKind.Folder, FileKind.Map -> accent
        FileKind.Image, FileKind.Document -> HHTheme.colors.info
        FileKind.Video, FileKind.Pdf -> HHTheme.colors.danger
        FileKind.Audio, FileKind.Presentation, FileKind.Archive -> HHTheme.colors.warning
        FileKind.Spreadsheet, FileKind.Apk -> HHTheme.colors.success
        FileKind.Database -> HHTheme.colors.logsTile
        FileKind.Text, FileKind.Other -> HHTheme.colors.neutral
    }
}

private val FileKind.nameRes: StringResource
    get() = when (this) {
        FileKind.Folder -> Res.string.files_folder
        FileKind.Image -> Res.string.fk_image
        FileKind.Video -> Res.string.fk_video
        FileKind.Audio -> Res.string.fk_audio
        FileKind.Pdf -> Res.string.fk_pdf
        FileKind.Document -> Res.string.fk_document
        FileKind.Spreadsheet -> Res.string.fk_spreadsheet
        FileKind.Presentation -> Res.string.fk_presentation
        FileKind.Text -> Res.string.fk_text
        FileKind.Archive -> Res.string.fk_archive
        FileKind.Apk -> Res.string.fk_apk
        FileKind.Map -> Res.string.fk_map
        FileKind.Database -> Res.string.fk_database
        FileKind.Other -> Res.string.files_file
    }

/** "Folder", "Image · JPG", "PDF", "BIN file" or "File": what the Type column says. */
@Composable
internal fun typeLabel(file: RemoteFile): String {
    val kind = FileKind.of(file)
    val extension = FileKind.extensionOf(file.name).uppercase()
    return when {
        kind == FileKind.Folder || extension.isEmpty() -> stringResource(kind.nameRes)
        kind == FileKind.Other -> stringResource(Res.string.fk_other, extension)
        // "PDF · PDF" says it twice.
        kind == FileKind.Pdf -> stringResource(kind.nameRes)
        else -> stringResource(Res.string.fk_typed, stringResource(kind.nameRes), extension)
    }
}
