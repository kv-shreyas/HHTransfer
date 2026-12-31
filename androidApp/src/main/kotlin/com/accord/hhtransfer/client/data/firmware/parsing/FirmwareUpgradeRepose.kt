// Ported verbatim from SmartNav_V3 data/modules/parsing/FirmwareUpgradeRepose.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.parsing

import android.util.Log
import com.accord.hhtransfer.client.data.firmware.util.ByteUtil
import com.accord.hhtransfer.client.data.firmware.model.FirmwareUpgradeResponse
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareUpgradeStep
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareResponseDecoder
import com.accord.hhtransfer.client.data.firmware.protocol.SwugConstants
import com.accord.hhtransfer.client.data.firmware.protocol.SwugFrameDecoder
import com.accord.hhtransfer.client.data.firmware.protocol.SwugMessageFactory
import com.accord.hhtransfer.client.data.firmware.protocol.SwugUtils
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirmwareResponseParser @Inject constructor() : FirmwareResponseDecoder {

    private val TAG = "FirmwareResponseParser"

    override fun decode(
        data: ByteArray,
        currentStep: FirmwareUpgradeStep
    ): FirmwareUpgradeResponse {

        Log.d(TAG, "Parsing response for step: $currentStep, Data: ${ByteUtil.byteArrayToHex(data)}")

        // An erased receiver reports its boot state as ASCII instead of a
        // framed D1 response. It can do so while file validation is still in
        // progress, so this transport-level indication must not be gated by
        // the current UI step.
        SwugFrameDecoder.findFactoryLoadIndicator(data)?.let { indicator ->
            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Erased-flash indicator detected: ${indicator.description}, step=$currentStep"
            )
            return FirmwareUpgradeResponse.FactoryLoadRequired(indicator.description)
        }

        return when (currentStep) {
            FirmwareUpgradeStep.REQUESTING_UPGRADE -> {
                parseSwugInitResponse(data)
            }
            FirmwareUpgradeStep.ENTERING_SWUG_MODE -> {
                parseSwugModeAckResponse(data)
            }
            FirmwareUpgradeStep.REQUESTING_CRC -> {
                parseCRCResponse(data)
            }
            FirmwareUpgradeStep.SENDING_CRC -> {
                parseCRCAckResponse(data)
            }
            FirmwareUpgradeStep.TRANSFERRING_DATA -> {
                parseDataTransferResponse(data)
            }
            else -> {
                Log.w(TAG, "Unexpected upgrade step for parsing: $currentStep")
                FirmwareUpgradeResponse.Unknown
            }
        }
    }

    private fun parseSwugInitResponse(data: ByteArray): FirmwareUpgradeResponse {
        return try {
            val swugInitCommand = SwugMessageFactory.generateSWUGModeInitOutputMessage()
            if (data.size >= 12 && swugInitCommand.size >= 4) {
                val response = data.copyOfRange(0, 12)
                val dataHeader = response.copyOf(4)
                val expectedHeader = swugInitCommand.copyOf(4)
                if (dataHeader.contentEquals(expectedHeader) && hasValidChecksum(response)) {
                    Log.d(TAG, "SWUG Init ACK detected")
                    return FirmwareUpgradeResponse.SwugInitAck
                }
            }
            FirmwareUpgradeResponse.Unknown
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing SWUG init response", e)
            FirmwareUpgradeResponse.Unknown
        }
    }

    private fun parseSwugModeAckResponse(data: ByteArray): FirmwareUpgradeResponse {
        return try {
            if (data.size < 10) {
                return FirmwareUpgradeResponse.Unknown
            }
            val response = data.copyOfRange(0, 10)
            if (!hasHeader(response, 0xD2) ||
                !hasValidChecksum(response)
            ) {
                return FirmwareUpgradeResponse.Unknown
            }

            val upgradeUart = response[4].toInt() and 0xFF
            Log.d(TAG, "SWUG Mode ACK detected, upgrade UART=$upgradeUart")
            FirmwareUpgradeResponse.SwugModeAck
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing SWUG mode ACK response", e)
            FirmwareUpgradeResponse.Unknown
        }
    }

    private fun parseCRCResponse(data: ByteArray): FirmwareUpgradeResponse {
        return try {
            if (data.size < SwugConstants.SWUG_CRC_RESPONSE_SIZE) {
                return FirmwareUpgradeResponse.Unknown
            }

            val crcInfoOutputHeader = SwugMessageFactory.generateCRCInfoRequestOutput()
            if (crcInfoOutputHeader.size >= 4 && data.size >= 4) {
                val dataHeader = data.sliceArray(0 until 4)
                val expectedHeader = crcInfoOutputHeader.copyOf(4)

                val frame = data.copyOfRange(0, SwugConstants.SWUG_CRC_RESPONSE_SIZE)
                if (dataHeader.contentEquals(expectedHeader) && hasValidChecksum(frame)) {
                    val crcBytes = data.sliceArray(12 until 16)
                    val sig1 = data.sliceArray(16 until 20)
                    val sig2 = data.sliceArray(20 until 24)
                    val binaryCrcs = (0 until 6).map { index ->
                        val start = 16 + index * 4
                        data.sliceArray(start until start + 4)
                    }
                    val firmwareVersion = data.sliceArray(48 until 51)
                    Log.d(TAG, "CRC Info detected: ${ByteUtil.byteArrayToHex(crcBytes)}")
                    return FirmwareUpgradeResponse.CRCInfo(
                        crcBytes = crcBytes,
                        navCrc = sig1,
                        sig1Crc = sig2,
                        sig2Crc = data.sliceArray(24 until 28),
                        binaryCrcs = binaryCrcs,
                        firmwareVersion = firmwareVersion
                    )
                }
            }
            FirmwareUpgradeResponse.Unknown
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing CRC response", e)
            FirmwareUpgradeResponse.Unknown
        }
    }

    private fun parseCRCAckResponse(data: ByteArray): FirmwareUpgradeResponse {
        return try {
            val crcAckMessage = SwugMessageFactory.generateCRCAck()
            if (data.contentEquals(crcAckMessage)) {
                Log.d(TAG, "CRC ACK detected")
                FirmwareUpgradeResponse.CRCAck
            } else {
                FirmwareUpgradeResponse.Unknown
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing CRC ACK response", e)
            FirmwareUpgradeResponse.Unknown
        }
    }

    private fun parseDataTransferResponse(data: ByteArray): FirmwareUpgradeResponse {
        return try {
            if (data.size < 10) {
                return FirmwareUpgradeResponse.Unknown
            }
            val response = data.copyOfRange(0, 10)
            if (response[4] != 0x01.toByte() || !hasValidChecksum(response)) {
                return FirmwareUpgradeResponse.Unknown
            }

            val responseType = response[3].toInt() and 0xFF
            if (responseType != 0xD3 && responseType != 0xD4) {
                return FirmwareUpgradeResponse.Unknown
            }

            val errorInformation =
                (response[6].toInt() and 0xFF) or
                        ((response[7].toInt() and 0xFF) shl 8)
            val acknowledgment = response[8].toInt() and 0xFF

            if (acknowledgment == 0x00 || errorInformation != 0) {
                Log.e(
                    TAG,
                    "Negative SWUG ${if (responseType == 0xD4) "final-packet D4" else "packet D3"} ACK, " +
                            "acknowledgment=0x${acknowledgment.toString(16)}, " +
                            "errorInformation=0x${
                                errorInformation.toString(16).padStart(4, '0')
                            }, " +
                            "errors=${decodePacketErrorInformation(errorInformation)}"
                )
                return FirmwareUpgradeResponse.NegativeAck
            }

            if (acknowledgment != 0xAC) {
                return FirmwareUpgradeResponse.Unknown
            }

            if (responseType == 0xD4) {
                Log.d(TAG, "Last Packet ACK detected")
                FirmwareUpgradeResponse.LastPacketAck
            } else {
                Log.d(TAG, "Positive ACK detected")
                FirmwareUpgradeResponse.PositiveAck
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing data transfer response", e)
            FirmwareUpgradeResponse.Unknown
        }
    }

    private fun decodePacketErrorInformation(errorInformation: Int): String {
        if (errorInformation == 0) return "none"

        val errorNames = listOf(
            "NAV Core 1 CRC failure",
            "NAV Core 0 CRC failure",
            "NAV flash checksum failure",
            "NAV flash header incorrect",
            "SIG1 Core 1 CRC failure",
            "SIG1 Core 0 CRC failure",
            "SIG1 flash checksum failure",
            "SIG1 flash header incorrect",
            "SIG2 Core 1 CRC failure",
            "SIG2 Core 0 CRC failure",
            "SIG2 flash checksum failure",
            "SIG2 flash header incorrect",
            "Flash size insufficient for upgrade"
        )
        val knownErrors = errorNames.mapIndexedNotNull { bit, name ->
            name.takeIf { errorInformation and (1 shl bit) != 0 }
        }
        val undocumentedBits = errorInformation and errorNames.indices.fold(0) { mask, bit ->
            mask or (1 shl bit)
        }.inv()

        return buildList {
            addAll(knownErrors)
            if (undocumentedBits != 0) {
                add("Undocumented error bits 0x${undocumentedBits.toString(16).padStart(4, '0')}")
            }
        }.joinToString()
    }

    private fun hasHeader(data: ByteArray, responseType: Int): Boolean =
        data.size >= 4 &&
                data[0] == 0x74.toByte() &&
                data[1] == 0x8B.toByte() &&
                data[2] == 0x02.toByte() &&
                (data[3].toInt() and 0xFF) == responseType

    private fun hasValidChecksum(data: ByteArray): Boolean {
        if (data.size < 3) return false
        val expected = SwugUtils.calculateChecksum(data.copyOfRange(2, data.size - 1))
        return data.last() == expected
    }
}
