package com.accord.hhtransfer.presentation.transfer

/** One device on the Transfers screen: its whole share of the queue, and the [rows] shown of it. */
data class TransferGroup(val activity: DeviceTransferActivity, val rows: List<TransferItem>)
