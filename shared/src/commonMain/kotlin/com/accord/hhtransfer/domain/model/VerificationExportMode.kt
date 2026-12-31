package com.accord.hhtransfer.domain.model

/** Where an export of verification results goes. */
enum class VerificationExportMode {
    /** Into the running file: a device already in it (by serial number) has its row replaced, a new one is added. */
    AddToRunningFile,

    /** A file of its own, with only these results. */
    NewFile,
}
