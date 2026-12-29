package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.BistCheck
import com.accord.hhtransfer.domain.model.BistOutcome
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.BistResult
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.BistRepository

/**
 * The HHTransfer app's `0x20` built-in self-test command (its AppCommandIds and BistCommandCodec): no
 * request payload; reply `[1: version][1: count]`, then per check `[1: check][1: outcome][2: detail
 * length][detail, UTF-8]`. A check or outcome this computer doesn't know yet is left out or unknown.
 */
class SdkBistRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : BistRepository {

    override suspend fun runBist(deviceId: String): Result<BistReport> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_RUN_BIST, "0x20 RUN_BIST", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForBist, ::decode,
        )
    }

    internal fun decode(bytes: ByteArray): BistReport {
        require(bytes.size >= 2) { "Expected at least 2 bytes, got ${bytes.size}" }
        // bytes[0] is the version: every version so far starts the same way.
        val count = bytes[1].toInt() and 0xFF
        var at = 2
        val results = buildList {
            repeat(count) {
                require(bytes.size >= at + 4) { "Check ${it + 1} of $count is cut short" }
                val check = BistCheck.entries.getOrNull(bytes[at].toInt() and 0xFF)
                val outcome = BistOutcome.entries.getOrElse(bytes[at + 1].toInt() and 0xFF) { BistOutcome.Unknown }
                val length = ((bytes[at + 2].toInt() and 0xFF) shl 8) or (bytes[at + 3].toInt() and 0xFF)
                at += 4
                require(bytes.size >= at + length) { "Check ${it + 1} of $count is cut short" }
                val detail = bytes.decodeToString(at, at + length).ifEmpty { null }
                at += length
                if (check != null) add(BistResult(check, outcome, detail))
            }
        }
        return BistReport(results)
    }

    private companion object {
        const val TAG = "SdkBist"
        const val CMD_RUN_BIST: Byte = 0x20

        /** The device listens to its GNSS receiver for up to about 10 s; a transfer app that doesn't know the command never answers. */
        const val TIMEOUT_MS = 20_000L
    }
}
