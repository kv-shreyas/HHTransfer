package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.data.preview.ImageThumbnails
import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PreviewSize
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.repository.RemotePreviewRepository
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pictures of a device's photos. The photo is fetched once into [directory], made into every
 * [PreviewSize] there, and thrown away; the pictures stay, named after the device, path, size and
 * date, so a changed photo gets new ones. Old pictures are cleared out once per run.
 */
class CachedRemotePreviewRepository internal constructor(
    private val links: DeviceLinks,
    private val directory: File,
    private val thumbnails: ImageThumbnails,
) : RemotePreviewRepository {

    constructor(links: DeviceLinks, directory: File) : this(links, directory, ImageThumbnails())

    @Volatile private var pruned = false

    override fun canPreview(fileName: String): Boolean = FileKind.extensionOf(fileName) in thumbnails.readableExtensions

    override suspend fun preview(deviceId: String, file: RemoteFile, size: PreviewSize): Result<ByteArray> = sdkResult {
        val cached = cacheFile(deviceId, file, size)
        // Touched when read, so the pictures looked at most recently are the ones kept.
        withContext(Dispatchers.IO) { if (cached.isFile) cached.readBytes().also { cached.setLastModified(System.currentTimeMillis()) } else null }
            ?: run {
                val original = fetch(deviceId, file)
                withContext(Dispatchers.IO) { store(deviceId, file, original) }
                withContext(Dispatchers.IO) { cached.readBytes() }
            }
    }

    /** Fetches [file] into a folder of its own (the SDK keeps the device's name for it) and reads it in. */
    private suspend fun fetch(deviceId: String, file: RemoteFile): ByteArray {
        val incoming = File(directory, "incoming/${UUID.randomUUID()}")
        try {
            withContext(Dispatchers.IO) { incoming.mkdirs() }
            val fetched = links.call(deviceId, "preview ${file.path}", timeoutMs = FETCH_TIMEOUT_MS) { fetchFile(file.path, incoming) }
            val local = File(incoming, file.name)
            if (!fetched || !local.isFile) throw HostError.OperationFailed("preview ${file.name}")
            return withContext(Dispatchers.IO) { local.readBytes() }
        } finally {
            withContext(Dispatchers.IO) { incoming.deleteRecursively() }
        }
    }

    private fun store(deviceId: String, file: RemoteFile, original: ByteArray) {
        prune()
        val sizes = PreviewSize.entries
        val pictures = thumbnails.make(original, sizes.map { it.maxPixels })
            ?: throw HostError.InvalidInput("${file.name} is not a picture this computer can read.")
        sizes.forEach { size ->
            val target = cacheFile(deviceId, file, size)
            target.parentFile.mkdirs()
            // Written beside it, then moved, so a half-written picture is never read.
            val partial = File(target.parentFile, target.name + ".part")
            partial.writeBytes(pictures.getValue(size.maxPixels))
            if (!partial.renameTo(target)) {
                target.delete()
                partial.renameTo(target)
            }
        }
    }

    private fun cacheFile(deviceId: String, file: RemoteFile, size: PreviewSize): File {
        val key = "$deviceId|${file.path}|${file.sizeBytes}|${file.lastModifiedEpochMs}"
        val hash = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(directory, "${hash.take(40)}-${size.name.lowercase()}.jpg")
    }

    /** Once a run: drops pictures not looked at for a month, then the oldest while there are too many. */
    private fun prune() {
        if (pruned) return
        pruned = true
        runCatching {
            File(directory, "incoming").deleteRecursively()
            val now = System.currentTimeMillis()
            val pictures = directory.listFiles { f -> f.isFile }.orEmpty().sortedByDescending { it.lastModified() }
            var kept = 0L
            pictures.forEach { picture ->
                if (now - picture.lastModified() > MAX_AGE_MS || kept + picture.length() > MAX_TOTAL_BYTES) picture.delete() else kept += picture.length()
            }
        }
    }

    private companion object {
        /** A photo of up to 25 MB comes over well inside this; a device that stalls is given up on. */
        const val FETCH_TIMEOUT_MS = 90_000L
        const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
        const val MAX_TOTAL_BYTES = 300L * 1024 * 1024
    }
}
