package com.accord.hhtransfer.domain.model

/** What is wrong with a staged file on a device. */
enum class StagedFileIssue {
    /** Not in its folder there. */
    Missing,

    /** There, but empty (or the staged one is): an empty file never passes. */
    Empty,

    /** There at another size than the staged one. */
    SizeDiffers,
}
