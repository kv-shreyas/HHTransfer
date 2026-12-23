package com.accord.hhtransfer.ui.smartnav.overview

import androidx.compose.runtime.Composable
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_in_progress
import com.accord.hhtransfer.resources.transfer_status_queued
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun statusText(status: TransferStatus): String = when (status) {
    TransferStatus.Queued -> stringResource(Res.string.transfer_status_queued)
    is TransferStatus.Running -> stringResource(Res.string.transfer_status_in_progress)
    is TransferStatus.Completed -> stringResource(Res.string.common_done)
    is TransferStatus.Failed -> stringResource(Res.string.common_failed)
    TransferStatus.Cancelled -> stringResource(Res.string.transfer_status_cancelled)
}
