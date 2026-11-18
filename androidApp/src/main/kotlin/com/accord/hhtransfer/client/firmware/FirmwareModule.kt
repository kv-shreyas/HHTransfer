package com.accord.hhtransfer.client.firmware

import com.accord.hhtransfer.client.firmware.data.FirmwareUpgradeRepositoryImpl
import com.accord.hhtransfer.client.firmware.manager.FactoryLoadTransport
import com.accord.hhtransfer.client.firmware.manager.FirmwareCommandTransport
import com.accord.hhtransfer.client.firmware.manager.FirmwareFileStore
import com.accord.hhtransfer.client.firmware.manager.FirmwareImageRepository
import com.accord.hhtransfer.client.firmware.manager.FirmwareReceiverController
import com.accord.hhtransfer.client.firmware.manager.FirmwareResponseDecoder
import com.accord.hhtransfer.client.firmware.manager.FirmwareUpgradeManager
import com.accord.hhtransfer.client.firmware.manager.IFirmwareUpgradeManager
import com.accord.hhtransfer.client.firmware.parsing.FirmwareResponseParser
import com.accord.hhtransfer.client.firmware.receiver.ReceiverDataChannel
import com.accord.hhtransfer.client.firmware.receiver.ReceiverRepository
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
}
