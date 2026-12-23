package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.theme_already_handhelds
import com.accord.hhtransfer.resources.theme_delete
import com.accord.hhtransfer.resources.theme_delete_2
import com.accord.hhtransfer.resources.theme_edit
import com.accord.hhtransfer.resources.theme_for
import com.accord.hhtransfer.resources.theme_handhelds
import com.accord.hhtransfer.resources.theme_more
import com.accord.hhtransfer.resources.theme_preview_map
import com.accord.hhtransfer.resources.theme_removed_from_library_copy_staged
import com.accord.hhtransfer.resources.theme_removed_from_theme_library_cant
import com.accord.hhtransfer.resources.theme_use_handhelds
import com.accord.hhtransfer.resources.theme_use_handhelds_map_not_staged
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * A saved theme in the Map preview's list. A click shows its map drawn with it; the menu edits it,
 * stages it for the handhelds or deletes it. [staged] is false when its map isn't in the staging
 * folder, so it can't go to the handhelds.
 */
@Composable
internal fun SavedThemeRow(
    theme: SavedTheme,
    selected: Boolean,
    staged: Boolean,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onUseOnHandhelds: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val highlight = HHTheme.colors.info
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) highlight.container else Color.Transparent)
            .selectable(selected, role = Role.RadioButton, onClick = onPreview)
            .padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(Icons.Outlined.Palette, HHTheme.colors.mapsTile, size = 32.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                theme.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) highlight.content else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(Res.string.theme_for, theme.mapName, FileExtensions.VECTOR_MAP_SUFFIX),
                style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (theme.onHandhelds) Pill(stringResource(Res.string.theme_handhelds), HHTheme.colors.success, icon = Icons.Outlined.PhoneAndroid)
        }
        Box {
            TooltipIconButton(Icons.Outlined.MoreVert, stringResource(Res.string.theme_more, theme.name), { menu = true })
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                MenuItem(stringResource(Res.string.theme_preview_map), Icons.Outlined.Visibility) { menu = false; onPreview() }
                MenuItem(stringResource(Res.string.theme_edit), Icons.Outlined.Edit) { menu = false; onEdit() }
                MenuItem(
                    when {
                        theme.onHandhelds -> stringResource(Res.string.theme_already_handhelds)
                        !staged -> stringResource(Res.string.theme_use_handhelds_map_not_staged)
                        else -> stringResource(Res.string.theme_use_handhelds)
                    },
                    Icons.Outlined.PhoneAndroid,
                    enabled = staged && !theme.onHandhelds,
                ) { menu = false; onUseOnHandhelds() }
                MenuItem(stringResource(Res.string.theme_delete), Icons.Outlined.DeleteOutline) { menu = false; confirmDelete = true }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(Res.string.theme_delete_2, theme.name),
            body = if (theme.onHandhelds) {
                stringResource(Res.string.theme_removed_from_library_copy_staged)
            } else {
                stringResource(Res.string.theme_removed_from_theme_library_cant)
            },
            confirmLabel = stringResource(Res.string.theme_delete),
            destructive = true,
            onResult = { delete ->
                confirmDelete = false
                if (delete) onDelete()
            },
        )
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        enabled = enabled,
        onClick = onClick,
    )
}
