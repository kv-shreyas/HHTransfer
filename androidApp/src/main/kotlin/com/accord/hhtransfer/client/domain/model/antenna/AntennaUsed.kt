package com.accord.hhtransfer.client.domain.model.antenna

/** Which GNSS antenna the handheld uses. In the host's order (the codec sends ordinals): only ever add at the end. */
enum class AntennaUsed { Unknown, Internal, External }
