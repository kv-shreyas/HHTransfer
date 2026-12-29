package com.accord.hhtransfer.client.data.antenna

import com.accord.hhtransfer.client.domain.model.antenna.AntennaInfo
import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed
import com.accord.hhtransfer.client.domain.repo.AntennaInfoSource
import javax.inject.Inject
import javax.inject.Singleton

/** The antenna as SmartNav_V3's Battery test shows it, from the ROM's antenna service through [AntennaHelper]. */
@Singleton
class AndroidAntennaInfoSource @Inject constructor(
    private val helper: AntennaHelper,
) : AntennaInfoSource {

    override fun read(): AntennaInfo {
        val status = helper.getMonitorStatus()
        return AntennaInfo(
            antennaUsed = when (helper.getAntennaState()) {
                "internal" -> AntennaUsed.Internal
                "external" -> AntennaUsed.External
                else -> AntennaUsed.Unknown
            },
            internalShorted = status?.let(helper::isInternalShorted),
            externalShorted = status?.let(helper::isExternalShorted),
        )
    }
}
