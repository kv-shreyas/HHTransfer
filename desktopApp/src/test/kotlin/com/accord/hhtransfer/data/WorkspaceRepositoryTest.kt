package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.FileLocalWorkspaceRepository
import com.accord.hhtransfer.domain.model.HostError
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class WorkspaceRepositoryTest {

    private val repository = FileLocalWorkspaceRepository()
    private val root = createTempDirectory("hhtransfer-ws").toFile()

    @Test
    fun copyIntoBringsAFolderAcrossAndReplacesSameNamedFiles() = runBlocking<Unit> {
        val source = File(root, "north").apply { mkdirs() }
        File(source, "a.map").writeText("new")
        File(source, "z1").mkdirs()
        File(source, "z1/b.map").writeText("tile")
        val target = File(root, "ws/maps/vector")
        File(target, "north").mkdirs()
        File(target, "north/a.map").writeText("old")

        assertTrue(repository.copyInto(source.path, target.path).isSuccess)
        assertEquals("new", File(target, "north/a.map").readText())
        assertEquals("tile", File(target, "north/z1/b.map").readText())

        val folder = repository.readFolder(File(target, "north").path).getOrThrow()
        assertEquals(setOf("" to "a.map", "z1" to "b.map"), folder.files.map { it.relativeDirectory to it.name }.toSet())
        assertEquals(7L, folder.sizeBytes)
    }

    @Test
    fun copyingAFolderIntoItselfIsRefused() = runBlocking<Unit> {
        val source = File(root, "ws").apply { mkdirs() }
        val error = repository.copyInto(source.path, File(source, "maps").path).exceptionOrNull()
        assertIs<HostError.InvalidInput>(error)
    }
}
