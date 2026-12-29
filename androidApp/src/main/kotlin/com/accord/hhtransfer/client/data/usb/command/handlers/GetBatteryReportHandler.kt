package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.BatteryReportCommandCodec
import com.accord.hhtransfer.client.domain.usecase.GetBatteryReportUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "GetBatteryReportHandler"

/** [AppCommandIds.CMD_GET_BATTERY_REPORT]: the battery as SmartNav's Battery test shows it. */
@Singleton
class GetBatteryReportHandler @Inject constructor(
    private val channel: SecureChannel,
    private val getBatteryReport: GetBatteryReportUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_BATTERY_REPORT

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val report = getBatteryReport()
        usbLogger.i(
            TAG,
            "CMD_GET_BATTERY_REPORT: ${report.summary.levelPercent}% ${report.summary.status}, ${report.voltageMv} mV, " +
                "${report.currentMa} mA",
        )
        channel.sendSecure(BatteryReportCommandCodec.encode(report))
        return true
    }
}
