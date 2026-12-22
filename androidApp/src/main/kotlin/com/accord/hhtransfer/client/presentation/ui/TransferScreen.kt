package com.accord.hhtransfer.client.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.UsbOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.accord.hhtransfer.client.data.UsbRole
import com.accord.hhtransfer.client.data.UsbUiState
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import com.accord.hhtransfer.client.presentation.theme.Tone
import com.accord.hhtransfer.client.presentation.ui.components.Card
import com.accord.hhtransfer.client.presentation.ui.components.ConfirmDialog
import com.accord.hhtransfer.client.presentation.ui.components.Eyebrow
import com.accord.hhtransfer.client.presentation.ui.components.InfoCallout
import com.accord.hhtransfer.client.presentation.ui.components.InfoRow
import com.accord.hhtransfer.client.presentation.ui.components.InkHeader
import com.accord.hhtransfer.client.presentation.ui.components.InkIconButton
import com.accord.hhtransfer.client.presentation.ui.components.LinkStatus
import com.accord.hhtransfer.client.presentation.ui.components.Muted
import com.accord.hhtransfer.client.presentation.ui.components.Pill
import com.accord.hhtransfer.client.presentation.ui.components.PrimaryButton
import com.accord.hhtransfer.client.presentation.ui.components.SecondaryButton
import com.accord.hhtransfer.client.presentation.ui.components.Tile
import com.accord.hhtransfer.client.presentation.viewmodel.UsbTransferViewModel
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource

// Layout rhythm for the home screen: one gutter, one gap between sections, one gap under a section label.
private val ScreenGutter = 16.dp
private val SectionGap = 20.dp // matches SettingsScreen
private val LabelGap = 8.dp
private val CardInset = 20.dp

/** The client's home: the link to the desktop host, what it is doing, and diagnostics. */
@Composable
fun TransferScreen(viewModel: UsbTransferViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val isCableConnected by viewModel.isCablePhysicallyConnected.collectAsState()
    val role by viewModel.usbRole.collectAsState()
    val progress by viewModel.progressState.collectAsState()
    val updateActivity by viewModel.updateActivity.collectAsState()
    val logLines by viewModel.logLines.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.detectAndConnect() }

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    val hostName = (state as? UsbUiState.Success)?.deviceId?.takeIf { it.isNotBlank() }
        ?: (role as? UsbRole.Client)?.connectedHostName
    val link = describeLink(state, isCableConnected, hostName)

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.reset_dialog_title),
            body = stringResource(R.string.reset_dialog_body_home),
            confirmLabel = stringResource(R.string.action_reset),
            destructive = true,
            icon = Icons.Outlined.RestartAlt,
            onResult = { ok ->
                confirmReset = false
                if (ok) viewModel.resetConnection()
            },
        )
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            link = link.header,
            // Resetting mid-session would cut off whatever the host is doing, so it waits for the cable to come out.
            canReset = !isCableConnected || state is UsbUiState.NoDevice,
            onReset = {
                showSettings = false
                viewModel.resetConnection()
            },
            onInstallUpdate = { viewModel.installAppUpdate(context) },
            onExitApp = { (context as? android.app.Activity)?.finishAffinity() },
            onBack = { showSettings = false },
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            InkHeader(
                title = Constants.App.NAME,
                subtitle = stringResource(R.string.home_subtitle, Constants.App.PACKAGE_VERSION),
                status = link.header,
            ) {
                InkIconButton(Icons.Outlined.Settings, stringResource(R.string.home_settings)) { showSettings = true }
            }
        },
        // Updates from the desktop show here, at the bottom, without blocking the screen.
        snackbarHost = { UpdateSnackbar(updateActivity, onDismiss = viewModel::dismissUpdate) },
    ) { padding ->
        // Scaffold's padding already includes the system bars, so the column adds only its own gutter.
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = ScreenGutter, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(SectionGap),
            ) {
                Section(stringResource(R.string.section_connection)) {
                    ConnectionCard(
                        state = state,
                        link = link,
                        isCableConnected = isCableConnected,
                        onRetry = viewModel::requestPermissionAndConnect,
                        onReset = { confirmReset = true },
                    )
                }

                AnimatedVisibility(progress.isVisible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Section(stringResource(R.string.section_activity)) { TransferCard(progress, onDismiss = viewModel::dismissProgress) }
                }

                AnimatedVisibility(link.step == LinkStep.Secured, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Section(stringResource(R.string.section_session)) { SessionCard(hostName ?: stringResource(R.string.default_host_name_title)) }
                }

                Section(stringResource(R.string.section_diagnostics)) {
                    DiagnosticsCard(logLines = logLines, logFilePath = viewModel.getLogFilePath(), onClear = viewModel::clearLogs)
                }

                EncryptionFooter()
            }
        }
    }
}

/** A labelled group on the home screen: the label sits close to its card, far from the one above. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LabelGap)) {
        Box(Modifier.padding(start = 4.dp).semantics { heading() }) { Eyebrow(title) }
        content()
    }
}

// ---- Link state ----------------------------------------------------------------------------------

/** How far the link to the host has got: cable, then host, then the encrypted session. */
internal enum class LinkStep { NoCable, Cable, Handshake, Secured }

/** Everything the screens show about one connection state, worked out in one place. */
internal data class LinkView(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val detail: String,
    val step: LinkStep,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val header: Pair<LinkStatus, String>,
)

@Composable
private fun describeLink(state: UsbUiState, cable: Boolean, hostName: String?): LinkView {
    val c = HHTheme.colors
    val host = hostName ?: stringResource(R.string.default_host_name)
    return when (state) {
        UsbUiState.Idle, UsbUiState.NoDevice -> if (cable) {
            LinkView(Icons.Outlined.Usb, c.info, stringResource(R.string.link_waiting_computer_title), stringResource(R.string.link_waiting_computer_detail), LinkStep.Cable, header = LinkStatus.Pending to stringResource(R.string.link_waiting_computer_header))
        } else {
            LinkView(Icons.Outlined.UsbOff, c.neutral, stringResource(R.string.link_no_cable_title), stringResource(R.string.link_no_cable_detail), LinkStep.NoCable, header = LinkStatus.Offline to stringResource(R.string.link_no_cable_header))
        }
        is UsbUiState.DeviceDetected -> LinkView(Icons.Outlined.Computer, c.info, stringResource(R.string.link_host_found_title), state.name, LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_host_found_header))
        UsbUiState.RequestingPermission -> LinkView(Icons.Outlined.Usb, c.warning, stringResource(R.string.link_permission_title), stringResource(R.string.link_permission_detail), LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_permission_header))
        // Opening the accessory: the host is on the other end, but there is no link yet.
        UsbUiState.Connecting -> LinkView(Icons.Outlined.Usb, c.info, stringResource(R.string.link_opening_title), stringResource(R.string.link_opening_detail, host), LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_connecting_header, host))
        // The link is open; the keys are exchanged once the host starts a session (or starts a new one).
        UsbUiState.WaitingForHost -> LinkView(
            Icons.Outlined.Lock, c.info, stringResource(R.string.link_waiting_host_title, host),
            stringResource(R.string.link_waiting_host_detail), LinkStep.Handshake, busy = true,
            header = LinkStatus.Pending to stringResource(R.string.link_waiting_host_header),
        )
        UsbUiState.Transferring -> LinkView(Icons.Outlined.Sync, c.info, stringResource(R.string.link_working_title), stringResource(R.string.link_working_detail, host), LinkStep.Secured, busy = true, header = LinkStatus.Online to stringResource(R.string.link_connected_to, host))
        is UsbUiState.Receiving -> LinkView(
            Icons.Outlined.CloudDownload, c.info, stringResource(R.string.link_receiving_title),
            state.fileName, LinkStep.Secured,
            header = LinkStatus.Online to stringResource(R.string.link_connected_to, host),
        )
        is UsbUiState.Success -> LinkView(
            Icons.Outlined.CheckCircle, c.success, stringResource(R.string.link_connected_to, host),
            state.message.ifBlank { stringResource(R.string.link_ready_detail) }, LinkStep.Secured,
            header = LinkStatus.Online to stringResource(R.string.link_connected_to, host),
        )
        is UsbUiState.Error -> LinkView(
            Icons.Outlined.ErrorOutline, c.danger, stringResource(R.string.link_failed), state.error,
            if (cable) LinkStep.Cable else LinkStep.NoCable, failed = true,
            header = LinkStatus.Error to stringResource(R.string.link_failed),
        )
    }
}

// ---- Connection card -----------------------------------------------------------------------------

/**
 * The hero card. Its top is a soft wash in the status colour with a large badge, so the state reads
 * from across the room; below a divider sit the step tracker and, only on failure, the actions.
 */
@Composable
private fun ConnectionCard(state: UsbUiState, link: LinkView, isCableConnected: Boolean, onRetry: () -> Unit, onReset: () -> Unit) {
    val accent by animateColorAsState(link.tone.content, label = "accent")
    val wash by animateColorAsState(link.tone.container, label = "wash")

    Card(
        Modifier.fillMaxWidth().animateContentSize(),
        padding = PaddingValues(0.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        AnimatedContent(
            targetState = link,
            contentKey = { it.title + it.step + it.failed },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "link",
            modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(wash.copy(alpha = 0.85f), wash.copy(alpha = 0f)))),
        ) { view ->
            Column(
                Modifier.fillMaxWidth().padding(start = CardInset, end = CardInset, top = 24.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StatusBadge(view)
                Text(
                    view.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    // Announced when it changes, so a screen reader hears "Connected" without hunting for it.
                    modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
                Text(
                    view.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    // An error message is the user's only clue, so it is never cut short.
                    maxLines = if (view.failed) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp).widthIn(max = 420.dp),
                )
            }
        }

        (state as? UsbUiState.Receiving)?.let { ReceivingProgress(it.progress, link.tone) }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

        Column(
            Modifier.fillMaxWidth().padding(horizontal = CardInset, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StepTracker(link.step, cable = isCableConnected || link.step >= LinkStep.Handshake, failed = link.failed, busy = link.busy)

            // Connecting is automatic: the cable monitor picks up the accessory as soon as the host opens it.
            // Only a failure waits for the user, so that is the only time actions are shown.
            if (link.failed) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(stringResource(R.string.action_reset), onReset, Modifier.weight(1f).height(48.dp), icon = Icons.Outlined.RestartAlt)
                    PrimaryButton(stringResource(R.string.action_try_again), onRetry, Modifier.weight(1f), icon = Icons.Outlined.Refresh)
                }
            }
        }
    }
}

/** A file coming in on the link itself: the percentage on the right of a thin bar in the status colour. */
@Composable
private fun ReceivingProgress(progress: Float, tone: Tone) {
    val fraction = progress.coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(start = CardInset, end = CardInset, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Muted(stringResource(R.string.progress_label), Modifier.weight(1f))
            Text(stringResource(R.string.percent, (fraction * 100).toInt()), style = MaterialTheme.typography.titleSmall, color = tone.content)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = tone.content,
            trackColor = MaterialTheme.colorScheme.surfaceContainer,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
    }
}

/**
 * A large status icon. While the app is working a ring spins around it; while it is only waiting for
 * the user or the host a soft ring pulses out instead. Connected and failed states sit still.
 */
@Composable
private fun StatusBadge(view: LinkView) {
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
private fun StepTracker(step: LinkStep, cable: Boolean, failed: Boolean, busy: Boolean) {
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

@Composable
private fun SessionCard(hostName: String) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(CardInset)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Outlined.Computer, HHTheme.colors.transferTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.session_title), style = MaterialTheme.typography.titleMedium)
                Muted(stringResource(R.string.session_subtitle))
            }
            Pill(stringResource(R.string.session_live), HHTheme.colors.success, dot = true)
        }
        Column(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            DetailRow(stringResource(R.string.session_host), hostName)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_role), stringResource(R.string.session_role_client))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_transport), stringResource(R.string.session_transport_usb))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DetailRow(stringResource(R.string.session_encryption), stringResource(R.string.session_encryption_value))
        }
        InfoCallout(stringResource(R.string.session_background_hint))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Box(Modifier.padding(vertical = 10.dp)) { InfoRow(label, value) }
}

@Composable
private fun EncryptionFooter() {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.encryption_footer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A rounded inset box on a card, for paths and other read-only values. */
@Composable
internal fun InsetBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        content()
    }
}
