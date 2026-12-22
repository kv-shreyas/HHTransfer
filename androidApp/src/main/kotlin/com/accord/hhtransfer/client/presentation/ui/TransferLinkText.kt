package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.UsbOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import com.accord.hhtransfer.client.presentation.theme.Tone
import com.accord.hhtransfer.client.presentation.ui.components.LinkStatus
import androidx.compose.ui.res.stringResource
import com.accord.hhtransfer.client.domain.model.LinkError
import com.accord.hhtransfer.client.domain.model.LinkEvent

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
internal fun describeLink(state: LinkState, cable: Boolean, hostName: String?): LinkView {
    val c = HHTheme.colors
    val host = hostName ?: stringResource(R.string.default_host_name)
    return when (state) {
        LinkState.Idle, LinkState.NoDevice -> if (cable) {
            LinkView(Icons.Outlined.Usb, c.info, stringResource(R.string.link_waiting_computer_title), stringResource(R.string.link_waiting_computer_detail), LinkStep.Cable, header = LinkStatus.Pending to stringResource(R.string.link_waiting_computer_header))
        } else {
            LinkView(Icons.Outlined.UsbOff, c.neutral, stringResource(R.string.link_no_cable_title), stringResource(R.string.link_no_cable_detail), LinkStep.NoCable, header = LinkStatus.Offline to stringResource(R.string.link_no_cable_header))
        }
        is LinkState.DeviceDetected -> LinkView(Icons.Outlined.Computer, c.info, stringResource(R.string.link_host_found_title), state.name, LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_host_found_header))
        LinkState.RequestingPermission -> LinkView(Icons.Outlined.Usb, c.warning, stringResource(R.string.link_permission_title), stringResource(R.string.link_permission_detail), LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_permission_header))
        // Opening the accessory: the host is on the other end, but there is no link yet.
        LinkState.Connecting -> LinkView(Icons.Outlined.Usb, c.info, stringResource(R.string.link_opening_title), stringResource(R.string.link_opening_detail, host), LinkStep.Cable, busy = true, header = LinkStatus.Pending to stringResource(R.string.link_connecting_header, host))
        // The link is open; the keys are exchanged once the host starts a session (or starts a new one).
        LinkState.WaitingForHost -> LinkView(
            Icons.Outlined.Lock, c.info, stringResource(R.string.link_waiting_host_title, host),
            stringResource(R.string.link_waiting_host_detail), LinkStep.Handshake, busy = true,
            header = LinkStatus.Pending to stringResource(R.string.link_waiting_host_header),
        )
        LinkState.Transferring -> LinkView(Icons.Outlined.Sync, c.info, stringResource(R.string.link_working_title), stringResource(R.string.link_working_detail, host), LinkStep.Secured, busy = true, header = LinkStatus.Online to stringResource(R.string.link_connected_to, host))
        is LinkState.Receiving -> LinkView(
            Icons.Outlined.CloudDownload, c.info, stringResource(R.string.link_receiving_title),
            state.fileName, LinkStep.Secured,
            header = LinkStatus.Online to stringResource(R.string.link_connected_to, host),
        )
        is LinkState.Success -> LinkView(
            Icons.Outlined.CheckCircle, c.success, stringResource(R.string.link_connected_to, host),
            linkEventText(state.event), LinkStep.Secured,
            header = LinkStatus.Online to stringResource(R.string.link_connected_to, host),
        )
        is LinkState.Error -> LinkView(
            Icons.Outlined.ErrorOutline, c.danger, stringResource(R.string.link_failed), linkErrorText(state.reason),
            if (cable) LinkStep.Cable else LinkStep.NoCable, failed = true,
            header = LinkStatus.Error to stringResource(R.string.link_failed),
        )
    }
}

@Composable
private fun linkEventText(event: LinkEvent): String = when (event) {
    LinkEvent.Ready -> stringResource(R.string.link_ready_detail)
    is LinkEvent.Received -> stringResource(R.string.link_received, event.fileName)
    LinkEvent.HostCancelledTransfer -> stringResource(R.string.link_host_cancelled)
    LinkEvent.TransferCancelled -> stringResource(R.string.link_transfer_cancelled)
}

@Composable
private fun linkErrorText(reason: LinkError): String = when (reason) {
    LinkError.OpenFailed -> stringResource(R.string.link_error_open_failed)
    LinkError.PermissionDenied -> stringResource(R.string.link_error_permission_denied)
    is LinkError.Failed -> reason.detail.ifBlank { stringResource(R.string.link_error_unknown) }
}

// ---- Connection card -----------------------------------------------------------------------------
