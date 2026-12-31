package com.accord.hhtransfer.client.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.repo.SmartNavUpdateCleanup
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * [SmartNavUpdateCleanup] over [InstalledApkCleaner]. Android doesn't tell a manifest receiver when
 * another app is replaced, so an update made while this app wasn't running is cleared as it next starts,
 * and one made while it runs, by a receiver registered for as long as it does.
 */
@Singleton
class AndroidSmartNavUpdateCleanup @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val folders: SelfUpdateFolders,
    private val cleaner: InstalledApkCleaner,
) : SmartNavUpdateCleanup {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Only read and set under [start]'s lock. */
    private var started = false

    @Synchronized
    override fun start() {
        clean()
        if (started) return
        started = true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addDataScheme("package")
            addDataSchemeSpecificPart(Constants.SmartNav.PACKAGE, 0)
        }
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    if (intent.data?.schemeSpecificPart == Constants.SmartNav.PACKAGE) clean()
                }
            },
            filter,
            ContextCompat.RECEIVER_EXPORTED, // Sent by the system.
        )
    }

    private fun clean() {
        scope.launch {
            // SmartNav's own updater reads its updateApp folder; Update on the Go stages it in the inbox.
            val smartNavFolders = listOfNotNull(File(Constants.Storage.SDCARD, Constants.SmartNav.UPDATE_APP_DIR), folders.inbox())
            cleaner.removeInstalled(Constants.SmartNav.PACKAGE, smartNavFolders.flatMap(cleaner::apksIn))
        }
    }
}
