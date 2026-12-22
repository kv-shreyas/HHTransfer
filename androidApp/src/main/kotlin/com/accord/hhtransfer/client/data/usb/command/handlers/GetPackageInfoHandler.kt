package com.accord.hhtransfer.client.data.usb.command.handlers

import com.example.secureqt.sdk.channel.SecureChannel
import com.example.secureqt.sdk.protocol.CommandPayloadParser
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.install.SilentPackageInstaller
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.PackageCommandCodec
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "GetPackageInfoHandler"

/** [AppCommandIds.CMD_GET_PACKAGE_INFO]: whether an app is installed, and its version. */
@Singleton
class GetPackageInfoHandler @Inject constructor(
    private val channel: SecureChannel,
    private val installer: SilentPackageInstaller,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_PACKAGE_INFO

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val packageName = CommandPayloadParser.readString(payload)
        val info = installer.packageInfo(packageName)
        usbLogger.i(TAG, "CMD_GET_PACKAGE_INFO $packageName: installed=${info.installed} ${info.versionName} (${info.versionCode})")
        channel.sendSecure(PackageCommandCodec.encodePackage(info))
        return true
    }
}
