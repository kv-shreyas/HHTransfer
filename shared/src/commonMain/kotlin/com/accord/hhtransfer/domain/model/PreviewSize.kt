package com.accord.hhtransfer.domain.model

/** How big a picture of a file to make: [maxPixels] on its longer side. */
enum class PreviewSize(val maxPixels: Int) {
    /** For the list and the grid. */
    Thumbnail(320),

    /** For looking at one picture on its own. */
    Large(1600),
}
