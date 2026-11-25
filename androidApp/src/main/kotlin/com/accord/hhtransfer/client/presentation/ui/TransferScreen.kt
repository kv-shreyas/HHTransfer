package com.accord.hhtransfer.client.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.UsbOff
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.accord.hhtransfer.client.data.UsbRole
import com.accord.hhtransfer.client.data.UsbUiState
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
            title = "Reset the connection?",
            body = "Ends the session with the desktop host, stops the background service and clears saved state, so the next connection starts fresh.",
            confirmLabel = "Reset",
            destructive = true,
            icon = Icons.Outlined.Refresh,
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
                subtitle = "Handheld client · v${Constants.App.PACKAGE_VERSION}",
                status = link.header,
            ) {
                InkIconButton(Icons.Outlined.Settings, "Settings") { showSettings = true }
            }
        },
        // Updates from the desktop show here, at the bottom, without blocking the screen.
        snackbarHost = { UpdateSnackbar(updateActivity, onDismiss = viewModel::dismissUpdate) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Eyebrow("Connection")
                ConnectionCard(
                    state = state,
                    link = link,
                    isCableConnected = isCableConnected,
                    onConnect = viewModel::requestPermissionAndConnect,
                    onReset = { confirmReset = true },
                )

                AnimatedVisibility(progress.isVisible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    TransferCard(progress, onDismiss = viewModel::dismissProgress)
                }

                if (link.step == LinkStep.Secured) SessionCard(hostName ?: "Desktop host")

                Eyebrow("Diagnostics")
                DiagnosticsCard(logLines = logLines, logFilePath = viewModel.getLogFilePath(), onClear = viewModel::clearLogs)

                EncryptionFooter()
            }
        }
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
    val host = hostName ?: "desktop host"
    return when (state) {
        UsbUiState.Idle, UsbUiState.NoDevice -> if (cable) {
            LinkView(Icons.Outlined.Usb, c.info, "Waiting for the computer", "Cable detected. Open HHTransfer on the computer and this handheld connects by itself.", LinkStep.Cable, header = LinkStatus.Pending to "Cable connected · waiting for host")
        } else {
            LinkView(Icons.Outlined.UsbOff, c.neutral, "Plug in the USB cable", "Connect this handheld to the computer running HHTransfer. It connects by itself.", LinkStep.NoCable, header = LinkStatus.Offline to "Not connected")
        }
        is UsbUiState.DeviceDetected -> LinkView(Icons.Outlined.Computer, c.info, "Host found", state.name, LinkStep.Cable, busy = true, header = LinkStatus.Pending to "Host found · connecting")
        UsbUiState.RequestingPermission -> LinkView(Icons.Outlined.Usb, c.warning, "Allow USB access", "Accept the prompt on screen so the host can talk to this device.", LinkStep.Cable, busy = true, header = LinkStatus.Pending to "Waiting for USB permission")
        // Opening the accessory: the host is on the other end, but there is no link yet.
        UsbUiState.Connecting -> LinkView(Icons.Outlined.Usb, c.info, "Opening the link", "Connecting to $host over USB…", LinkStep.Cable, busy = true, header = LinkStatus.Pending to "Connecting to $host")
        // The link is open; the keys are exchanged once the host starts a session (or starts a new one).
        UsbUiState.WaitingForHost -> LinkView(
            Icons.Outlined.Lock, c.info, "Waiting for $host",
            "The USB link is open. The encrypted session starts when HHTransfer on the computer connects.", LinkStep.Handshake, busy = true,
            header = LinkStatus.Pending to "Link open · waiting for host",
        )
        UsbUiState.Transferring -> LinkView(Icons.Outlined.Sync, c.info, "Working", "Handling a request from $host…", LinkStep.Secured, busy = true, header = LinkStatus.Online to "Connected to $host")
        is UsbUiState.Receiving -> LinkView(
            Icons.Outlined.CloudDownload, c.info, "Receiving a file",
            "${state.fileName} · ${(state.progress.coerceIn(0f, 1f) * 100).toInt()}%", LinkStep.Secured,
            header = LinkStatus.Online to "Connected to $host",
        )
        is UsbUiState.Success -> LinkView(
            Icons.Outlined.CheckCircle, c.success, "Connected to $host",
            state.message.ifBlank { "Ready for requests from the host." }, LinkStep.Secured,
            header = LinkStatus.Online to "Connected to $host",
        )
        is UsbUiState.Error -> LinkView(
            Icons.Outlined.ErrorOutline, c.danger, "Connection failed", state.error,
            if (cable) LinkStep.Cable else LinkStep.NoCable, failed = true,
            header = LinkStatus.Error to "Connection failed",
        )
    }
}

// ---- Connection card -----------------------------------------------------------------------------

@Composable
private fun ConnectionCard(state: UsbUiState, link: LinkView, isCableConnected: Boolean, onConnect: () -> Unit, onReset: () -> Unit) {
    Card(Modifier.fillMaxWidth().animateContentSize()) {
        AnimatedContent(
            targetState = link,
            contentKey = { it.title + it.step },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "link",
        ) { view ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Tile(view.icon, view.tone, size = 52.dp)
                    if (view.busy) CircularProgressIndicator(Modifier.size(60.dp), strokeWidth = 2.dp, color = view.tone.content)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(view.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Muted(view.detail)
                }
            }
        }

        (state as? UsbUiState.Receiving)?.let { receiving ->
            LinearProgressIndicator(
                progress = { receiving.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        StepTracker(link.step, cable = isCableConnected || link.step >= LinkStep.Handshake, failed = link.failed, busy = link.busy)

        // Connecting is automatic: the cable monitor picks up the accessory as soon as the host opens it.
        // Only a failure waits for the user, so that is the only time actions are shown.
        if (link.failed) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Retry", onConnect, Modifier.weight(1f), icon = Icons.Outlined.Refresh)
                SecondaryButton("Reset", onReset, Modifier.height(48.dp))
            }
        }
    }
}

/** Three steps in a row, each with words under it, so progress never rests on colour alone. */
@Composable
private fun StepTracker(step: LinkStep, cable: Boolean, failed: Boolean, busy: Boolean) {
    val steps = listOf("USB cable", "Desktop host", "Encrypted")
    // Index of the first step that isn't done yet.
    val current = when (step) {
        LinkStep.NoCable -> 0
        LinkStep.Cable -> if (cable) 1 else 0
        LinkStep.Handshake -> 2
        LinkStep.Secured -> 3
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        steps.forEachIndexed { i, label ->
            val nodeState = when {
                i < current -> NodeState.Done
                i == current && failed -> NodeState.Failed
                i == current && busy -> NodeState.Active
                i == current -> NodeState.Next
                else -> NodeState.Pending
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Each link between two steps is drawn as two halves; both go green once the earlier step is done.
                    Connector(visible = i > 0, done = i - 1 < current, modifier = Modifier.weight(1f))
                    StepNode(nodeState)
                    Connector(visible = i < steps.lastIndex, done = i < current, modifier = Modifier.weight(1f))
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (nodeState == NodeState.Pending) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private enum class NodeState { Done, Active, Next, Failed, Pending }

@Composable
private fun StepNode(state: NodeState) {
    val c = HHTheme.colors
    val size = 26.dp
    when (state) {
        NodeState.Done -> Box(Modifier.size(size).background(c.success.content, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.size(16.dp))
        }
        NodeState.Failed -> Box(Modifier.size(size).background(c.danger.container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Close, contentDescription = null, tint = c.danger.content, modifier = Modifier.size(16.dp))
        }
        NodeState.Active -> Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(size), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
        }
        NodeState.Next -> Box(
            Modifier.size(size).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        NodeState.Pending -> Box(Modifier.size(size).border(2.dp, MaterialTheme.colorScheme.outline, CircleShape))
    }
}

@Composable
private fun Connector(visible: Boolean, done: Boolean, modifier: Modifier) {
    Box(
        modifier.height(2.dp).background(
            when {
                !visible -> Color.Transparent
                done -> HHTheme.colors.success.content
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
    )
}

// ---- Session -------------------------------------------------------------------------------------

@Composable
private fun SessionCard(hostName: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Outlined.Computer, HHTheme.colors.transferTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text("Session", style = MaterialTheme.typography.titleMedium)
                Muted("The host drives everything from the computer.")
            }
            Pill("Live", HHTheme.colors.success, dot = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoRow("Host", hostName)
            InfoRow("This device", "Client")
            InfoRow("Encryption", "ECDH · AES-256")
        }
        InfoCallout("You can switch to another app: the host keeps working with this device in the background.")
    }
}

@Composable
private fun EncryptionFooter() {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text("End-to-end encrypted via ECDH & AES-256", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A rounded inset box on a card, for paths and other read-only values. */
@Composable
internal fun InsetBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        content()
    }
}
