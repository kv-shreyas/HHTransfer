package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.AntennaUsed
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.AntennaInfoRepository

/**
 * The HHTransfer app's `0x1C` antenna command (its AppCommandIds and AntennaInfoCommandCodec): no
 * request payload; reply `[1: version][1: antennaUsed][1: internalShorted][1: externalShorted]`, a
 * short being 0 no, 1 yes, 2 unknown.
 */
class SdkAntennaInfoRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : AntennaInfoRepository {

    override suspend fun antennaInfo(deviceId: String): Result<AntennaInfo> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_GET_ANTENNA_INFO, "0x1C GET_ANTENNA_INFO", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForAntenna, ::decode,
        )
    }

    internal fun decode(bytes: ByteArray): AntennaInfo {
        require(bytes.size >= 4) { "Expected 4 bytes, got ${bytes.size}" }
        // bytes[0] is the version: every version so far starts the same way.
        return AntennaInfo(
            antennaUsed = AntennaUsed.entries.getOrElse(bytes[1].toInt()) { AntennaUsed.Unknown },
            internalShorted = flag(bytes[2]),
            externalShorted = flag(bytes[3]),
        )
    }

    private fun flag(value: Byte): Boolean? = when (value.toInt()) {
        0 -> false
        1 -> true
        else -> null
    }

    private companion object {
        const val TAG = "SdkAntennaInfo"
        const val CMD_GET_ANTENNA_INFO: Byte = 0x1C

        /** Reading the antenna is quick; a transfer app that doesn't know the command never answers. */
        const val TIMEOUT_MS = 8_000L
    }
}
