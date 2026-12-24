package com.accord.hhtransfer.client.presentation.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.domain.model.SelfUpdateResult
import com.accord.hhtransfer.client.domain.model.UsbRole
import com.accord.hhtransfer.client.presentation.theme.Tone
import com.accord.hhtransfer.client.presentation.ui.components.Card
import com.accord.hhtransfer.client.presentation.ui.components.ConfirmDialog
import com.accord.hhtransfer.client.presentation.ui.components.Eyebrow
import com.accord.hhtransfer.client.presentation.ui.components.InkHeader
import com.accord.hhtransfer.client.presentation.ui.components.InkIconButton
import com.accord.hhtransfer.client.presentation.ui.components.Muted
import com.accord.hhtransfer.client.presentation.ui.components.PrimaryButton
import com.accord.hhtransfer.client.presentation.ui.components.SecondaryButton
import com.accord.hhtransfer.client.presentation.viewmodel.AppearanceViewModel
import com.accord.hhtransfer.client.presentation.viewmodel.UsbTransferViewModel

// Layout rhythm for the home screen: one gutter, one gap between sections, one gap under a section label.

private val ScreenGutter = 16.dp

private val SectionGap = 20.dp // matches SettingsScreen

private val LabelGap = 8.dp

internal val CardInset = 20.dp

/** The client's home: the link to the desktop host, what it is doing, and diagnostics. */
@Composable
fun TransferScreen(
    viewModel: UsbTransferViewModel = hiltViewModel(),
    appearanceViewModel: AppearanceViewModel = hiltViewModel(),
) {
    val appearance by appearanceViewModel.appearance.collectAsState()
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

    val hostName = (state as? LinkState.Success)?.deviceId?.takeIf { it.isNotBlank() }
        ?: (role as? UsbRole.Client)?.connectedHostName
    val link = describeLink(state, isCableConnected, hostName)

    // The self-update's outcome, told once as a toast; opening the installer needs no message.
    val selfUpdate by viewModel.selfUpdateResult.collectAsState()
    LaunchedEffect(selfUpdate) {
        val result = selfUpdate ?: return@LaunchedEffect
        val message = when (result) {
            is SelfUpdateResult.NotFound -> context.getString(R.string.update_not_found, result.expectedFile, result.folder)
            SelfUpdateResult.NeedsInstallPermission -> context.getString(R.string.update_grant_install_permission)
            is SelfUpdateResult.Failed -> context.getString(R.string.update_failed, result.reason)
            SelfUpdateResult.InstallerOpened -> null
        }
        message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        viewModel.consumeSelfUpdateResult()
    }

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
            appearance = appearance,
            onThemeMode = appearanceViewModel::setThemeMode,
            onAccent = appearanceViewModel::setAccent,
            link = link.header,
            // Resetting mid-session would cut off whatever the host is doing, so it waits for the cable to come out.
            canReset = !isCableConnected || state is LinkState.NoDevice,
            onReset = {
                showSettings = false
                viewModel.resetConnection()
            },
            onInstallUpdate = viewModel::installAppUpdate,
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

/**
 * The hero card. Its top is a soft wash in the status colour with a large badge, so the state reads
 * from across the room; below a divider sit the step tracker and, only on failure, the actions.
 */
@Composable
private fun ConnectionCard(state: LinkState, link: LinkView, isCableConnected: Boolean, onRetry: () -> Unit, onReset: () -> Unit) {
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

        (state as? LinkState.Receiving)?.let { ReceivingProgress(it.progress, link.tone) }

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
