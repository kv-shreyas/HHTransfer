package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.repository.RemotePreviewRepository
import com.accord.hhtransfer.domain.usecase.LoadFilePreviewUseCase
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Previews held back until each test lets them through, to see the order they are asked for in. */
private class FakePreviews : RemotePreviewRepository {
    val asked = mutableListOf<String>()
    private val gates = mutableMapOf<String, CompletableDeferred<Result<ByteArray>>>()

    fun answer(name: String, size: PreviewSize, result: Result<ByteArray>) = gate(name, size).complete(result)

    private fun gate(name: String, size: PreviewSize) = gates.getOrPut("$name $size") { CompletableDeferred() }

    override fun canPreview(fileName: String) = !fileName.endsWith(".heic")

    override suspend fun preview(deviceId: String, file: RemoteFile, size: PreviewSize): Result<ByteArray> {
        asked += "$deviceId ${file.name} $size"
        return gate(file.name, size).await()
    }
}

private fun photo(name: String, size: Long = 2_000) = RemoteFile(name, "/DCIM/$name", false, size, 1)

@OptIn(ExperimentalCoroutinesApi::class)
class FilePreviewTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun filesAreKnownByTheirExtensionWhateverItsCase() {
        assertEquals(FileKind.Image, FileKind.of("IMG_0042.JPG", false))
        assertEquals(FileKind.Video, FileKind.of("clip.mp4", false))
        assertEquals(FileKind.Pdf, FileKind.of("manual.Pdf", false))
        assertEquals(FileKind.Archive, FileKind.of("logs.tar.gz", false))
        assertEquals(FileKind.Apk, FileKind.of("HHTransfer.apk", false))
        assertEquals(FileKind.Map, FileKind.of("germany.map", false))
        assertEquals(FileKind.Folder, FileKind.of("photos.jpg", true))
        assertEquals(FileKind.Other, FileKind.of(".nomedia", false))
        assertEquals(FileKind.Other, FileKind.of("README", false))
        assertEquals("", FileKind.extensionOf("name."))
    }

    @Test
    fun onlyReadablePhotosOfAModestSizeArePreviewed() {
        val useCase = LoadFilePreviewUseCase(FakePreviews())
        assertTrue(useCase.canPreview(photo("a.jpg")))
        assertFalse(useCase.canPreview(photo("a.heic")), "this computer can't read it")
        assertFalse(useCase.canPreview(photo("a.pdf")), "not a photo")
        assertFalse(useCase.canPreview(photo("a.jpg", size = 0)), "empty")
        assertFalse(useCase.canPreview(photo("a.jpg", size = LoadFilePreviewUseCase.MAX_SOURCE_BYTES + 1)), "too big to fetch for a preview")
        assertFalse(useCase.canPreview(RemoteFile("DCIM.jpg", "/DCIM.jpg", true, 0, 1)), "a folder")
    }

    @Test
    fun thumbnailsAreMadeOneAtATimeLatestShownFirstSkippingThoseScrolledAway() = runTest {
        val repository = FakePreviews()
        val viewModel = FilePreviewsViewModel(LoadFilePreviewUseCase(repository)).apply { showDevice("a") }
        val (first, second, third) = listOf(photo("1.jpg"), photo("2.jpg"), photo("3.jpg"))

        viewModel.want(first)
        viewModel.want(second)
        viewModel.want(third)
        viewModel.release(second)
        assertEquals(listOf("a 1.jpg Thumbnail"), repository.asked, "one at a time")
        assertSame(FilePreview.Loading, viewModel.state.value.thumbnailOf(first))

        repository.answer("1.jpg", PreviewSize.Thumbnail, Result.success(byteArrayOf(1)))
        assertEquals(listOf("a 1.jpg Thumbnail", "a 3.jpg Thumbnail"), repository.asked)
        assertIs<FilePreview.Ready>(viewModel.state.value.thumbnailOf(first))
        assertNull(viewModel.state.value.thumbnailOf(second))

        repository.answer("3.jpg", PreviewSize.Thumbnail, Result.failure(IllegalStateException("no")))
        assertSame(FilePreview.Unavailable, viewModel.state.value.thumbnailOf(third))

        // Made already: not asked for again.
        viewModel.want(first)
        assertEquals(2, repository.asked.size)
    }

    @Test
    fun filesWithoutAPictureAreNeverFetched() = runTest {
        val repository = FakePreviews()
        val viewModel = FilePreviewsViewModel(LoadFilePreviewUseCase(repository)).apply { showDevice("a") }
        viewModel.want(photo("a.heic"))
        viewModel.want(photo("notes.txt"))
        assertTrue(repository.asked.isEmpty())
        assertTrue(viewModel.state.value.thumbnails.isEmpty())
    }

    @Test
    fun theViewerShowsTheThumbnailUntilTheLargePictureComes() = runTest {
        val repository = FakePreviews()
        val viewModel = FilePreviewsViewModel(LoadFilePreviewUseCase(repository)).apply { showDevice("a") }
        val picture = photo("1.jpg")
        val thumbnail = byteArrayOf(1)
        viewModel.want(picture)
        repository.answer("1.jpg", PreviewSize.Thumbnail, Result.success(thumbnail))

        viewModel.openViewer(picture)
        with(viewModel.state.value.viewer!!) {
            assertSame(FilePreview.Loading, image)
            assertSame(thumbnail, placeholder)
        }
        repository.answer("1.jpg", PreviewSize.Large, Result.success(byteArrayOf(2)))
        assertIs<FilePreview.Ready>(viewModel.state.value.viewer!!.image)

        viewModel.closeViewer()
        assertNull(viewModel.state.value.viewer)
    }

    @Test
    fun anotherDeviceStartsWithNoPictures() = runTest {
        val repository = FakePreviews()
        val viewModel = FilePreviewsViewModel(LoadFilePreviewUseCase(repository)).apply { showDevice("a") }
        viewModel.want(photo("1.jpg"))
        repository.answer("1.jpg", PreviewSize.Thumbnail, Result.success(byteArrayOf(1)))

        viewModel.showDevice("b")
        assertTrue(viewModel.state.value.thumbnails.isEmpty())
        viewModel.want(photo("1.jpg"))
        assertEquals("b 1.jpg Thumbnail", repository.asked.last())
    }
}
