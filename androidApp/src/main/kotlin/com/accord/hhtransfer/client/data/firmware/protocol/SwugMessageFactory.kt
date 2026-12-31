// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/SwugMessageFactory.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol

import android.util.Log
import com.accord.hhtransfer.client.data.firmware.util.ByteUtil
import com.accord.hhtransfer.client.data.firmware.protocol.SwugUtils.Companion.calculateChecksum

object SwugMessageFactory {

    private val tag: String =  "Ksat_swug" + SwugMessageFactory::class.java.simpleName
    // Function to get SWUG Request Input Message
    fun generateSwugRequest(): ByteArray {
        val swugRequestInputMessage = ByteArray(SwugConstants.SWUG_REQUEST_HEADER.size + SwugConstants.SWUG_REQUEST_RESERVED.size + 1)
        System.arraycopy(SwugConstants.SWUG_REQUEST_HEADER, 0, swugRequestInputMessage, 0, SwugConstants.SWUG_REQUEST_HEADER.size)
        System.arraycopy(SwugConstants.SWUG_REQUEST_RESERVED, 0, swugRequestInputMessage, SwugConstants.SWUG_REQUEST_HEADER.size, SwugConstants.SWUG_REQUEST_RESERVED.size)
        swugRequestInputMessage[SwugConstants.SWUG_REQUEST_HEADER.size + SwugConstants.SWUG_REQUEST_RESERVED.size] = calculateChecksum(
            swugRequestInputMessage.copyOfRange(2, swugRequestInputMessage.size)
        )
        Log.d(tag, "generateSwugRequest " + ByteUtil.byteArrayToHex(swugRequestInputMessage) )
        return swugRequestInputMessage
    }


    fun generateSwugModeInputCommand(
        enterUpdateMode: Boolean,
        firmwareMajorVersion: Byte,
        firmwareMinorVersion: Byte,
        firmwareMinorSubVersion: Byte
    ): ByteArray {
        val commandSize = 10
        val swugModeInputCommand = ByteArray(commandSize)
        System.arraycopy(SwugConstants.SWUG_INPUT_HEADER, 0, swugModeInputCommand, 0, SwugConstants.SWUG_INPUT_HEADER.size)
        swugModeInputCommand[SwugConstants.SWUG_INPUT_HEADER.size] = if (enterUpdateMode) SwugConstants.ENABLE_SWUG_MODE else 0x0
        // Baud update remains disabled so the receiver stays at its fixed 115200 baud.
        swugModeInputCommand[SwugConstants.SWUG_INPUT_HEADER.size + 1] =
            SwugConstants.DEFAULT_UART_BAUD_RATE
        swugModeInputCommand[6] = firmwareMajorVersion
        swugModeInputCommand[7] = firmwareMinorVersion
        swugModeInputCommand[8] =
            (((firmwareMinorSubVersion.toInt() and 0x3F) shl 2) or
                    SwugConstants.DEFAULT_PACKET_SIZE_SELECTOR).toByte()
        swugModeInputCommand[commandSize - 1] =
            calculateChecksum(swugModeInputCommand.copyOfRange(2, commandSize - 1))
        Log.d(tag, "Upgrade Command: generateSwugModeInputCommand ${ByteUtil.byteArrayToHex(swugModeInputCommand)}")
        return swugModeInputCommand
    }

    fun generateSwugModeAckOutput(): ByteArray {
        val swugModeAckOutputMessage = ByteArray(SwugConstants.SWUG_ACK_HEADER.size + SwugConstants.SWUG_ACK_RESERVED.size + 1)
        System.arraycopy(SwugConstants.SWUG_ACK_HEADER, 0, swugModeAckOutputMessage, 0, SwugConstants.SWUG_ACK_HEADER.size)
        System.arraycopy(SwugConstants.SWUG_ACK_RESERVED, 0, swugModeAckOutputMessage, SwugConstants.SWUG_ACK_HEADER.size, SwugConstants.SWUG_ACK_RESERVED.size)
        if (swugModeAckOutputMessage.size > SwugConstants.SWUG_ACK_HEADER.size + SwugConstants.SWUG_ACK_RESERVED.size) {
            swugModeAckOutputMessage[SwugConstants.SWUG_ACK_HEADER.size + SwugConstants.SWUG_ACK_RESERVED.size] = calculateChecksum(
                swugModeAckOutputMessage.copyOfRange(2, swugModeAckOutputMessage.size))
        }
        Log.d(tag, "generateSwugModeAckOutput ${ByteUtil.byteArrayToHex(swugModeAckOutputMessage)}")
        return swugModeAckOutputMessage
    }

    fun generateUpgradeDataPacket(packetNumber: Int, totalPackets: Int, upgradeData: ByteArray): ByteArray {

        val packetSize = 4 + SwugConstants.PACKET_INFO_SIZE + upgradeData.size + 2 // Headers 1 to 4, PACKET_INFO_SIZE, upgradeData, Reserved, Checksum

        val upgradeDataPacket = ByteArray(packetSize)

        //headers
        upgradeDataPacket[0] = SwugConstants.PACKET_HEADER_1
        upgradeDataPacket[1] = SwugConstants.PACKET_HEADER_2
        upgradeDataPacket[2] = SwugConstants.PACKET_HEADER_3
        upgradeDataPacket[3] = if (packetNumber == totalPackets - 1) SwugConstants.PACKET_HEADER_5 else SwugConstants.PACKET_HEADER_4

        //  packet info
        upgradeDataPacket[4] = (packetNumber and 0xFF).toByte()  // LSB
        upgradeDataPacket[5] = ((packetNumber shr 8) and 0xFF).toByte()  // Middle Byte
        upgradeDataPacket[6] = ((packetNumber shr 16) and 0xFF).toByte() // MSB

        //  upgrade data
        System.arraycopy(
            upgradeData,
            0,
            upgradeDataPacket,
            4 + SwugConstants.PACKET_INFO_SIZE,
            upgradeData.size
        )

        // reserved byte
        upgradeDataPacket[upgradeDataPacket.size - 2] = SwugConstants.SWUG_PACKET_DATA_RESERVED

        // checksum
        upgradeDataPacket[upgradeDataPacket.size - 1] = calculateChecksum(
        upgradeDataPacket.copyOfRange(2, packetSize - 1)
        )


        Log.d(tag, "generateUpgradeDataPacket ${ByteUtil.byteArrayToHex(upgradeDataPacket)}")
        Log.d(tag, "generateUpgradeDataPacket size ${upgradeDataPacket.size}")

        return upgradeDataPacket
    }



    fun generateSWUGModeInitOutputMessage() : ByteArray{
        return SwugConstants.SWUG_INIT_RESPONSE_HEADER
    }

    fun generateCRCRequestInputCommand(): ByteArray {
        val commandSize = SwugConstants.SWUG_CHECKSUM_INPUT_HEADER.size + SwugConstants.SWUG_CHECKSUM_INPUT_RESEVERED.size + 1 // Header size, Reserved size, Checksum size
        val crcInputCommand = ByteArray(commandSize)

        // Set Header
        System.arraycopy(SwugConstants.SWUG_CHECKSUM_INPUT_HEADER, 0, crcInputCommand, 0, SwugConstants.SWUG_CHECKSUM_INPUT_HEADER.size)

        // Set Reserved bytes
        System.arraycopy(SwugConstants.SWUG_CHECKSUM_INPUT_RESEVERED, 0, crcInputCommand, SwugConstants.SWUG_CHECKSUM_INPUT_HEADER.size, SwugConstants.SWUG_CHECKSUM_INPUT_RESEVERED.size)

        // Calculate and set checksum
        val fullChecksum = calculateChecksum(crcInputCommand.copyOfRange(2, commandSize - 1))
        crcInputCommand[commandSize - 1] = fullChecksum

        Log.d(tag, "generateCRCInputCommand ${ByteUtil.byteArrayToHex(crcInputCommand)}")

        return crcInputCommand
    }



    fun generateCheckSumInputMessage(binaryFileChecksum: ByteArray): ByteArray {
        val message = ByteArray(20)
        System.arraycopy(SwugConstants.SWUG_CHECKSUM_INPUT_HEADER, 0, message, 0, SwugConstants.SWUG_CHECKSUM_INPUT_HEADER.size)
        System.arraycopy(binaryFileChecksum, 0, message, 4, binaryFileChecksum.size)
        for (i in 8 until 16) {
            message[i] = 0x00.toByte()
        }
        System.arraycopy(SwugConstants.SWUG_CHECKSUM_INPUT_RESEVERED, 0, message, 16, SwugConstants.SWUG_CHECKSUM_INPUT_RESEVERED.size)
        val fullChecksum = calculateChecksum(message.copyOfRange(0, message.size - 1))
        message[message.size - 1] = fullChecksum
        return message
    }





    // Function to check if the received message is a SWUG acknowledgment
    fun generatePositiveAck(): ByteArray {
        val checksum = calculateChecksum(SwugConstants.PACKET_ACK_HEADER.sliceArray(2 until SwugConstants.PACKET_ACK_HEADER.size) + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE)
        Log.d(tag, "generatePositiveAck ${ByteUtil.byteArrayToHex(SwugConstants.PACKET_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE + checksum)}")
        return SwugConstants.PACKET_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE + checksum
    }

    fun generateNegativeAck(): ByteArray {
        val checksum = calculateChecksum(SwugConstants.PACKET_ACK_HEADER.sliceArray(2 until SwugConstants.PACKET_ACK_HEADER.size) + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_NEGATIVE)
        Log.d(tag, "generateNegativeAck ${ByteUtil.byteArrayToHex(SwugConstants.PACKET_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_NEGATIVE + checksum)}")
        return SwugConstants.PACKET_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_NEGATIVE + checksum
    }

    fun generateLastPacketAck(): ByteArray {
        val checksum = calculateChecksum(SwugConstants.PACKET_LAST_ACK_HEADER.sliceArray(2 until SwugConstants.PACKET_LAST_ACK_HEADER.size) + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE)
        Log.d(tag, "generateLastPacketAck ${ByteUtil.byteArrayToHex( SwugConstants.PACKET_LAST_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE + checksum)}")
        return SwugConstants.PACKET_LAST_ACK_HEADER + SwugConstants.PACKET_ACK_Validity + SwugConstants.PACKET_ACK_RESERVED + SwugConstants.PACKET_ACK_POSITIVE + checksum
    }

    fun generateCRCInfoRequestOutput():ByteArray {
        return SwugConstants.SWUG_REQUEST_OUTPUT
    }

    fun generateCRCInfoInput(
        navBinaryChecksum: ByteArray,
        sig1BinaryChecksum: ByteArray = SwugConstants.SIG_1_CHECKSUM,
        sig2BinaryChecksum: ByteArray = SwugConstants.SIG_2_CHECKSUM
    ): ByteArray {
        // Message header
        val messageHeader = SwugConstants.CHECKSUM_INFO_HEADER

        // Fill SIG1 and SIG2 with zeros
        require(navBinaryChecksum.size == 4 && sig1BinaryChecksum.size == 4 && sig2BinaryChecksum.size == 4) {
            "SWUG C2 checksums must be four bytes each"
        }
        val sig1Checksum = sig1BinaryChecksum
        val sig2Checksum = sig2BinaryChecksum

        // Fill the reserved bytes with zeros
        val checksumReserved = SwugConstants.CHECKSUM_RESERVED

        // Construct the final message
        val finalMessage = ByteArray(messageHeader.size + navBinaryChecksum.size + sig1Checksum.size + sig2Checksum.size + checksumReserved.size + 1) // Add 1 for the checksum byte

        // Copy the header
        System.arraycopy(messageHeader, 0, finalMessage, 0, messageHeader.size)

        // Copy the NAV binary checksum
        System.arraycopy(navBinaryChecksum, 0, finalMessage, messageHeader.size, navBinaryChecksum.size)

        // Copy SIG1 and SIG2 with zeros
        System.arraycopy(sig1Checksum, 0, finalMessage, messageHeader.size + navBinaryChecksum.size, sig1Checksum.size)
        System.arraycopy(sig2Checksum, 0, finalMessage, messageHeader.size + navBinaryChecksum.size + sig1Checksum.size, sig2Checksum.size)

        // Copy the reserved bytes
        System.arraycopy(checksumReserved, 0, finalMessage, messageHeader.size + navBinaryChecksum.size + sig1Checksum.size + sig2Checksum.size, checksumReserved.size)

        // Calculate and set the checksum
        val checksum = calculateChecksum(finalMessage.copyOfRange(2, finalMessage.size))
        finalMessage[finalMessage.size - 1] = checksum

        Log.d(tag, "generateCRCInfoInput ${ByteUtil.byteArrayToHex(finalMessage)}")

        return finalMessage
    }
    fun generateCRCAck(): ByteArray{
        return byteArrayOf(0)
    }


}
