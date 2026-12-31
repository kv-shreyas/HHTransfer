package com.accord.hhtransfer.ui.smartnav.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.DeviceUpdate
import com.accord.hhtransfer.presentation.updates.UpdateStage
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_failed_count
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.otg_clearing
import com.accord.hhtransfer.resources.otg_clearing_folder
import com.accord.hhtransfer.resources.otg_about_left
import com.accord.hhtransfer.resources.otg_asking_hhtransfer_app_device
import com.accord.hhtransfer.resources.otg_check
import com.accord.hhtransfer.resources.otg_checking
import com.accord.hhtransfer.resources.otg_done
import com.accord.hhtransfer.resources.otg_failed
import com.accord.hhtransfer.resources.otg_failed_2
import com.accord.hhtransfer.resources.otg_failed_checking
import com.accord.hhtransfer.resources.otg_failed_sending
import com.accord.hhtransfer.resources.otg_finished
import com.accord.hhtransfer.resources.otg_progress
import com.accord.hhtransfer.resources.otg_reading_version
import com.accord.hhtransfer.resources.otg_send
import com.accord.hhtransfer.resources.otg_sending
import com.accord.hhtransfer.resources.otg_sending_2
import com.accord.hhtransfer.resources.otg_starting_transfer
import com.accord.hhtransfer.resources.otg_updated_2
import com.accord.hhtransfer.resources.otg_updating_2
import com.accord.hhtransfer.resources.update_updated
import com.accord.hhtransfer.resources.update_updated_to
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** How far the whole run has got across the card's devices; shown once an update has started. */
@Composable
internal fun RunSummary(statuses: List<DeviceUpdate>) {
    val inRun = statuses.filter { it.stage != null || it is DeviceUpdate.Updated }
    if (inRun.isEmpty()) return
    val updated = inRun.count { it is DeviceUpdate.Updated }
    val failed = inRun.count { it is DeviceUpdate.Failed }
    val running = inRun.size - updated - failed
    val overall = inRun.sumOf { it.overallFraction().toDouble() }.toFloat() / inRun.size
    val headline = if (running > 0) stringResource(Res.string.otg_updating_2, countOf(Res.plurals.count_device, inRun.size)) else stringResource(Res.string.otg_finished, countOf(Res.plurals.count_device, inRun.size))
    val counts = listOfNotNull(
        stringResource(Res.string.otg_updated_2, updated).takeIf { updated > 0 },
        stringResource(Res.string.otg_progress, running).takeIf { running > 0 },
        stringResource(Res.string.common_failed_count, failed).takeIf { failed > 0 },
    ).joinToString(" · ")
    Column(
        Modifier.padding(bottom = 4.dp).fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(headline, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(counts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(overall * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { overall },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (running == 0 && failed > 0) HHTheme.colors.danger.content else MaterialTheme.colorScheme.primary,
            drawStopIndicator = {},
        )
    }
}

/** A rough share of one device's update done: sending is most of the time the host can measure. */
private fun DeviceUpdate.overallFraction(): Float = when (this) {
    DeviceUpdate.Checking -> 0.05f
    is DeviceUpdate.Uploading -> 0.05f + 0.75f * (fraction ?: 0f)
    is DeviceUpdate.Installing -> 0.8f + 0.2f * ((percent ?: 25) / 100f)
    is DeviceUpdate.Updated, is DeviceUpdate.Failed -> 1f
    else -> 0f
}

@Composable
internal fun DeviceRow(
    device: UsbDevice,
    detail: String,
    progress: DeviceUpdate,
    workingLabel: String,
    installStep: String,
    installHint: String,
    /** The device folder emptied first, when that is chosen. */
    folder: String,
    formatter: DisplayFormatter,
) {
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(device.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.width(190.dp), contentAlignment = Alignment.CenterEnd) {
                when (progress) {
                    DeviceUpdate.Idle -> Unit
                    DeviceUpdate.ReadingVersion -> Pill(stringResource(Res.string.otg_reading_version), HHTheme.colors.neutral, dot = true)
                    DeviceUpdate.Checking -> Pill(stringResource(Res.string.otg_checking), HHTheme.colors.neutral, dot = true)
                    DeviceUpdate.Clearing -> Pill(stringResource(Res.string.otg_clearing), HHTheme.colors.neutral, dot = true)
                    is DeviceUpdate.Uploading -> Pill(progress.fraction?.let { stringResource(Res.string.otg_sending, (it * 100).toInt()) } ?: stringResource(Res.string.otg_sending_2), HHTheme.colors.info, dot = true)
                    is DeviceUpdate.Installing -> Pill(
                        progress.percent?.let { "${workingLabel.removeSuffix("…")} $it%" } ?: workingLabel,
                        HHTheme.colors.info,
                        dot = true,
                    )
                    is DeviceUpdate.Updated -> Pill(
                        when {
                            progress.note != null -> stringResource(Res.string.update_updated_to, progress.note.asString())
                            progress.versionName.isEmpty() -> stringResource(Res.string.update_updated)
                            else -> stringResource(Res.string.update_updated_to, progress.versionName)
                        },
                        HHTheme.colors.success,
                        icon = Icons.Outlined.CheckCircle,
                    )
                    is DeviceUpdate.Failed -> Pill(
                        when (progress.at) {
                            null -> stringResource(Res.string.otg_failed)
                            UpdateStage.Check -> stringResource(Res.string.otg_failed_checking)
                            UpdateStage.Send -> stringResource(Res.string.otg_failed_sending)
                            UpdateStage.Install -> stringResource(Res.string.otg_failed_2, installStep.lowercase())
                        },
                        HHTheme.colors.danger,
                    )
                }
            }
        }

        val inUpdate = progress.stage != null || progress is DeviceUpdate.Updated
        if (inUpdate) {
            Column(Modifier.padding(start = 32.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepTracker(progress, installStep)
                when (progress) {
                    DeviceUpdate.Checking -> StatusLine(stringResource(Res.string.otg_asking_hhtransfer_app_device), elapsed = null)
                    DeviceUpdate.Clearing -> StatusLine(stringResource(Res.string.otg_clearing_folder, folder), elapsed = null)
                    is DeviceUpdate.Uploading -> UploadStatus(progress, formatter)
                    is DeviceUpdate.Installing -> InstallStatus(progress, installHint, formatter)
                    else -> Unit
                }
            }
        }
        if (progress is DeviceUpdate.Failed) {
            Text(
                progress.reason.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = HHTheme.colors.danger.content,
                modifier = Modifier.padding(start = 32.dp),
            )
        }
    }
}

/** Bytes sent, speed and time left while the file goes to the device. */
@Composable
private fun UploadStatus(progress: DeviceUpdate.Uploading, formatter: DisplayFormatter) {
    val elapsedMs = rememberElapsedMillis(UpdateStage.Send)
    val fraction = progress.fraction
    if (fraction != null) {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(4.dp), drawStopIndicator = {})
    } else {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
    }
    val text = if (progress.totalBytes > 0) {
        val bytesPerSecond = if (elapsedMs >= 1_000) progress.sentBytes * 1_000 / elapsedMs else 0L
        val left = if (bytesPerSecond > 0) (progress.totalBytes - progress.sentBytes).coerceAtLeast(0) * 1_000 / bytesPerSecond else null
        listOfNotNull(
            "${formatter.size(progress.sentBytes)} of ${formatter.size(progress.totalBytes)}",
            bytesPerSecond.takeIf { it > 0 }?.let { "${formatter.size(it)}/s" },
            left?.let { stringResource(Res.string.otg_about_left, formatter.duration(it)) },
        ).joinToString(" · ")
    } else {
        stringResource(Res.string.otg_starting_transfer)
    }
    StatusLine(text, elapsed = formatter.duration(elapsedMs))
}

/** Installing or flashing: the device's own percentage and step when it reports them, otherwise a moving bar. */
@Composable
private fun InstallStatus(progress: DeviceUpdate.Installing, hint: String, formatter: DisplayFormatter) {
    val elapsed = formatter.duration(rememberElapsedMillis(UpdateStage.Install))
    val percent = progress.percent
    if (percent != null) {
        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().height(4.dp), drawStopIndicator = {})
        StatusLine("${progress.detail?.asString() ?: hint} · $percent%", elapsed = elapsed)
    } else {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
        StatusLine(hint, elapsed = elapsed)
    }
}

@Composable
private fun StatusLine(text: String, elapsed: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (elapsed != null) Text(elapsed, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Milliseconds since this step started showing, ticking once a second. */
@Composable
private fun rememberElapsedMillis(step: UpdateStage): Long {
    val started = remember(step) { TimeSource.Monotonic.markNow() }
    val elapsed by produceState(0L, started) {
        while (true) {
            value = started.elapsedNow().inWholeMilliseconds
            delay(1_000)
        }
    }
    return elapsed
}

/** Check → Send → Install/Flash, with the device's current step marked. */
@Composable
private fun StepTracker(progress: DeviceUpdate, installStep: String) {
    val labels = listOf(stringResource(Res.string.otg_check), stringResource(Res.string.otg_send), installStep)
    val current = if (progress is DeviceUpdate.Updated) labels.size else progress.stage?.ordinal ?: 0
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            if (index > 0) {
                Box(
                    Modifier.width(24.dp).height(2.dp).background(
                        if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(1.dp),
                    ),
                )
            }
            val state = when {
                index < current -> StepState.Done
                index > current -> StepState.Pending
                progress is DeviceUpdate.Failed -> StepState.Failed
                else -> StepState.Active
            }
            Step(index + 1, label, state)
        }
    }
}

@Composable
private fun Step(number: Int, label: String, state: StepState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val mark = Modifier.size(18.dp)
        when (state) {
            StepState.Done -> Box(mark.background(HHTheme.colors.success.container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, contentDescription = stringResource(Res.string.otg_done), tint = HHTheme.colors.success.content, modifier = Modifier.size(12.dp))
            }
            StepState.Active -> CircularProgressIndicator(mark.padding(2.dp), strokeWidth = 2.dp)
            StepState.Failed -> Box(mark.background(HHTheme.colors.danger.container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.otg_failed), tint = HHTheme.colors.danger.content, modifier = Modifier.size(12.dp))
            }
            StepState.Pending -> Box(mark.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (state == StepState.Active) FontWeight.SemiBold else FontWeight.Normal,
            color = when (state) {
                StepState.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
                StepState.Failed -> HHTheme.colors.danger.content
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
