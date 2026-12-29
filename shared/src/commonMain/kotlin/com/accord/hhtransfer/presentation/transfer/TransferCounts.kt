package com.accord.hhtransfer.presentation.transfer

/** How many transfers there are of each kind, for the Transfers screen's filter and totals. */
data class TransferCounts(
    val all: Int,
    val active: Int,
    val finished: Int,
    val sending: Int,
    val queued: Int,
    val completed: Int,
    val failed: Int,
) {
    fun of(filter: TransferFilter): Int = when (filter) {
        TransferFilter.All -> all
        TransferFilter.Active -> active
        TransferFilter.Finished -> finished
    }

    companion object {
        fun of(items: List<TransferItem>) = TransferCounts(
            all = items.size,
            active = items.count { !it.status.isFinished },
            finished = items.count { it.status.isFinished },
            sending = items.count { it.status is TransferStatus.Running },
            queued = items.count { it.status == TransferStatus.Queued },
            completed = items.count { it.status is TransferStatus.Completed },
            failed = items.count { it.status is TransferStatus.Failed },
        )
    }
}
