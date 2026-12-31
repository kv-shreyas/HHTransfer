package com.accord.hhtransfer.client.data.update

import android.content.Context
import com.accord.hhtransfer.client.domain.repo.SelfUpdateCleanup
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** [SelfUpdateCleanup]: every APK of this app in its update folders, at the installed version or older. */
@Singleton
class AndroidSelfUpdateCleanup @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val folders: SelfUpdateFolders,
    private val cleaner: InstalledApkCleaner,
) : SelfUpdateCleanup {
    override fun removeInstalledUpdates() = cleaner.removeInstalled(context.packageName, folders.all().flatMap(cleaner::apksIn))
}
