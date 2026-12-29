package com.accord.hhtransfer.client.data.receiver

import com.accord.hhtransfer.client.domain.model.bist.ReceiverBands

/**
 * Pieces the receiver's blocks into NMEA sentences and notes which bands sent a valid one, as SmartNav_V3's
 * L1 and L5 parsers set its receiver status: L1 on RMC, GGA, GSA or GSV; L5 on $ANCIV (SPS) and $ANMIL (RS).
 * A sentence counts only with a good checksum. Blocks may split a sentence: the rest waits for the next.
 */
class ReceiverSentences {

    private val pending = StringBuilder()

    var bands = ReceiverBands()
        private set

    /** Adds a block the receiver sent, and says which bands have been heard so far. */
    @Synchronized
    fun add(block: ByteArray): ReceiverBands {
        pending.append(String(block, Charsets.US_ASCII))
        var end = pending.indexOf("\n")
        while (end >= 0) {
            see(pending.substring(0, end).trim())
            pending.delete(0, end + 1)
            end = pending.indexOf("\n")
        }
        // Binary frames have no line ends: don't keep them forever.
        if (pending.length > MAX_PENDING) pending.setLength(0)
        return bands
    }

    private fun see(sentence: String) {
        if (!hasValidChecksum(sentence)) return
        bands = when {
            sentence.startsWith(SPS_HEADER) -> bands.copy(l5Sps = true)
            sentence.startsWith(RS_HEADER) -> bands.copy(l5Rs = true)
            sentence.length >= 6 && sentence.substring(3, 6) in L1_SENTENCES -> bands.copy(l1 = true)
            else -> bands
        }
    }

    /** `$…*HH`, HH being the XOR of every character between `$` and `*`. */
    private fun hasValidChecksum(sentence: String): Boolean {
        val star = sentence.lastIndexOf('*')
        if (!sentence.startsWith("$") || star < 1 || star + 3 > sentence.length) return false
        val expected = sentence.substring(star + 1, star + 3).toIntOrNull(16) ?: return false
        var sum = 0
        for (i in 1 until star) sum = sum xor sentence[i].code
        return sum == expected
    }

    private companion object {
        const val SPS_HEADER = "\$ANCIV"
        const val RS_HEADER = "\$ANMIL"
        val L1_SENTENCES = setOf("RMC", "GGA", "GSA", "GSV")
        const val MAX_PENDING = 4_096
    }
}
