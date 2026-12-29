package com.accord.hhtransfer.domain.model

/** Where the screenshots taken in SmartNav are kept on a device: the screenshots folder in its own folder. */
object ScreenshotFolders {
    const val DIR_NAME = "screenshots"
    const val PATH = "${SmartNavLayout.APP_ROOT}/$DIR_NAME"
}
