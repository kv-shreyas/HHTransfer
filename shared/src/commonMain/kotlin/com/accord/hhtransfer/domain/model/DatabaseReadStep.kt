package com.accord.hhtransfer.domain.model

/** A step of comparing the staged database with a device's, which can stop it. */
enum class DatabaseReadStep {
    /** Reading the staged database, on this computer. */
    ReadStaged,

    /** Copying the device's database to this computer. */
    FetchDevice,

    /** Reading the copy of the device's database. */
    ReadDevice,
}
