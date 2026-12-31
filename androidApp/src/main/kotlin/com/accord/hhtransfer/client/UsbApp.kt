package com.accord.hhtransfer.client

import android.app.Application
import com.accord.hhtransfer.client.domain.usecase.StartBatteryMonitoringUseCase
import com.accord.hhtransfer.client.domain.usecase.StartSmartNavUpdateCleanupUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class UsbApp : Application() {

    /** Follows the battery service from the start, so the host's Battery report reads it live. */
    @Inject lateinit var startBatteryMonitoring: StartBatteryMonitoringUseCase

    /** SmartNav's own updater never deletes its APK; this does, once SmartNav is at its version. */
    @Inject lateinit var startSmartNavUpdateCleanup: StartSmartNavUpdateCleanupUseCase

    override fun onCreate() {
        super.onCreate()
        startBatteryMonitoring()
        startSmartNavUpdateCleanup()
    }
}
