package com.accord.hhtransfer.client.di

import com.accord.hhtransfer.client.data.usb.command.handlers.ScreenMirrorHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.RunBistHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.AppScreenHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.SetDeviceControlHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetDeviceControlsHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetAntennaInfoHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetBatteryReportHandler
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.CreateFolderHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.DeleteHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.DisconnectHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.FetchDirHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.FetchFileHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetAppDetailsHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.ListDirHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.ReceiveDirHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.ReceiveFileHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.RenameHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.SetDeviceIdHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetDeviceInfoHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetPackageInfoHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.UpdateFirmwareHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.StartFirmwareUpdateHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetFirmwareStatusHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.GetOsUpdateStatusHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.RebootHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.StartOsUpdateHandler
import com.accord.hhtransfer.client.data.usb.command.handlers.InstallPackageHandler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Hilt multibinding module that collects all [ICommandHandler] implementations
 * into a `Set<ICommandHandler>` injected into [CommandHandlerRegistry].
 *
 * Open-Closed Principle (OCP):
 * To add a new command in the future (e.g. `GetAppVersionHandler`), simply create
 * the handler class implementing [ICommandHandler] and add a `@Binds @IntoSet`
 * method here. Zero lines of existing command dispatcher or handler code need to change.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CommandHandlerModule {

    @Binds
    @IntoSet
    abstract fun bindListDirHandler(impl: ListDirHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindReceiveFileHandler(impl: ReceiveFileHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindReceiveDirHandler(impl: ReceiveDirHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindFetchFileHandler(impl: FetchFileHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindFetchDirHandler(impl: FetchDirHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindDeleteHandler(impl: DeleteHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindRenameHandler(impl: RenameHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindCreateFolderHandler(impl: CreateFolderHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindSetDeviceIdHandler(impl: SetDeviceIdHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetPackageInfoHandler(impl: GetPackageInfoHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetDeviceInfoHandler(impl: GetDeviceInfoHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetBatteryReportHandler(impl: GetBatteryReportHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetAntennaInfoHandler(impl: GetAntennaInfoHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetDeviceControlsHandler(impl: GetDeviceControlsHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindSetDeviceControlHandler(impl: SetDeviceControlHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindAppScreenHandler(impl: AppScreenHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindRunBistHandler(impl: RunBistHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindScreenMirrorHandler(impl: ScreenMirrorHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindInstallPackageHandler(impl: InstallPackageHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindUpdateFirmwareHandler(impl: UpdateFirmwareHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindStartFirmwareUpdateHandler(impl: StartFirmwareUpdateHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetFirmwareStatusHandler(impl: GetFirmwareStatusHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindStartOsUpdateHandler(impl: StartOsUpdateHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetOsUpdateStatusHandler(impl: GetOsUpdateStatusHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindRebootHandler(impl: RebootHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindGetAppDetailsHandler(impl: GetAppDetailsHandler): ICommandHandler

    @Binds
    @IntoSet
    abstract fun bindDisconnectHandler(impl: DisconnectHandler): ICommandHandler
}
