package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_couldnt_read_device
import com.accord.hhtransfer.resources.devices_info_battery
import com.accord.hhtransfer.resources.devices_info_battery_capacity
import com.accord.hhtransfer.resources.devices_info_battery_health
import com.accord.hhtransfer.resources.devices_info_battery_level
import com.accord.hhtransfer.resources.devices_info_battery_status
import com.accord.hhtransfer.resources.devices_info_firmware_hint
import com.accord.hhtransfer.resources.devices_info_firmware_version
import com.accord.hhtransfer.resources.devices_info_mah
import com.accord.hhtransfer.resources.devices_info_os_version
import com.accord.hhtransfer.resources.devices_info_percent
import com.accord.hhtransfer.resources.devices_info_power_source
import com.accord.hhtransfer.resources.devices_info_reading
import com.accord.hhtransfer.resources.devices_info_refresh
import com.accord.hhtransfer.resources.devices_info_section_software
import com.accord.hhtransfer.resources.devices_info_serial
import com.accord.hhtransfer.resources.devices_info_smartnav_version
import com.accord.hhtransfer.resources.devices_info_subtitle
import com.accord.hhtransfer.resources.devices_info_title
import com.accord.hhtransfer.resources.devices_info_unavailable
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.Eyebrow
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/**
 * The chosen device's details, as SmartNav_V3's About screen shows them: SmartNav's version, the OS
 * and receiver firmware versions, and the serial number; beside them, the battery's charge, status
 * and rated capacity; below them, how much of the device SmartNav takes. Values the device couldn't read
 * say so rather than leaving a gap.
 */
@Composable
internal fun DeviceInfoTab(device: ChosenDeviceInfo, storage: DeviceStorage, formatter: DisplayFormatter) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Side by side, the storage card a little wider, once there's room for both; one above the other before.
        val wide = maxWidth >= 900.dp
        val scroll = rememberScrollState()
        if (wide) {
            Row(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                Card(Modifier.weight(1f)) { InfoCard(device) }
                Card(Modifier.weight(1.25f)) { StorageSection(storage, formatter) }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Card(Modifier.fillMaxWidth()) { InfoCard(device) }
                Card(Modifier.fillMaxWidth()) { StorageSection(storage, formatter) }
            }
        }
    }
}

/** Device info, as SmartNav's About screen shows it: SmartNav's versions and serial, then the battery. */
@Composable
private fun InfoCard(device: ChosenDeviceInfo) {
    val state = device.state
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CardHeader(stringResource(Res.string.devices_info_title), stringResource(Res.string.devices_info_subtitle, device.label)) {
            SecondaryButton(
                stringResource(Res.string.devices_info_refresh),
                { device.onRefresh?.invoke() },
                enabled = device.onRefresh != null && state?.isLoading != true,
                icon = Icons.Outlined.Refresh,
            )
        }
        if (state?.isLoading == true) LinearProgressIndicator(Modifier.fillMaxWidth())
        state?.error?.let {
            Text(
                stringResource(Res.string.devices_couldnt_read_device, it.asString()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val info = state?.info
        if (info != null) {
            SoftwareSection(info)
            BatterySection(info.battery)
        } else if (state?.isLoading != false) {
            Muted(stringResource(Res.string.devices_info_reading))
        }
    }
}

@Composable
private fun SoftwareSection(info: DeviceInfo) {
    InfoSection(stringResource(Res.string.devices_info_section_software)) {
        InfoRow(Icons.Outlined.Apps, stringResource(Res.string.devices_info_smartnav_version), info.smartNavVersion)
        InfoDivider()
        InfoRow(Icons.Outlined.Android, stringResource(Res.string.devices_info_os_version), info.osVersion)
        InfoDivider()
        InfoRow(
            Icons.Outlined.Memory, stringResource(Res.string.devices_info_firmware_version), info.firmwareVersion,
            hint = if (info.firmwareVersion == null) stringResource(Res.string.devices_info_firmware_hint) else null,
        )
        InfoDivider()
        InfoRow(Icons.Outlined.Tag, stringResource(Res.string.devices_info_serial), info.serialNumber)
    }
}

@Composable
private fun BatterySection(battery: BatteryInfo) {
    InfoSection(stringResource(Res.string.devices_info_battery)) {
        val charging = battery.status == BatteryStatus.Charging
        BatteryLevel(battery.levelPercent, charging)
        InfoDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RowLabel(if (charging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryFull, stringResource(Res.string.devices_info_battery_status))
            Pill(stringResource(battery.status.label), battery.status.tone(), dot = true)
        }
        InfoDivider()
        InfoRow(Icons.Outlined.Power, stringResource(Res.string.devices_info_power_source), stringResource(battery.powerSource.label))
        InfoDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RowLabel(Icons.Outlined.FavoriteBorder, stringResource(Res.string.devices_info_battery_health))
            Pill(stringResource(battery.health.label), battery.health.tone(), dot = true)
        }
        InfoDivider()
        InfoRow(
            Icons.Outlined.Bolt, stringResource(Res.string.devices_info_battery_capacity),
            battery.capacityMah?.let { stringResource(Res.string.devices_info_mah, it.toString()) },
        )
    }
}

/** The charge as a number and a bar, coloured by how low it is. */
@Composable
private fun BatteryLevel(percent: Int?, charging: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabel(Icons.Outlined.BatteryFull, stringResource(Res.string.devices_info_battery_level))
            Text(
                percent?.let { stringResource(Res.string.devices_info_percent, it.toString()) } ?: stringResource(Res.string.devices_info_unavailable),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        if (percent != null) {
            val tone = when {
                charging || percent >= 30 -> HHTheme.colors.success
                percent >= 15 -> HHTheme.colors.warning
                else -> HHTheme.colors.danger
            }
            Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))) {
                Box(Modifier.fillMaxWidth(percent / 100f).fillMaxHeight().background(tone.content, RoundedCornerShape(4.dp)))
            }
        }
    }
}

/** A bordered group of the Info tab, titled, with optional [actions] beside the title. */
@Composable
internal fun InfoSection(title: String, actions: @Composable RowScope.() -> Unit = {}, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Eyebrow(title) }
            actions()
        }
        content()
    }
}

/** A label and its value; a value the device couldn't read shows as "Not available". */
@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String?, hint: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        RowLabel(icon, label, hint)
        // Selectable, so a serial or version can be copied.
        SelectionContainer {
            Text(
                value ?: stringResource(Res.string.devices_info_unavailable),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (value != null) FontWeight.SemiBold else FontWeight.Normal,
                color = if (value != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowScope.RowLabel(icon: ImageVector, label: String, hint: String? = null) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    Column(Modifier.weight(1f).padding(start = 12.dp, end = 12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        hint?.let { Muted(it) }
    }
}

@Composable
private fun InfoDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

@Composable
internal fun BatteryStatus.tone(): Tone = when (this) {
    BatteryStatus.Charging, BatteryStatus.Full -> HHTheme.colors.success
    BatteryStatus.NotCharging -> HHTheme.colors.warning
    BatteryStatus.Discharging, BatteryStatus.Unknown -> HHTheme.colors.neutral
}

@Composable
internal fun BatteryHealth.tone(): Tone = when (this) {
    BatteryHealth.Good -> HHTheme.colors.success
    BatteryHealth.Unknown -> HHTheme.colors.neutral
    BatteryHealth.Overheat, BatteryHealth.Cold -> HHTheme.colors.warning
    BatteryHealth.Dead, BatteryHealth.OverVoltage, BatteryHealth.Failure -> HHTheme.colors.danger
}
