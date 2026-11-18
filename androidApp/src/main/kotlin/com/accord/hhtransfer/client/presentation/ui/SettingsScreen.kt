package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.presentation.theme.AccentColor
import com.accord.hhtransfer.client.presentation.theme.ThemeManager
import com.accord.hhtransfer.client.presentation.theme.ThemeMode
import com.accord.hhtransfer.client.presentation.theme.onSwatch
import com.accord.hhtransfer.client.presentation.theme.swatch
import com.accord.hhtransfer.client.presentation.ui.components.Card
import com.accord.hhtransfer.client.presentation.ui.components.ConfirmDialog
import com.accord.hhtransfer.client.presentation.ui.components.Eyebrow
import com.accord.hhtransfer.client.presentation.ui.components.InfoRow
import com.accord.hhtransfer.client.presentation.ui.components.InkHeader
import com.accord.hhtransfer.client.presentation.ui.components.InkIconButton
import com.accord.hhtransfer.client.presentation.ui.components.LinkStatus
import com.accord.hhtransfer.client.presentation.ui.components.Muted
import com.accord.hhtransfer.client.presentation.ui.components.SecondaryButton

/** Appearance, the connection reset, and app details: the desktop's Settings, sized for a phone. */
@Composable
fun SettingsScreen(
    link: Pair<LinkStatus, String>,
    canReset: Boolean,
    onReset: () -> Unit,
    onInstallUpdate: () -> Unit,
    onExitApp: () -> Unit,
    onBack: () -> Unit,
) {
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }

    when (confirm) {
        CONFIRM_RESET -> ConfirmDialog(
            title = "Reset the connection?",
            body = "Clears saved state and stops the background service, so the next connection to the desktop host starts fresh.",
            confirmLabel = "Reset",
            destructive = true,
            icon = Icons.Outlined.Refresh,
            onResult = { ok -> confirm = null; if (ok) onReset() },
        )
        CONFIRM_UPDATE -> ConfirmDialog(
            title = "Install the update?",
            body = "Installs the update package the desktop host copied to this device. The app restarts when it's done.",
            confirmLabel = "Install",
            icon = Icons.Outlined.SystemUpdate,
            onResult = { ok -> confirm = null; if (ok) onInstallUpdate() },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            InkHeader(
                title = "Settings",
                subtitle = "Appearance, connection and app details",
                navigation = { InkIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack) },
                status = link,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(16.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Section("Appearance") {
                    SettingRow("Theme", "Follow the system, or always use light or dark.")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { i, mode ->
                            SegmentedButton(
                                selected = ThemeManager.themeMode == mode,
                                onClick = { ThemeManager.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                                modifier = Modifier.height(40.dp),
                            ) { Text(mode.label, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow("Accent colour", "Used for buttons, highlights and selection. Matches the desktop's choices.")
                    AccentPicker(ThemeManager.accent, ThemeManager.isDark(), ThemeManager::updateAccent)
                }

                Section("Connection") {
                    SettingRow(
                        "Reset connection",
                        if (canReset) "Clears saved state and stops the background service, ready for a fresh connection."
                        else "Unplug the USB cable first, so nothing the host is doing gets cut off.",
                    )
                    SecondaryButton(
                        "Reset & start fresh",
                        { confirm = CONFIRM_RESET },
                        Modifier.fillMaxWidth(),
                        enabled = canReset,
                        icon = Icons.Outlined.Refresh,
                        contentColor = MaterialTheme.colorScheme.error,
                    )
                }

                Section("About") {
                    InfoRow("Application", Constants.App.NAME)
                    InfoRow("Version", Constants.App.PACKAGE_VERSION)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow("Install update", "Installs an update package the desktop host has copied to this device.")
                    SecondaryButton("Install update", { confirm = CONFIRM_UPDATE }, Modifier.fillMaxWidth(), icon = Icons.Outlined.SystemUpdate)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Exit ${Constants.App.NAME}", style = MaterialTheme.typography.titleSmall)
                            Muted("Closes the app's screen.")
                        }
                        TextButton(onExitApp, shape = MaterialTheme.shapes.small) {
                            Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text("Exit", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }

                Text(
                    "© 2026 Accord Software · ${Constants.App.NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                )
            }
        }
    }
}

private const val CONFIRM_RESET = "reset"
private const val CONFIRM_UPDATE = "update"

/** An eyebrow label over a card, as on the desktop's Settings screen. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(start = 4.dp)) { Eyebrow(title) }
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
        }
    }
}

/** A setting's name and description; its control sits under it, since a phone is too narrow to share the row. */
@Composable
private fun SettingRow(title: String, description: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Muted(description)
    }
}

/** One swatch per accent, named underneath, so the choice never rests on colour alone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentPicker(selected: AccentColor, darkTheme: Boolean, onSelect: (AccentColor) -> Unit) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
        AccentColor.entries.forEach { accent ->
            val isSelected = accent == selected
            Column(
                Modifier.width(52.dp)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(accent) })
                    .semantics { contentDescription = "${accent.label} accent" }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.size(40.dp)
                        .border(2.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(accent.swatch(darkTheme), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = accent.onSwatch(darkTheme), modifier = Modifier.size(18.dp))
                }
                Text(
                    accent.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
