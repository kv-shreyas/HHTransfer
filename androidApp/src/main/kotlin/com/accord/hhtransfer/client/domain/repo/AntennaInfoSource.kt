package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.antenna.AntennaInfo

/** This handheld's antenna, for the host's Battery report. */
interface AntennaInfoSource {
    fun read(): AntennaInfo
}
