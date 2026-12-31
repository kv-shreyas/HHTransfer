package com.accord.hhtransfer.client.domain.constants

object Constants {
    object App {
        const val NAME = "HHTransfer"
        const val PACKAGE_VERSION = "4.0.6"
    }

    /** The desktop host, as it names itself over USB. */
    object Host {
        /** Used when the host gives no name of its own. */
        const val DEFAULT_NAME = "Desktop Host"

        /** What an old test build of the host put in its accessory description; not a real name. */
        const val LEGACY_DEMO_DESCRIPTION = "Handshake Demo"
    }

    /** Paths on the device's shared storage, as the desktop host sends them. */
    object Storage {
        /** The legacy alias for shared storage that the desktop uses in remote paths. */
        const val SDCARD = "/sdcard"
        const val SDCARD_PREFIX = "$SDCARD/"

        /** The real mount point of shared storage for the primary user. */
        const val EXTERNAL_ROOT = "/storage/emulated/0"
        const val EXTERNAL_ROOT_PREFIX = "$EXTERNAL_ROOT/"

        const val ANDROID_DIR = "Android"
        const val DATA_DIR = "data"
        const val FILES_DIR = "files"
    }

    /** The SmartNav app this client serves, and where it keeps its files. */
    object SmartNav {
        const val PACKAGE = "com.example.smartnav_v3"
        const val DISPLAY_NAME = "SmartNav"

        /** SmartNav's exported `SmartNavStorageProvider`. */
        const val STORAGE_AUTHORITY = "$PACKAGE.storageprovider"

        /** SmartNav's root folder inside its app-specific `files` folder. */
        const val ROOT_DIR = "SmartNavV3"

        /** SmartNav's app-specific folder, relative to shared storage. */
        const val APP_DATA_RELATIVE = "${Storage.ANDROID_DIR}/${Storage.DATA_DIR}/$PACKAGE"

        /** The folder SmartNav's updater reads APKs from, relative to shared storage. */
        const val UPDATE_APP_DIR = "updateApp"

        /** URI scheme the desktop may use for SmartNav storage paths. */
        const val URI_SCHEME_PREFIX = "smartnav://"
    }

    /** Where a self-update APK for this app is looked for: [INBOX_DIR] first, then [DIR]. */
    object SelfUpdate {
        /** In this app's own external files folder: where the desktop's Push package puts it (its AppUpdateTarget.INBOX). */
        const val INBOX_DIR = "HHTransfer"

        /** On shared storage, where an APK may also be copied by hand. */
        const val DIR = "updateUsbApp"

        /**
         * Looked for in this order in each folder before falling back to any APK in it. The first is the
         * name the desktop's Push package gives it (its AppUpdateTarget.HHTRANSFER_APK_NAME).
         */
        val APK_CANDIDATES = listOf("hhtransfer_update.apk", "usb_update_app.apk", "usb_desktop_update.apk")
    }

    object FileExtensions {
        const val APK_SUFFIX = ".apk"
        const val ZIP_SUFFIX = ".zip"
    }
}
