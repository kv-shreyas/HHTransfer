package com.accord.hhtransfer.client.data.firmware.util

/** SmartNav_V3 app/utils/ByteUtil.byteArrayToHex, the one helper the ported firmware code logs with. */
object ByteUtil {
    fun byteArrayToHex(num1: ByteArray): String {
        val res = StringBuilder()
        for (num in num1) {
            val hexDigits = CharArray(2)
            hexDigits[0] = Character.forDigit((num.toInt() shr 4) and 0xF, 16)
            hexDigits[1] = Character.forDigit(num.toInt() and 0xF, 16)
            res.append(String(hexDigits)).append(",")
        }
        return res.toString()
    }
}
