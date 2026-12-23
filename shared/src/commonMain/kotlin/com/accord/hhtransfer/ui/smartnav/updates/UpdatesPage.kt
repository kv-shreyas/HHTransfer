package com.accord.hhtransfer.ui.smartnav.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.presentation.common.descriptionRes
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_status
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_package
import com.accord.hhtransfer.resources.count_phone
import com.accord.hhtransfer.resources.phone_app_no_taps
import com.accord.hhtransfer.resources.smartnav_page_updates
import com.accord.hhtransfer.resources.updates_add_file
import com.accord.hhtransfer.resources.updates_folder_on_phone
import com.accord.hhtransfer.resources.updates_install_on_the_go
import com.accord.hhtransfer.resources.updates_nothing_staged
import com.accord.hhtransfer.resources.updates_package
import com.accord.hhtransfer.resources.updates_push_packages
import com.accord.hhtransfer.resources.updates_push_to_phones
import com.accord.hhtransfer.resources.updates_ready_to_push
import com.accord.hhtransfer.resources.updates_selection_summary
import com.accord.hhtransfer.resources.updates_staged
import com.accord.hhtransfer.resources.updates_tick_target
import com.accord.hhtransfer.ui.smartnav.common.ActionFooter
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.Section
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/**
 * Updates for the handheld, in two parts: pushing staged packages to their folders on the phone
 * (installed there later), and the "on the Go" updates that install on the phone straight away.
 */
@Composable
internal fun UpdatesPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    appUpdates: AppUpdateViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
) {
    PageHeading(
        Icons.Outlined.Inventory2, HHTheme.colors.updatesTile, stringResource(Res.string.smartnav_page_updates),
        null,
        onOverview,
    )

    // The staged SmartNav APK (the usual name first) and receiver firmware (.bin).
    fun staged(pkg: SmartNavPackage, extension: String) =
        state.folders.firstOrNull { it.name == pkg.folderName }?.contentFiles.orEmpty().filter { it.name.endsWith(extension, ignoreCase = true) }
    val apks = staged(SmartNavPackage.App, FileExtensions.APK_SUFFIX)
    Section(
        stringResource(Res.string.updates_install_on_the_go),
        null,
        actions = { Pill(stringResource(Res.string.phone_app_no_taps), HHTheme.colors.info) },
    ) {
        UpdateOnTheGoCards(
            apk = apks.firstOrNull { it.name == AppUpdateTarget.APK_NAME } ?: apks.firstOrNull(),
            firmware = staged(SmartNavPackage.Firmware, FileExtensions.BIN_SUFFIX).firstOrNull(),
            // An OS update needs both files; the payload stands for the pair.
            osPayload = staged(SmartNavPackage.Os, FileExtensions.TXT_SUFFIX).takeIf { it.any { f -> f.name == OsUpdateTarget.PROPERTIES } }
                ?.let { staged(SmartNavPackage.Os, FileExtensions.BIN_SUFFIX).firstOrNull { it.name == OsUpdateTarget.PAYLOAD } },
            targets = state.targets,
            viewModel = appUpdates,
            formatter = formatter,
        )
    }

    Section(
        stringResource(Res.string.updates_push_packages),
        null,
    ) {
        PackageTable(state, viewModel)
    }

}

private val SmartNavPackage.icon: ImageVector
    get() = when (this) {
        SmartNavPackage.App -> Icons.Outlined.InstallMobile
        SmartNavPackage.Os -> Icons.Outlined.SystemUpdate
        SmartNavPackage.Firmware -> Icons.Outlined.Memory
    }

private val SmartNavPackage.tone: Tone
    @Composable get() = when (this) {
        SmartNavPackage.App -> HHTheme.colors.transferTile
        SmartNavPackage.Os -> HHTheme.colors.updatesTile
        SmartNavPackage.Firmware -> HHTheme.colors.mapsTile
    }

/**
 * The three packages as one table: a column header, a row per package with every value in its own
 * aligned column, and the push action along the bottom. Narrow windows stack each row instead.
 */
@Composable
private fun PackageTable(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val chosen = state.selectedPackages.filter { state.stagedFiles(it) > 0 }
    val files = chosen.sumOf { state.stagedFiles(it) }

    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= TABLE_MIN_WIDTH
            Column {
                if (wide) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(CHECK_COLUMN))
                        HeaderCell(stringResource(Res.string.updates_package), Modifier.weight(1.3f))
                        HeaderCell(stringResource(Res.string.updates_folder_on_phone), Modifier.weight(1f))
                        HeaderCell(stringResource(Res.string.updates_staged), Modifier.width(STAGED_COLUMN))
                        HeaderCell(stringResource(Res.string.common_status), Modifier.width(STATUS_COLUMN))
                        Box(Modifier.width(ACTION_COLUMN))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                SmartNavPackage.entries.forEachIndexed { index, pkg ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                    PackageRow(
                        pkg,
                        files = state.stagedFiles(pkg),
                        checked = pkg in state.selectedPackages,
                        wide = wide,
                        onToggle = { viewModel.togglePackage(pkg) },
                        onAdd = { viewModel.addPackageFile(pkg) },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ActionFooter(
            stringResource(Res.string.updates_selection_summary, countOf(Res.plurals.count_package, chosen.size), countOf(Res.plurals.count_file, files)),
            if (state.targets.isEmpty()) stringResource(Res.string.updates_tick_target) else null,
        ) {
            PrimaryButton(
                stringResource(Res.string.updates_push_to_phones, countOf(Res.plurals.count_phone, state.targets.size)),
                viewModel::pushSelectedPackages,
                enabled = chosen.isNotEmpty() && state.targets.isNotEmpty(),
                icon = Icons.Outlined.Upload,
                busy = state.isWorking,
            )
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

@Composable
private fun PackageRow(pkg: SmartNavPackage, files: Int, checked: Boolean, wide: Boolean, onToggle: () -> Unit, onAdd: () -> Unit) {
    val status: @Composable () -> Unit = {
        if (files > 0) Pill(stringResource(Res.string.updates_ready_to_push), HHTheme.colors.info, dot = true) else Pill(stringResource(Res.string.updates_nothing_staged), HHTheme.colors.neutral)
    }
    val rowModifier = Modifier.fillMaxWidth()
        .toggleable(checked, role = Role.Checkbox) { onToggle() }
        .background(if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else Color.Transparent)
        .padding(horizontal = 20.dp, vertical = 14.dp)

    if (wide) {
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(CHECK_COLUMN)) { Checkbox(checked, onCheckedChange = null) }
            PackageName(pkg, Modifier.weight(1.3f))
            PathText(pkg.remoteDirectory, Modifier.weight(1f))
            Text(countOf(Res.plurals.count_file, files), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(STAGED_COLUMN))
            Box(Modifier.width(STATUS_COLUMN)) { status() }
            Box(Modifier.width(ACTION_COLUMN), contentAlignment = Alignment.CenterEnd) { SecondaryButton(stringResource(Res.string.updates_add_file), onAdd, icon = Icons.Outlined.Add) }
        }
    } else {
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Checkbox(checked, onCheckedChange = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PackageName(pkg, Modifier)
                PathText("→ ${pkg.remoteDirectory}")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    status()
                    Muted(countOf(Res.plurals.count_file, files), Modifier.weight(1f))
                    SecondaryButton(stringResource(Res.string.updates_add_file), onAdd, icon = Icons.Outlined.Add)
                }
            }
        }
    }
}

@Composable
private fun PackageName(pkg: SmartNavPackage, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(pkg.icon, pkg.tone, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(pkg.labelRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(pkg.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A label column of fixed width and its content beside it, so every field in a card lines up. */
@Composable
internal fun FieldRow(label: String, wide: Boolean, content: @Composable () -> Unit) {
    if (wide) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(FIELD_LABEL_WIDTH).padding(top = 10.dp))
            Box(Modifier.weight(1f)) { content() }
        }
    } else {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

private val TABLE_MIN_WIDTH = 820.dp
private val COLUMN_GAP = 16.dp
private val CHECK_COLUMN = 24.dp
private val STAGED_COLUMN = 72.dp
private val STATUS_COLUMN = 140.dp
private val ACTION_COLUMN = 130.dp
internal val FIELD_LABEL_WIDTH = 120.dp
