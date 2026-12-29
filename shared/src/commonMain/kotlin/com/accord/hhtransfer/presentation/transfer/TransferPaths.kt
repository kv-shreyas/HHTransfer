package com.accord.hhtransfer.presentation.transfer

import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.TransferRequest

/**
 * Where on the device a transfer goes to or comes from, as the Transfers screen names it: inside
 * SmartNav's folder or /sdcard it is relative to that ("maps/raster/Delhi.mbtiles"), elsewhere the
 * whole path.
 */
val TransferRequest.shownPath: String
    get() = when (this) {
        is TransferRequest.SendFile -> onDevice(remoteDirectory, fileName)
        is TransferRequest.SendDirectory -> onDevice(remoteDirectory, directoryName)
        is TransferRequest.FetchFile -> onDevice(remotePath.substringBeforeLast('/', ""), fileName)
        is TransferRequest.FetchDirectory -> onDevice(remotePath.substringBeforeLast('/', ""), directoryName)
    }

private fun onDevice(directory: String, name: String): String {
    val folder = directory.trimEnd('/')
    val relative = when {
        folder == SmartNavLayout.APP_ROOT || folder.startsWith(SmartNavLayout.APP_ROOT + "/") -> folder.removePrefix(SmartNavLayout.APP_ROOT)
        folder == SmartNavLayout.SDCARD_ROOT || folder.startsWith(SmartNavLayout.SDCARD_ROOT + "/") -> folder.removePrefix(SmartNavLayout.SDCARD_ROOT)
        else -> return if (folder.isEmpty()) name else "$folder/$name"
    }.trim('/')
    return if (relative.isEmpty()) name else "$relative/$name"
}
