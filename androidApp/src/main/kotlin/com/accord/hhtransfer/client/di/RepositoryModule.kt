package com.accord.hhtransfer.client.di

import com.accord.hhtransfer.client.domain.repo.ScreenInput
import com.accord.hhtransfer.client.domain.repo.ScreenMirror
import com.accord.hhtransfer.client.data.mirror.AndroidScreenInput
import com.accord.hhtransfer.client.data.mirror.AndroidScreenMirror
import com.accord.hhtransfer.client.domain.repo.BistReadings
import com.accord.hhtransfer.client.data.bist.AndroidBistReadings
import com.accord.hhtransfer.client.domain.repo.AppScreen
import com.accord.hhtransfer.client.data.controls.AndroidAppScreen
import com.accord.hhtransfer.client.domain.repo.UsbDebuggingSwitch
import com.accord.hhtransfer.client.domain.repo.KioskSwitch
import com.accord.hhtransfer.client.data.controls.UsbDebuggingSetting
import com.accord.hhtransfer.client.data.controls.KioskHelper
import com.accord.hhtransfer.client.domain.repo.AntennaInfoSource
import com.accord.hhtransfer.client.data.antenna.AndroidAntennaInfoSource
import com.accord.hhtransfer.client.domain.repo.BatteryRepository
import com.accord.hhtransfer.client.data.battery.BatteryRepositoryImpl
import com.accord.hhtransfer.client.domain.repo.BatteryReportSource
import com.accord.hhtransfer.client.data.battery.AndroidBatteryReportSource
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.deviceinfo.AndroidDeviceInfoSource
import com.accord.hhtransfer.client.data.preferences.AppearancePreferences
import com.accord.hhtransfer.client.data.preferences.UsbPreferencesManager
import com.accord.hhtransfer.client.data.install.SilentPackageInstaller
import com.accord.hhtransfer.client.data.update.AndroidSelfUpdateCleanup
import com.accord.hhtransfer.client.data.update.AndroidSmartNavUpdateCleanup
import com.accord.hhtransfer.client.data.update.ApkSelfUpdateInstaller
import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import com.accord.hhtransfer.client.data.usb.connection.UsbLinkRepositoryImpl
import com.accord.hhtransfer.client.domain.repo.ClientLog
import com.accord.hhtransfer.client.domain.repo.AppInstaller
import com.accord.hhtransfer.client.domain.repo.SelfUpdateCleanup
import com.accord.hhtransfer.client.domain.repo.SelfUpdateInstaller
import com.accord.hhtransfer.client.domain.repo.SmartNavUpdateCleanup
import com.accord.hhtransfer.client.domain.repo.AppearanceStore
import com.accord.hhtransfer.client.domain.repo.DeviceInfoSource
import com.accord.hhtransfer.client.domain.repo.SessionStore
import com.accord.hhtransfer.client.domain.repo.UpdateActivitySource
import com.accord.hhtransfer.client.domain.repo.UsbLinkRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds each domain interface the presentation layer uses to its data-layer implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindUsbLinkRepository(impl: UsbLinkRepositoryImpl): UsbLinkRepository

    @Binds
    abstract fun bindSessionStore(impl: UsbPreferencesManager): SessionStore

    @Binds
    abstract fun bindAppearanceStore(impl: AppearancePreferences): AppearanceStore

    @Binds
    abstract fun bindDeviceInfoSource(impl: AndroidDeviceInfoSource): DeviceInfoSource

    @Binds
    abstract fun bindBatteryReportSource(impl: AndroidBatteryReportSource): BatteryReportSource

    @Binds
    abstract fun bindBatteryRepository(impl: BatteryRepositoryImpl): BatteryRepository

    @Binds
    abstract fun bindAntennaInfoSource(impl: AndroidAntennaInfoSource): AntennaInfoSource

    @Binds
    abstract fun bindBistReadings(impl: AndroidBistReadings): BistReadings

    @Binds
    abstract fun bindScreenMirror(impl: AndroidScreenMirror): ScreenMirror

    @Binds
    abstract fun bindScreenInput(impl: AndroidScreenInput): ScreenInput

    @Binds
    abstract fun bindKioskSwitch(impl: KioskHelper): KioskSwitch

    @Binds
    abstract fun bindUsbDebuggingSwitch(impl: UsbDebuggingSetting): UsbDebuggingSwitch

    @Binds
    abstract fun bindAppScreen(impl: AndroidAppScreen): AppScreen

    @Binds
    abstract fun bindClientLog(impl: UsbLogger): ClientLog

    @Binds
    abstract fun bindUpdateActivitySource(impl: UpdateProgressReporter): UpdateActivitySource

    @Binds
    abstract fun bindSelfUpdateInstaller(impl: ApkSelfUpdateInstaller): SelfUpdateInstaller

    @Binds
    abstract fun bindAppInstaller(impl: SilentPackageInstaller): AppInstaller

    @Binds
    abstract fun bindSelfUpdateCleanup(impl: AndroidSelfUpdateCleanup): SelfUpdateCleanup

    @Binds
    abstract fun bindSmartNavUpdateCleanup(impl: AndroidSmartNavUpdateCleanup): SmartNavUpdateCleanup
}
