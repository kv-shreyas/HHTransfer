package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import androidx.compose.ui.res.stringResource

/**
 * A large status icon. While the app is working a ring spins around it; while it is only waiting for
 * the user or the host a soft ring pulses out instead. Connected and failed states sit still.
 */
@Composable
internal fun StatusBadge(view: LinkView) {
    val waiting = !view.busy && !view.failed && view.step != LinkStep.Secured
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        if (waiting) {
            val pulse = rememberInfiniteTransition(label = "pulse")
            val t by pulse.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
                label = "ring",
            )
            Box(
                Modifier.size(76.dp)
                    .graphicsLayer { scaleX = 1f + 0.35f * t; scaleY = 1f + 0.35f * t; alpha = (1f - t) * 0.8f }
                    .background(view.tone.content.copy(alpha = 0.3f), CircleShape),
            )
        }
        if (view.busy) {
            CircularProgressIndicator(
                Modifier.size(92.dp),
                strokeWidth = 3.dp,
                color = view.tone.content,
                trackColor = view.tone.content.copy(alpha = 0.12f),
            )
        }
        Box(
            Modifier.size(76.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                .border(1.5.dp, view.tone.content.copy(alpha = 0.4f), CircleShape)
                .padding(6.dp)
                .background(view.tone.container, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(view.icon, contentDescription = null, tint = view.tone.content, modifier = Modifier.size(34.dp))
        }
    }
}

// ---- Step tracker --------------------------------------------------------------------------------

/** Three steps in a row, each with words under it, so progress never rests on colour alone. */
@Composable
internal fun StepTracker(step: LinkStep, cable: Boolean, failed: Boolean, busy: Boolean) {
    val steps = listOf(
        stringResource(R.string.step_usb_cable),
        stringResource(R.string.step_desktop_host),
        stringResource(R.string.step_encrypted),
    )
    // Index of the first step that isn't done yet.
    val current = when (step) {
        LinkStep.NoCable -> 0
        LinkStep.Cable -> if (cable) 1 else 0
        LinkStep.Handshake -> 2
        LinkStep.Secured -> 3
    }
    val trackerDescription = if (current >= steps.size) {
        stringResource(R.string.steps_all_complete)
    } else {
        stringResource(R.string.steps_progress, current + 1, steps.size, steps[current])
    }
    Row(
        // One announcement for the whole tracker instead of three loose labels.
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = trackerDescription },
        verticalAlignment = Alignment.Top,
    ) {
        steps.forEachIndexed { i, label ->
            val nodeState = when {
                i < current -> NodeState.Done
                i == current && failed -> NodeState.Failed
                i == current && busy -> NodeState.Active
                i == current -> NodeState.Next
                else -> NodeState.Pending
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Each link between two steps is drawn as two halves; both go green once the earlier step is done.
                    Connector(visible = i > 0, done = i - 1 < current, modifier = Modifier.weight(1f))
                    StepNode(nodeState)
                    Connector(visible = i < steps.lastIndex, done = i < current, modifier = Modifier.weight(1f))
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = when (nodeState) {
                        NodeState.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
                        NodeState.Failed -> HHTheme.colors.danger.content
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

private enum class NodeState { Done, Active, Next, Failed, Pending }

private val NodeSize = 24.dp

@Composable
private fun StepNode(state: NodeState) {
    val c = HHTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    when (state) {
        NodeState.Done -> Box(Modifier.size(NodeSize).background(c.success.content, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.size(15.dp))
        }
        NodeState.Failed -> Box(Modifier.size(NodeSize).background(c.danger.content, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Close, contentDescription = null, tint = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.size(15.dp))
        }
        NodeState.Active -> Box(Modifier.size(NodeSize), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(NodeSize), strokeWidth = 2.5.dp, color = primary, trackColor = primary.copy(alpha = 0.15f))
        }
        NodeState.Next -> Box(
            Modifier.size(NodeSize).border(2.dp, primary, CircleShape).padding(6.dp).background(primary, CircleShape),
        )
        NodeState.Pending -> Box(Modifier.size(NodeSize).border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), CircleShape))
    }
}

@Composable
private fun Connector(visible: Boolean, done: Boolean, modifier: Modifier) {
    val color by animateColorAsState(
        when {
            !visible -> Color.Transparent
            done -> HHTheme.colors.success.content
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "connector",
    )
    Box(modifier.height(2.dp).background(color))
}

// ---- Session -------------------------------------------------------------------------------------
