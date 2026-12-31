package com.accord.hhtransfer.client.data.update

import android.content.Context
import android.os.Environment
import com.accord.hhtransfer.client.domain.constants.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Where update files for this app wait on the device: the one place that knows these folders. */
@Singleton
class SelfUpdateFolders @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    /**
     * This app's own update inbox (the desktop's AppUpdateTarget.INBOX), where Push package and Update
     * on the Go put its APK; SmartNav's update and the receiver firmware wait here too.
     */
    fun inbox(): File? = context.getExternalFilesDir(null)?.let { File(it, Constants.SelfUpdate.INBOX_DIR) }

    /** The shared-storage folder an APK of this app may be copied to by hand, by either of its paths. */
    fun shared(): List<File> = listOf(
        File(Environment.getExternalStorageDirectory(), Constants.SelfUpdate.DIR),
        File(Constants.Storage.SDCARD, Constants.SelfUpdate.DIR),
    )

    /** Every folder this app's update is looked for in, the inbox first. */
    fun all(): List<File> = listOfNotNull(inbox()) + shared()
}
