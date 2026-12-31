package com.accord.hhtransfer.client.di

import com.accord.hhtransfer.client.data.firmware.store.FirmwareUpgradeRepositoryImpl
import com.accord.hhtransfer.client.data.firmware.engine.FactoryLoadTransport
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareCommandTransport
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareFileStore
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareImageRepository
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareReceiverController
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareResponseDecoder
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareUpgradeManager
import com.accord.hhtransfer.client.data.firmware.engine.IFirmwareUpgradeManager
import com.accord.hhtransfer.client.data.firmware.parsing.FirmwareResponseParser
import com.accord.hhtransfer.client.data.firmware.receiver.ReceiverDataChannel
import com.accord.hhtransfer.client.data.firmware.receiver.ReceiverRepository
import com.accord.hhtransfer.client.data.firmware.FirmwareUpdateRunner
import com.accord.hhtransfer.client.domain.repo.ReceiverFirmwareUpdater
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** SmartNav_V3's FirmwareUpgradeModule bindings, plus the receiver service this app talks to itself. */
@Module
@InstallIn(SingletonComponent::class)
abstract class FirmwareModule {
    @Binds abstract fun bindReceiverRepository(implementation: ReceiverDataChannel): ReceiverRepository

    @Binds abstract fun bindFirmwareImageRepository(implementation: FirmwareUpgradeRepositoryImpl): FirmwareImageRepository

    @Binds abstract fun bindFirmwareCommandTransport(implementation: FirmwareUpgradeRepositoryImpl): FirmwareCommandTransport

    @Binds abstract fun bindFirmwareReceiverController(implementation: FirmwareUpgradeRepositoryImpl): FirmwareReceiverController

    @Binds abstract fun bindFirmwareFileStore(implementation: FirmwareUpgradeRepositoryImpl): FirmwareFileStore

    @Binds abstract fun bindFactoryLoadTransport(implementation: FirmwareUpgradeRepositoryImpl): FactoryLoadTransport

    @Binds abstract fun bindFirmwareResponseDecoder(implementation: FirmwareResponseParser): FirmwareResponseDecoder

    @Binds abstract fun bindFirmwareUpgradeManager(implementation: FirmwareUpgradeManager): IFirmwareUpgradeManager

    @Binds abstract fun bindReceiverFirmwareUpdater(implementation: FirmwareUpdateRunner): ReceiverFirmwareUpdater
}
