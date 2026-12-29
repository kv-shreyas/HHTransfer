package com.accord.hhtransfer

import com.accord.hhtransfer.resources.flash_step_transferring_data
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.presentation.common.asUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.domain.model.FlashStage
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.FirmwareOutcome
import com.accord.hhtransfer.domain.model.FirmwareProgress
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.InstallOutcome
import com.accord.hhtransfer.domain.model.InstallResult
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.FirmwareUpdateRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.UpdateFirmwareOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOnTheGoUseCase
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.PendingUpdate
import com.accord.hhtransfer.presentation.updates.DeviceUpdate
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.presentation.updates.SecureQtUpdateViewModel
import com.accord.hhtransfer.domain.usecase.UpdateSecureQtOnTheGoUseCase
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.presentation.updates.UpdateBlockedByTransfer
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import com.accord.hhtransfer.presentation.updates.UpdateStage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import com.accord.hhtransfer.presentation.common.UiText

private const val SMARTNAV = AppUpdateTarget.SMARTNAV_PACKAGE

/** Devices keyed by id: what each has, whether its transfer app knows the commands, and how installs go. */
private class FakeDevices(
    val versions: MutableMap<String, InstalledApp> = mutableMapOf(),
    val unsupported: Set<String> = emptySet(),
    val refuse: Map<String, String> = emptyMap(),
    val firmwareRefusal: Map<String, String> = emptyMap(),
    /** Devices where deleting an uploaded update file fails. */
    val deleteFails: Set<String> = emptySet(),
) : AppInstallRepository, FileTransferRepository, FirmwareUpdateRepository, RemoteFileRepository {
    val log = mutableListOf<String>()

    /** Called while a flash is reporting progress, so a test can look at the state mid-flash. */
    var flashProgressSeen: (() -> Unit)? = null

    override suspend fun installedApp(deviceId: String, packageName: String): Result<InstalledApp> {
        log += "$deviceId info"
        if (deviceId in unsupported) return Result.failure(HostError.InvalidInput("The HHTransfer app on this device doesn't support Update on the Go."))
        return Result.success(versions[deviceId] ?: InstalledApp(packageName, installed = false))
    }

    override suspend fun install(deviceId: String, apkPath: String, packageName: String): Result<InstallOutcome> {
        log += "$deviceId install $apkPath"
        refuse[deviceId]?.let { return Result.success(InstallOutcome(InstallResult.Rejected, it, versions.getValue(deviceId))) }
        val updated = InstalledApp(packageName, true, 330, "3.3.0")
        versions[deviceId] = updated
        return Result.success(InstallOutcome(InstallResult.Installed, "Installed 3.3.0.", updated))
    }

    override suspend fun execute(deviceId: String, request: TransferRequest, onProgress: (TransferProgress) -> Unit): Result<Unit> {
        val send = request as TransferRequest.SendFile
        log += "$deviceId send ${send.localPath} -> ${send.remoteDirectory}/${send.fileName}"
        onProgress(TransferProgress(50, 100))
        return Result.success(Unit)
    }

    override fun cancelActive(deviceId: String) = Unit

    override suspend fun delete(deviceId: String, path: String): Result<Unit> {
        log += "$deviceId delete $path"
        return if (deviceId in deleteFails) Result.failure(HostError.InvalidInput("delete refused")) else Result.success(Unit)
    }

    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> = error("not used")
    override suspend fun createFolder(deviceId: String, path: String): Result<Unit> = error("not used")
    override suspend fun rename(deviceId: String, path: String, newName: String): Result<Unit> = error("not used")

    override suspend fun updateFirmware(deviceId: String, firmwarePath: String, onProgress: (FirmwareProgress) -> Unit): Result<FirmwareOutcome> {
        log += "$deviceId flash $firmwarePath"
        onProgress(FirmwareProgress("TRANSFERRING_DATA", 60))
        flashProgressSeen?.invoke()
        firmwareRefusal[deviceId]?.let { return Result.success(FirmwareOutcome(updated = false, rejected = true, message = it, firmwareVersion = "2.1.0")) }
        return Result.success(FirmwareOutcome(updated = true, rejected = false, message = "Receiver firmware updated to 2.1.0.", firmwareVersion = "2.1.0"))
    }
}

/** Hands back [next] and remembers what it was asked for. */
private class UpdateFilePicker(var next: LocalPath? = null) : LocalPathPicker {
    var asked: Set<String>? = null
    override suspend fun pickFile() = next
    override suspend fun pickFile(title: String, extensions: Set<String>): LocalPath? {
        asked = extensions
        return next
    }
    override suspend fun pickDirectory() = null
    override suspend fun pickSaveLocation(suggestedName: String) = null
}

private fun viewModel(devices: FakeDevices, picker: LocalPathPicker = UpdateFilePicker(), transfers: TransferScheduler? = null) =
    AppUpdateViewModel(
        UpdateOnTheGoUseCase(devices, devices, devices), UpdateFirmwareOnTheGoUseCase(devices, devices, devices, devices), devices, picker,
        transfers = transfers,
    )

/** The Transfers queue, holding whatever a test puts in it. */
private class FakeQueue(items: List<TransferItem>) : TransferScheduler {
    override val items = MutableStateFlow(items)
    override fun enqueue(deviceId: String, request: TransferRequest): Long = error("not used")
}

private fun device(id: String) = UsbDevice(id, "Device $id", isAccessoryMode = true)

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdateTest {

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun anUpdateChecksTheTransferAppThenUploadsThenInstalls() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val steps = mutableListOf<UpdateStep>()
        val outcome = UpdateOnTheGoUseCase(devices, devices, devices)("a", "/ws/updateApp/smartnav_update.apk") { steps += it }.getOrThrow()
        assertEquals("3.3.0", outcome.app.versionName)
        assertEquals(
            listOf(
                "a info",
                "a send /ws/updateApp/smartnav_update.apk -> ${AppUpdateTarget.INBOX}/smartnav_update.apk",
                "a install ${AppUpdateTarget.INBOX}/smartnav_update.apk",
                "a delete ${AppUpdateTarget.INBOX}/smartnav_update.apk",
            ),
            devices.log,
        )
        assertEquals(listOf(UpdateStep.Checking, UpdateStep.Uploading(0, 0), UpdateStep.Uploading(50, 100), UpdateStep.Installing), steps)
    }

    @Test
    fun anOldTransferAppStopsTheUpdateBeforeAnythingIsSent() = runTest {
        val devices = FakeDevices(unsupported = setOf("a"))
        val error = UpdateOnTheGoUseCase(devices, devices, devices)("a", "/x.apk").exceptionOrNull()
        assertIs<HostError.InvalidInput>(error)
        assertEquals(listOf("a info"), devices.log, "no 100 MB upload to a device that can't install it")
    }

    @Test
    fun aRefusedInstallIsAFailureWithTheDevicesReason() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 400, "4.0")), refuse = mapOf("a" to "older than the installed 4.0"))
        val error = UpdateOnTheGoUseCase(devices, devices, devices)("a", "/x.apk").exceptionOrNull()
        assertEquals("older than the installed 4.0", error?.message)
        assertTrue(devices.log.none { "delete" in it }, "only a successful update clears its files")
    }

    @Test
    fun anUpdateStillSucceedsWhenItsFileCantBeDeleted() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")), deleteFails = setOf("a"))
        val outcome = UpdateOnTheGoUseCase(devices, devices, devices)("a", "/x.apk").getOrThrow()
        assertEquals("3.3.0", outcome.app.versionName)
        assertEquals("a delete ${AppUpdateTarget.INBOX}/smartnav_update.apk", devices.log.last())
    }

    @Test
    fun everyTickedDeviceIsUpdatedAfterConfirmingAndEachReportsItsOwnResult() = runTest {
        val devices = FakeDevices(
            versions = mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1"), "b" to InstalledApp(SMARTNAV, true, 321, "3.2.1")),
            unsupported = setOf("c"),
        )
        val vm = viewModel(devices)
        val targets = listOf(device("a"), device("b"), device("c"))

        vm.checkVersions(targets)
        assertEquals("3.2.1", vm.state.value.installed.getValue("a").versionName)
        assertNull((vm.state.value.progressOf("c") as DeviceUpdate.Failed).at, "a version check isn't an update step")

        vm.askUpdate(targets, "/ws/updateApp/smartnav_update.apk")
        assertEquals(PendingUpdate(UpdateKind.App, targets, "/ws/updateApp/smartnav_update.apk"), vm.state.value.confirm)
        assertTrue(devices.log.none { "install" in it }, "nothing installs before the answer")

        vm.confirm(accept = true)
        assertNull(vm.state.value.confirm)
        assertEquals(DeviceUpdate.Updated("3.3.0"), vm.state.value.progressOf("a"))
        assertEquals(DeviceUpdate.Updated("3.3.0"), vm.state.value.progressOf("b"))
        assertEquals(UpdateStage.Check, (vm.state.value.progressOf("c") as DeviceUpdate.Failed).at, "the UI shows which step failed")
        assertEquals("3.3.0", vm.state.value.installed.getValue("b").versionName)
    }

    @Test
    fun cancellingTheConfirmationInstallsNothing() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val vm = viewModel(devices)
        vm.askUpdate(listOf(device("a")), "/x.apk")
        vm.confirm(accept = false)
        assertTrue(devices.log.isEmpty())
        assertEquals(DeviceUpdate.Idle, vm.state.value.progressOf("a"))
    }

    // ---- Firmware on the Go

    @Test
    fun aFirmwareUpdateChecksTheTransferAppThenUploadsThenFlashes() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val outcome = UpdateFirmwareOnTheGoUseCase(devices, devices, devices, devices)("a", "/ws/firmwareUpgrade/Composite_binary.bin").getOrThrow()
        assertEquals("2.1.0", outcome.firmwareVersion)
        assertEquals(
            listOf(
                "a info",
                "a send /ws/firmwareUpgrade/Composite_binary.bin -> ${AppUpdateTarget.INBOX}/${AppUpdateTarget.FIRMWARE_NAME}",
                "a flash ${AppUpdateTarget.INBOX}/${AppUpdateTarget.FIRMWARE_NAME}",
                "a delete ${AppUpdateTarget.INBOX}/${AppUpdateTarget.FIRMWARE_NAME}",
            ),
            devices.log,
        )
    }

    @Test
    fun aRefusedFirmwareUpdateCarriesTheDevicesReasonAndAnOldTransferAppGetsNothing() = runTest {
        val low = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")), firmwareRefusal = mapOf("a" to "Battery is at 6%."))
        assertEquals("Battery is at 6%.", UpdateFirmwareOnTheGoUseCase(low, low, low, low)("a", "/f.bin").exceptionOrNull()?.message)
        assertTrue(low.log.none { "delete" in it }, "a refused flash keeps its file")

        val old = FakeDevices(unsupported = setOf("a"))
        assertIs<HostError.InvalidInput>(UpdateFirmwareOnTheGoUseCase(old, old, old, old)("a", "/f.bin").exceptionOrNull())
        assertEquals(listOf("a info"), old.log)
    }

    @Test
    fun firmwareGoesToEveryTickedDeviceAfterConfirmingAndKeepsItsOwnStatus() = runTest {
        val devices = FakeDevices(
            versions = mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1"), "b" to InstalledApp(SMARTNAV, true, 321, "3.2.1")),
            firmwareRefusal = mapOf("b" to "Battery is at 6%."),
        )
        val vm = viewModel(devices)
        val targets = listOf(device("a"), device("b"))
        vm.askFirmwareUpdate(targets, "/ws/firmwareUpgrade/Composite_binary.bin")
        assertEquals(UpdateKind.Firmware, vm.state.value.confirm?.kind)
        assertTrue(devices.log.none { "flash" in it })

        vm.confirm(accept = true)
        assertEquals(DeviceUpdate.Updated("2.1.0"), vm.state.value.firmwareProgressOf("a"))
        assertEquals(DeviceUpdate.Failed(UiText.Raw("Battery is at 6%."), UpdateStage.Install), vm.state.value.firmwareProgressOf("b"))
        assertEquals(DeviceUpdate.Idle, vm.state.value.progressOf("a"), "the app update status is separate")
    }

    // ---- Choosing a file from this computer

    @Test
    fun aFileChosenFromThisComputerReplacesTheStagedOneAndGoesToTheDevices() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val picker = UpdateFilePicker(LocalPath("/home/me/Downloads/SmartNav-3.3.0.APK", "SmartNav-3.3.0.APK", 1_234))
        val vm = viewModel(devices, picker)
        val staged = LocalFile("updateApp", "smartnav_update.apk", "/ws/updateApp/smartnav_update.apk", 99)

        vm.chooseFile(UpdateKind.App)
        assertEquals(setOf("apk"), picker.asked, "the picker only offers APKs")
        val chosen = vm.state.value.fileFor(UpdateKind.App, staged)
        assertEquals("/home/me/Downloads/SmartNav-3.3.0.APK", chosen?.path)
        assertEquals(1_234, chosen?.sizeBytes)
        assertNull(vm.state.value.fileFor(UpdateKind.Firmware, null), "the firmware card keeps its own file")

        vm.askUpdate(listOf(device("a")), chosen!!.path)
        vm.confirm(accept = true)
        assertTrue("a send /home/me/Downloads/SmartNav-3.3.0.APK -> ${AppUpdateTarget.INBOX}/smartnav_update.apk" in devices.log)

        vm.clearChosenFile(UpdateKind.App)
        assertEquals(staged, vm.state.value.fileFor(UpdateKind.App, staged))
    }

    @Test
    fun aFileOfTheWrongTypeIsRefusedAndTheStagedOneKept() = runTest {
        val picker = UpdateFilePicker(LocalPath("/home/me/notes.txt", "notes.txt"))
        val vm = viewModel(FakeDevices(), picker)

        vm.chooseFile(UpdateKind.Firmware)
        assertEquals(setOf("bin"), picker.asked)
        assertNull(vm.state.value.chosenFiles[UpdateKind.Firmware])
        assertTrue((vm.state.value.pickErrors.getValue(UpdateKind.Firmware) as UiText.Resource).args.contains("bin"))

        picker.next = LocalPath("/home/me/rx_2.1.bin", "rx_2.1.bin")
        vm.chooseFile(UpdateKind.Firmware)
        assertEquals("/home/me/rx_2.1.bin", vm.state.value.chosenFiles[UpdateKind.Firmware]?.path)
        assertNull(vm.state.value.pickErrors[UpdateKind.Firmware], "a good pick clears the error")
    }

    @Test
    fun aDroppedFileIsCheckedAsAPickedOneIs() = runTest {
        val vm = viewModel(FakeDevices(), UpdateFilePicker(null))

        vm.useDroppedFiles(UpdateKind.Firmware, listOf(LocalPath("/home/me/notes.txt", "notes.txt")))
        assertNull(vm.state.value.chosenFiles[UpdateKind.Firmware])
        assertTrue(UpdateKind.Firmware in vm.state.value.pickErrors)

        // Of several dropped, the one of the right type is taken.
        vm.useDroppedFiles(UpdateKind.Firmware, listOf(LocalPath("/home/me/notes.txt", "notes.txt"), LocalPath("/home/me/rx_2.1.bin", "rx_2.1.bin", 2048)))
        assertEquals("/home/me/rx_2.1.bin", vm.state.value.chosenFiles[UpdateKind.Firmware]?.path)
        assertEquals(2048, vm.state.value.chosenFiles[UpdateKind.Firmware]?.sizeBytes)
        assertNull(vm.state.value.pickErrors[UpdateKind.Firmware])
    }

    @Test
    fun anUpdateWithTheWrongFileTypeIsNeverAskedFor() = runTest {
        val vm = viewModel(FakeDevices())
        vm.askFirmwareUpdate(listOf(device("a")), "/home/me/app.apk")
        assertNull(vm.state.value.confirm)
    }

    // ---- Firmware flash progress

    @Test
    fun theFlashReportsTheDevicesStepAndPercentage() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val steps = mutableListOf<UpdateStep>()
        UpdateFirmwareOnTheGoUseCase(devices, devices, devices, devices)("a", "/f.bin") { steps += it }.getOrThrow()
        assertEquals(UpdateStep.Flashing(60, FlashStage.Firmware("TRANSFERRING_DATA")), steps.last())

        val vm = viewModel(devices)
        var midFlash: DeviceUpdate? = null
        devices.flashProgressSeen = { midFlash = vm.state.value.firmwareProgressOf("a") }
        vm.askFirmwareUpdate(listOf(device("a")), "/f.bin")
        vm.confirm(accept = true)
        assertEquals(DeviceUpdate.Installing(60, uiText(Res.string.flash_step_transferring_data)), midFlash)
        assertEquals(UpdateStage.Install, midFlash?.stage)
    }

    @Test
    fun unknownDeviceStepsStillGetAReadableLabel() {
        assertEquals(uiText(Res.string.flash_step_transferring_data), FlashStage.Firmware("TRANSFERRING_DATA").toUiText())
        assertEquals("Some new step".asUiText(), FlashStage.Firmware("SOME_NEW_STEP").toUiText())
    }

    @Test
    fun anUpdateIsntOfferedWhileADeviceIsTransferringData() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(SMARTNAV, true, 321, "3.2.1")))
        val running = TransferItem(1, "a", "Device a", TransferRequest.SendFile("/l/big", "/r", "big"), TransferStatus.Queued)
        val vm = viewModel(devices, transfers = FakeQueue(listOf(running)))

        vm.askFirmwareUpdate(listOf(device("a")), "/ws/firmware/receiver.bin")
        assertEquals(UpdateBlockedByTransfer(UpdateKind.Firmware, listOf("Device a")), vm.state.value.blockedByTransfer)
        assertNull(vm.state.value.confirm, "no way to go ahead from the alert")
        assertTrue(devices.log.isEmpty())

        vm.dismissBlockedByTransfer()
        assertNull(vm.state.value.blockedByTransfer)
    }

    @Test
    fun theHHTransferSelfUpdateIsntOfferedWhileADeviceIsTransferringData() = runTest {
        val devices = FakeDevices(mutableMapOf("a" to InstalledApp(AppUpdateTarget.SECUREQT_PACKAGE, true, 2, "1.2.1")))
        val connections = OneDevice("a")
        val running = TransferItem(1, "a", "Device a", TransferRequest.SendFile("/l/big", "/r", "big"), TransferStatus.Running(TransferProgress(1, 10), 0))
        val vm = SecureQtUpdateViewModel(
            UpdateSecureQtOnTheGoUseCase(devices, devices, connections, devices), devices,
            UpdateFilePicker(LocalPath("/home/me/HHTransfer.apk", "HHTransfer.apk", 10)), connections,
            transfers = FakeQueue(listOf(running)),
        )
        vm.chooseApk()

        vm.askUpdate()
        assertEquals(listOf("Device a"), vm.state.value.blockedByTransfer)
        assertNull(vm.state.value.confirm, "no way to go ahead from the alert")

        vm.dismissBlockedByTransfer()
        assertNull(vm.state.value.blockedByTransfer)
    }
}

private class OneDevice(id: String) : ConnectionRepository {
    override val devices = MutableStateFlow(listOf(UsbDevice(id, "Device $id", false, ConnectionState.Connected)))
    override suspend fun connect(deviceId: String) = Result.success(Unit)
    override suspend fun disconnect(deviceId: String) = Unit
}
