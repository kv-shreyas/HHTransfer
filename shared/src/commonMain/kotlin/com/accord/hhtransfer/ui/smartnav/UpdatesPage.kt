package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.domain.model.OsUpdateTarget
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.theme.HHTheme

@Composable
internal fun UpdatesPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    appUpdates: AppUpdateViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
) {
    PageHeading(
        Icons.Outlined.Inventory2, HHTheme.colors.updatesTile, "App & firmware updates",
        "Push update packages from your workspace to the handheld. Choose which ones to send this time.",
        onOverview,
    )
    InfoCallout(
        "Pushing copies each package to its folder on the phone, to install there later. " +
            "Update on the Go and Firmware on the Go below also install the SmartNav app and receiver firmware, with no taps on the phone.",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SmartNavPackage.entries.forEach { pkg ->
            PackageRow(
                pkg,
                files = state.stagedFiles(pkg),
                checked = pkg in state.selectedPackages,
                onToggle = { viewModel.togglePackage(pkg) },
                onAdd = { viewModel.addPackageFile(pkg) },
            )
        }
    }

    val chosen = state.selectedPackages.filter { state.stagedFiles(it) > 0 }
    val files = chosen.sumOf { state.stagedFiles(it) }
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        ActionFooter(
            "${plural(chosen.size, "package")} selected · ${plural(files, "file")}",
            "Existing files with the same name are listed first, so you can skip or replace them.",
        ) {
            PrimaryButton(
                "Push ${plural(chosen.size, "package")} to ${plural(state.targets.size, "device")}",
                viewModel::pushSelectedPackages,
                enabled = chosen.isNotEmpty() && state.targets.isNotEmpty(),
                icon = Icons.Outlined.Upload,
                busy = state.isWorking,
            )
        }
    }

    // The staged SmartNav APK (the usual name first) and receiver firmware (.bin).
    fun staged(pkg: SmartNavPackage, extension: String) =
        state.folders.firstOrNull { it.name == pkg.folderName }?.contentFiles.orEmpty().filter { it.name.endsWith(extension, ignoreCase = true) }
    val apks = staged(SmartNavPackage.App, ".apk")
    UpdateOnTheGoCards(
        apk = apks.firstOrNull { it.name == AppUpdateTarget.APK_NAME } ?: apks.firstOrNull(),
        firmware = staged(SmartNavPackage.Firmware, ".bin").firstOrNull(),
        // An OS update needs both files; the payload stands for the pair.
        osPayload = staged(SmartNavPackage.Os, ".txt").takeIf { it.any { f -> f.name == OsUpdateTarget.PROPERTIES } }
            ?.let { staged(SmartNavPackage.Os, ".bin").firstOrNull { it.name == OsUpdateTarget.PAYLOAD } },
        targets = state.targets,
        viewModel = appUpdates,
        formatter = formatter,
    )
}

@Composable
private fun PackageRow(pkg: SmartNavPackage, files: Int, checked: Boolean, onToggle: () -> Unit, onAdd: () -> Unit) {
    val (icon, tone) = when (pkg) {
        SmartNavPackage.App -> Icons.Outlined.InstallMobile to HHTheme.colors.transferTile
        SmartNavPackage.Os -> Icons.Outlined.SystemUpdate to HHTheme.colors.updatesTile
        SmartNavPackage.Firmware -> Icons.Outlined.Memory to HHTheme.colors.mapsTile
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { onToggle() },
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked, onCheckedChange = null)
            Tile(icon, tone)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(pkg.title, style = MaterialTheme.typography.titleMedium)
                Muted(pkg.description)
                PathText("→ ${pkg.remoteDirectory}")
            }
            Column(Modifier.width(110.dp)) {
                Text("In workspace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(plural(files, "file"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Box(Modifier.width(130.dp)) {
                if (files > 0) Pill("Ready to push", HHTheme.colors.info, dot = true) else Pill("Nothing staged", HHTheme.colors.neutral)
            }
            SecondaryButton("Add file…", onAdd)
        }
    }
}
