package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.XlsxVerificationWorkbookRepository
import com.accord.hhtransfer.domain.model.VerificationSheet
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class XlsxVerificationWorkbookRepositoryTest {
    private val workbooks = XlsxVerificationWorkbookRepository()
    private val dir: File = Files.createTempDirectory("verification").toFile().apply { deleteOnExit() }

    private val rows = listOf(
        VerificationSheet.HEADER,
        listOf("SN2", "Unit <2> & co", "t2", "FAILED", "BIST", "Not checked", "3.1.0", "Not checked", "Not checked", "FAILED: couldn't run"),
        listOf("SN1", "Unit 1", "t1", "PASSED", "", "Not checked", "3.1.0", "Not checked", "All 3 present", "Healthy"),
    )

    @Test
    fun noFileIsNoRows() = runBlocking<Unit> {
        assertNull(workbooks.read(File(dir, "none.xlsx").path).getOrThrow())
    }

    @Test
    fun whatIsWrittenReadsBackAndFailedCellsCarryTheRedStyle() = runBlocking<Unit> {
        val file = File(dir, "results.xlsx")
        workbooks.write(file.path, rows).getOrThrow()

        assertEquals(rows, workbooks.read(file.path).getOrThrow())
        val sheet = ZipFile(file).use { zip -> zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).readBytes().decodeToString() }
        assertTrue(sheet.contains("""<c r="D2" t="inlineStr" s="2">"""), "Result FAILED is red")
        assertTrue(sheet.contains("""<c r="J2" t="inlineStr" s="2">"""), "a failed check is red")
        assertTrue(sheet.contains("""<c r="D3" t="inlineStr">"""), "PASSED isn't")
        assertTrue(sheet.contains("""<c r="A1" t="inlineStr" s="1">"""), "the header has its own style")
        assertTrue(File(dir, ".results.xlsx.part").exists().not())
    }

    @Test
    fun aFileThatIsNoWorkbookFailsToRead() = runBlocking<Unit> {
        val file = File(dir, "notes.xlsx").apply { writeText("not a workbook") }
        assertTrue(workbooks.read(file.path).isFailure)
    }
}
