package com.accord.hhtransfer.domain.model

/** Which GNSS antenna a handheld uses. In the device's order (its codec sends ordinals): only ever add at the end. */
enum class AntennaUsed { Unknown, Internal, External }
