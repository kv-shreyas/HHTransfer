package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.data.update.UpdateActivity
import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import com.accord.hhtransfer.client.presentation.theme.cardBorder
import com.accord.hhtransfer.client.presentation.ui.components.Tile
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.res.stringResource
import com.accord.hhtransfer.client.R

/**
 * A snackbar-style card for an update the desktop is running on this phone. It sits at the bottom of
 * the screen, never blocks it and never takes focus, so whatever was being done carries on. While it
 * runs it shows a progress bar; once finished it stays a few seconds, or until dismissed.
 */
@Composable
fun UpdateSnackbar(activity: UpdateActivity?, onDismiss: () -> Unit) {
    // A finished update clears itself after a short while.
    LaunchedEffect(activity) {
        if (activity?.isFinished == true) {
            delay(UpdateProgressReporter.FINISHED_VISIBLE_MS.milliseconds)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = activity != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        if (activity != null) UpdateCard(activity, onDismiss)
    }
}

@Composable
private fun UpdateCard(activity: UpdateActivity, onDismiss: () -> Unit) {
    val c = HHTheme.colors
    val (icon, tone) = when (activity.state) {
        UpdateActivity.State.Running -> Icons.Outlined.SystemUpdate to c.updatesTile
        UpdateActivity.State.Done -> Icons.Outlined.CheckCircle to c.success
        UpdateActivity.State.Failed -> Icons.Outlined.ErrorOutline to c.danger
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(icon, tone, size = 38.dp)
                Column(Modifier.weight(1f)) {
                    Text(activity.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(activity.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                activity.percent?.takeIf { activity.state == UpdateActivity.State.Running }?.let {
                    Text("$it%", style = MaterialTheme.typography.titleSmall, color = tone.content, modifier = Modifier.padding(end = 10.dp))
                }
                if (activity.isFinished) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_dismiss), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            if (activity.state == UpdateActivity.State.Running) {
                val percent = activity.percent
                val modifier = Modifier.fillMaxWidth().padding(end = 10.dp).height(6.dp)
                val track = MaterialTheme.colorScheme.surfaceContainer
                if (percent != null) {
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = modifier, color = tone.content, trackColor = track, drawStopIndicator = {}, gapSize = 0.dp)
                } else {
                    LinearProgressIndicator(modifier = modifier, color = tone.content, trackColor = track, gapSize = 0.dp)
                }
            }
        }
    }
}
