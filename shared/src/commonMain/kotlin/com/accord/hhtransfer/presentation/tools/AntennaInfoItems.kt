package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.AntennaInfo

/**
 * SmartNav_V3's Antenna section for [info], as its Battery test writes it: the antenna's state name
 * ("internal", "external", "unknown"), then each short as "true" or "false".
 */
fun antennaInfoItems(info: AntennaInfo): List<InfoItem<AntennaInfoField>> = listOf(
    InfoItem(AntennaInfoField.AntennaUsed, info.antennaUsed.name.lowercase()),
    InfoItem(AntennaInfoField.InternalShort, info.internalShorted?.toString()),
    InfoItem(AntennaInfoField.ExternalShort, info.externalShorted?.toString()),
)
