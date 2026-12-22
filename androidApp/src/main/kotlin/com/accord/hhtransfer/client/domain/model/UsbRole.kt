package com.accord.hhtransfer.client.domain.model

import com.accord.hhtransfer.client.domain.constants.Constants

sealed class UsbRole {
    // Android is strictly the Client/Responder - it receives and processes commands from the Desktop Host
    data class Client(val connectedHostName: String = Constants.Host.DEFAULT_NAME) : UsbRole()
}
