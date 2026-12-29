package com.accord.hhtransfer.presentation.transfer

/**
 * What the Transfers screen shows: transfers that pass [filter], on [deviceId] (every device when
 * null), whose path or device name contains [text].
 */
data class TransferQuery(
    val filter: TransferFilter = TransferFilter.All,
    val deviceId: String? = null,
    val text: String = "",
) {
    fun accepts(item: TransferItem, deviceName: String): Boolean {
        val words = text.trim()
        return filter.accepts(item.status) &&
            (deviceId == null || item.deviceId == deviceId) &&
            (words.isEmpty() || item.request.shownPath.contains(words, ignoreCase = true) || deviceName.contains(words, ignoreCase = true))
    }
}

/**
 * The devices with a transfer that [query] accepts, each with those transfers: still to run first,
 * in queue order, then the finished ones, newest first.
 */
fun List<DeviceTransferActivity>.matching(query: TransferQuery): List<TransferGroup> = mapNotNull { activity ->
    val rows = activity.items.filter { query.accepts(it, activity.deviceName) }
    if (rows.isEmpty()) null else TransferGroup(activity, rows.filterNot { it.status.isFinished } + rows.filter { it.status.isFinished }.asReversed())
}
