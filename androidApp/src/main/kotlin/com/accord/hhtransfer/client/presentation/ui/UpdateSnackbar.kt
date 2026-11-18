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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.data.update.UpdateActivity
import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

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
    val (icon, accent) = when (activity.state) {
        UpdateActivity.State.Running -> Icons.Default.SystemUpdate to MaterialTheme.colorScheme.primary
        UpdateActivity.State.Done -> Icons.Default.CheckCircle to Color(0xFF2E7D32)
        UpdateActivity.State.Failed -> Icons.Default.ErrorOutline to MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, contentDescription = null, tint = if (activity.state == UpdateActivity.State.Running) MaterialTheme.colorScheme.inversePrimary else accent, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(activity.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(activity.detail, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                activity.percent?.takeIf { activity.state == UpdateActivity.State.Running }?.let {
                    Text("$it%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                if (activity.isFinished) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
                } else {
                    // Keeps the text clear of the edge where the dismiss button would be.
                    androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
                }
            }
            if (activity.state == UpdateActivity.State.Running) {
                val percent = activity.percent
                val modifier = Modifier.fillMaxWidth().padding(end = 10.dp).height(4.dp)
                if (percent != null) {
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = modifier, color = MaterialTheme.colorScheme.inversePrimary)
                } else {
                    LinearProgressIndicator(modifier = modifier, color = MaterialTheme.colorScheme.inversePrimary)
                }
            }
        }
    }
}
