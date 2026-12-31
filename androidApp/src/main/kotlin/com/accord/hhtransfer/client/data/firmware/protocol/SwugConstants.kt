// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/SwugConstants.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol


object SwugConstants {
    const val DIAGNOSTIC_TAG = "FirmwareUpgradeDiag"

    // SWUG_REQUEST
    val SWUG_REQUEST_HEADER: ByteArray = byteArrayOf(0x74.toByte(), 0x8B.toByte(), 0x02.toByte(), 0xC0.toByte())
    val SWUG_REQUEST_RESERVED: ByteArray = byteArrayOf(0x0, 0x0, 0x0, 0x0, 0x0)

    // SWUG_MODE_INPUT
    val SWUG_INPUT_HEADER: ByteArray = byteArrayOf(0x74.toByte(), 0x8B.toByte(), 0x02.toByte(), 0xC1.toByte())

    // Enable SWUG Mode
    const val ENABLE_SWUG_MODE: Byte = 0x01
    const val DEFAULT_UART_BAUD_RATE: Byte = 0x00  // Keep fixed receiver baud at 115200
    const val INCREASED_UART_BAUD_RATE: Byte = 0x01
    const val DEFAULT_PACKET_SIZE_SELECTOR: Int = 0x00 // 1024-byte packet

    // SWUG_ACK
    // Message Header
    val SWUG_ACK_HEADER: ByteArray = byteArrayOf(0x74.toByte(), 0x8B.toByte(), 0x02, 0xD2.toByte())
    val SWUG_ACK_RESERVED: ByteArray = byteArrayOf(0x0, 0x0, 0x0, 0x0, 0x0)

    // SWUG_PACKET_DATA
    const val PACKET_HEADER_1: Byte = 0x74
    const val PACKET_HEADER_2: Byte = 0x8B.toByte()
    const val PACKET_HEADER_3: Byte = 0x02
    const val PACKET_HEADER_4: Byte = 0xC3.toByte()
    const val PACKET_HEADER_5: Byte = 0xC4.toByte()
    const val PACKET_INFO_SIZE: Int = 3 // Packet Info
    const val MAX_CHUNK_SIZE: Int = 1015    // Maximum Upgrade Data Chunk Size
    const val SWUG_PACKET_DATA_RESERVED: Byte = 0x0

    // SWUG_ACK_RESPONSE
    val PACKET_ACK_HEADER: ByteArray = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xD3.toByte())
    val PACKET_LAST_ACK_HEADER: ByteArray = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xD4.toByte())
    const val PACKET_ACK_Validity: Byte = 0x01
    val PACKET_ACK_RESERVED: ByteArray = byteArrayOf(0x00, 0x00, 0x00 )
    const val PACKET_ACK_POSITIVE: Byte = 0xAC.toByte()
    const val PACKET_ACK_NEGATIVE: Byte = 0x00.toByte()
    val SWUG_INIT_RESPONSE_HEADER: ByteArray = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xD1.toByte())
    val SWUG_CHECKSUM_INPUT_HEADER: ByteArray = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xC5.toByte())
    val SWUG_CHECKSUM_INPUT_RESEVERED: ByteArray = byteArrayOf(0x00, 0x00 , 0x00 ,0x00 , 0x00)

    val SWUG_REQUEST_OUTPUT :ByteArray = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xD5.toByte())
    const val SWUG_CRC_RESPONSE_SIZE: Int = 52

    val CHECKSUM_INFO_HEADER = byteArrayOf(0x74, 0x8B.toByte(), 0x02, 0xC2.toByte())
    val CHECKSUM_RESERVED = byteArrayOf(0x00 ,0x00 , 0x00)

    val SIG_1_CHECKSUM = byteArrayOf(0x00, 0x00, 0x00, 0x00)
    val SIG_2_CHECKSUM = byteArrayOf(0x00, 0x00, 0x00, 0x00)

    //Timeout
    const val ACK_TIMEOUT_MILLIS = 2000L

    // Process States
    const val PROCESS_STATE_DEFAULT = 0
    const val PROCESS_STATE_REQUEST = 1
    const val PROCESS_STATE_ENTER_SWUG = 2
    const val PROCESS_STATE_SEND_CRC = 3
    const val PROCESS_STATE_REQUEST_CRC = 4

    const val PROCESS_STATE_DATA_TRANSFER = 5
    const val PROCESS_STATE_TRANSFER_COMPLETE = 6
    const val PROCESS_STATE_TIMEOUT =-1
    const val PROCESS_STATE_NEGATIVE_ACK=-2


    const val  CHUNK_SIZE = 1015
    const val BOOT_MODE_PACKET_PADDING: Byte = 0x00
    const val  timeoutMillis = 5000L

    const val HEADER_INFO_SIZE = 4 // Header  info size in byte
    const val APPLICATION_ONLY_INFO: Byte = 0x01
    const val BIN1_INFO = 16 // Header  info size in byte
    const val BIN2_INFO = 16 // Header  info size in byte

    // ROM factory loader (unframed UART0 records)
    const val FACTORY_LOAD_PACKET_SIZE = 250
}
