package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.bist.BistResult
import java.io.ByteArrayOutputStream

/**
 * The reply to [AppCommandIds.CMD_RUN_BIST]: `[1: version][1: count]`, then for each check in SmartNav's
 * order `[1: check (BistCheck ordinal)][1: outcome (BistOutcome ordinal)][2: detail length][detail, UTF-8]`,
 * an empty detail meaning none. Fields are only ever added at the end, behind a higher [VERSION].
 */
object BistCommandCodec {

    const val VERSION: Byte = 1

    fun encode(results: List<BistResult>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(VERSION.toInt())
        out.write(results.size)
        results.forEach { result ->
            val detail = result.detail.orEmpty().toByteArray(Charsets.UTF_8).take(MAX_DETAIL_BYTES).toByteArray()
            out.write(result.check.ordinal)
            out.write(result.outcome.ordinal)
            out.write(detail.size shr 8)
            out.write(detail.size and 0xFF)
            out.write(detail)
        }
        return out.toByteArray()
    }

    private const val MAX_DETAIL_BYTES = 0xFFFF
}
