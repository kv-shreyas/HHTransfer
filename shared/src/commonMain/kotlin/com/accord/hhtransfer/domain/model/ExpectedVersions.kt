package com.accord.hhtransfer.domain.model

/** The versions every device should have. A blank one isn't checked. */
data class ExpectedVersions(
    val os: String = "",
    val smartNav: String = "",
    val firmware: String = "",
) {
    fun of(field: VersionField): String = when (field) {
        VersionField.Os -> os
        VersionField.SmartNav -> smartNav
        VersionField.Firmware -> firmware
    }

    fun with(field: VersionField, value: String): ExpectedVersions = when (field) {
        VersionField.Os -> copy(os = value)
        VersionField.SmartNav -> copy(smartNav = value)
        VersionField.Firmware -> copy(firmware = value)
    }

    /** The versions given, in [VersionField]'s order. */
    val checked: List<VersionField> get() = VersionField.entries.filter { of(it).isNotBlank() }

    val isEmpty: Boolean get() = checked.isEmpty()
}
