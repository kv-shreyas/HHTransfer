package com.accord.hhtransfer.client

import android.app.Application
import com.accord.hhtransfer.client.domain.usecase.StartBatteryMonitoringUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class UsbApp : Application() {

    /** Follows the battery service from the start, so the host's Battery report reads it live. */
    @Inject lateinit var startBatteryMonitoring: StartBatteryMonitoringUseCase

    override fun onCreate() {
        super.onCreate()
        startBatteryMonitoring()
    }
}
