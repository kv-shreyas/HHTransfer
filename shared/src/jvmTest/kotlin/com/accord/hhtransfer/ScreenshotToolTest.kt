package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.RemotePreviewRepository
import com.accord.hhtransfer.domain.usecase.ListDeviceScreenshotsUseCase
import com.accord.hhtransfer.domain.usecase.LoadFilePreviewUseCase
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.tools.ScreenshotFetch
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Folders by path on each device; a path not listed doesn't exist, and an unreachable device answers nothing. */
private class ScreenshotFolderFiles(
    private val folders: Map<String, Map<String, List<RemoteFile>>>,
    private val unreachable: Set<String> = emptySet(),
) : RemoteFileRepository {
    override suspend fun list(deviceId: String, path: String): Result<List<RemoteFile>> = when {
        deviceId in unreachable -> Result.failure(IllegalStateException("The device isn't answering."))
        path == "/sdcard" -> Result.success(emptyList())
        else -> folders[deviceId]?.get(path)?.let { Result.success(it) } ?: Result.failure(IllegalStateException("No such folder: $path"))
    }
    override suspend fun createFolder(deviceId: String, path: String) = Result.success(Unit)
    override suspend fun rename(deviceId: String, path: String, newName: String) = Result.success(Unit)
    override suspend fun delete(deviceId: String, path: String) = Result.success(Unit)
}

private class NoPreviews : RemotePreviewRepository {
    override fun canPreview(fileName: String) = true
    override suspend fun preview(deviceId: String, file: RemoteFile, size: PreviewSize) = Result.success(byteArrayOf(1))
}

private class RecordingScheduler : TransferScheduler {
    val queued = mutableListOf<Pair<String, TransferRequest>>()
    override val items: StateFlow<List<TransferItem>> = MutableStateFlow(emptyList())
    override fun enqueue(deviceId: String, request: TransferRequest): Long {
        queued += deviceId to request
        return queued.size.toLong()
    }
}

private class FolderPicker : LocalPathPicker {
    override suspend fun pickFile(): LocalPath? = null
    override suspend fun pickDirectory() = LocalPath("/home/me/Shots", "Shots", isDirectory = true)
    override suspend fun pickSaveLocation(suggestedName: String) = LocalPath("/home/me/$suggestedName", suggestedName)
}

private fun shot(folder: String, name: String, modified: Long) = RemoteFile(name, "$folder/$name", false, 1_000, modified)

private const val PICTURES = "/sdcard/Android/data/com.example.smartnav_v3/files/SmartNavV3/screenshots"

private fun handheld(id: String) = UsbDevice(id, "Unit $id", false, ConnectionState.Connected)

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenshotToolTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun screenshotsComeFromSmartNavsFolderNewestFirstLeavingOutWhatIsNoPicture() = runTest {
        val files = ScreenshotFolderFiles(
            mapOf(
                "a" to mapOf(
                    PICTURES to listOf(shot(PICTURES, "old.png", 1), shot(PICTURES, "notes.txt", 9), shot(PICTURES, "new.png", 5), shot(PICTURES, "mid.jpg", 3)),
                    // Android's own screenshots are not SmartNav's: never looked at.
                    "/sdcard/Pictures/Screenshots" to listOf(shot("/sdcard/Pictures/Screenshots", "phone.png", 8)),
                ),
            ),
        )
        val found = ListDeviceScreenshotsUseCase(files)("a").getOrThrow()
        assertEquals(listOf("new.png", "mid.jpg", "old.png"), found.map { it.name })
    }

    @Test
    fun aDeviceWithNoScreenshotFolderHasNoneButOneNotAnsweringFails() = runTest {
        val files = ScreenshotFolderFiles(emptyMap(), unreachable = setOf("b"))
        assertEquals(emptyList(), ListDeviceScreenshotsUseCase(files)("a").getOrThrow())
        assertTrue(ListDeviceScreenshotsUseCase(files)("b").isFailure)
    }

    private fun tool(files: RemoteFileRepository, scheduler: RecordingScheduler = RecordingScheduler()) = ScreenshotToolViewModel(
        ListDeviceScreenshotsUseCase(files), LoadFilePreviewUseCase(NoPreviews()), FolderPicker(), scheduler, { 42L },
    )

    @Test
    fun fetchingTicksEveryScreenshotFoundAndTickingTogglesOne() = runTest {
        val files = ScreenshotFolderFiles(mapOf("a" to mapOf(PICTURES to listOf(shot(PICTURES, "1.png", 1), shot(PICTURES, "2.png", 2)))))
        val viewModel = tool(files)

        viewModel.fetch(handheld("a"))
        val fetched = assertIs<ScreenshotFetch.Fetched>(viewModel.state.value.fetches["a"])
        assertEquals(42L, fetched.atEpochMs)
        assertEquals(2, viewModel.state.value.tickedOf("a").size)

        viewModel.toggle("a", fetched.screenshots.first())
        assertEquals(listOf("1.png"), viewModel.state.value.tickedOf("a").map { it.name })
        viewModel.tickAll("a", false)
        assertEquals(0, viewModel.state.value.tickedCount(listOf("a")))
    }

    @Test
    fun aDeviceThatCantBeReadSaysSo() = runTest {
        val viewModel = tool(ScreenshotFolderFiles(emptyMap(), unreachable = setOf("a")))
        viewModel.fetch(handheld("a"))
        assertIs<ScreenshotFetch.Failed>(viewModel.state.value.fetches["a"])
    }

    @Test
    fun savingFromSeveralDevicesQueuesTheTickedOnesNamedByDevice() = runTest {
        val files = ScreenshotFolderFiles(
            mapOf(
                "a" to mapOf(PICTURES to listOf(shot(PICTURES, "s.png", 1), shot(PICTURES, "t.png", 2))),
                "b" to mapOf(PICTURES to listOf(shot(PICTURES, "s.png", 1))),
            ),
        )
        val scheduler = RecordingScheduler()
        val viewModel = tool(files, scheduler)
        val devices = listOf(handheld("a"), handheld("b"))
        viewModel.fetch(devices)
        viewModel.toggle("a", viewModel.state.value.screenshotsOf("a").first { it.name == "t.png" })

        viewModel.save(devices)

        assertEquals(
            listOf(
                "a" to TransferRequest.FetchFile("$PICTURES/s.png", "/home/me/Shots/Unit_a_s.png", "Unit_a_s.png"),
                "b" to TransferRequest.FetchFile("$PICTURES/s.png", "/home/me/Shots/Unit_b_s.png", "Unit_b_s.png"),
            ),
            scheduler.queued,
        )
        assertNotNull(viewModel.state.value.message)
    }

    @Test
    fun savingFromOneDeviceKeepsTheNames() = runTest {
        val files = ScreenshotFolderFiles(mapOf("a" to mapOf(PICTURES to listOf(shot(PICTURES, "s.png", 1)))))
        val scheduler = RecordingScheduler()
        val viewModel = tool(files, scheduler)
        viewModel.fetch(handheld("a"))

        viewModel.save(listOf(handheld("a")))

        assertEquals(listOf("a" to TransferRequest.FetchFile("$PICTURES/s.png", "/home/me/Shots/s.png", "s.png")), scheduler.queued)
    }
}
