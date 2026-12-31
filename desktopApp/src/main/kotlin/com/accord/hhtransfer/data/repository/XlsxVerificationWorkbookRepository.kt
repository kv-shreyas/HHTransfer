package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.VerificationSheet
import com.accord.hhtransfer.domain.repository.VerificationWorkbookRepository
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * Verification results as an Excel workbook (.xlsx) of one sheet: the header bold and frozen, with
 * filters, and each failed cell ([VerificationSheet.isFailed]) filled red, as Excel's "Bad" style. It
 * reads back a workbook it wrote, also once saved again by Excel (its shared strings).
 */
class XlsxVerificationWorkbookRepository : VerificationWorkbookRepository {

    override suspend fun read(path: String): Result<List<List<String>>?> = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext Result.success(null)
        try {
            Result.success(ZipFile(file).use(::rowsOf))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Invalid(ValidationProblem.WorkbookUnreadable(file.name)))
        }
    }

    override suspend fun write(path: String, rows: List<List<String>>): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val target = File(path).absoluteFile.apply { parentFile?.mkdirs() }
            // Written next to it first, so a failed write leaves the file as it was.
            val partial = File(target.parentFile, ".${target.name}.part")
            ZipOutputStream(partial.outputStream().buffered()).use { zip ->
                parts(rows).forEach { (name, xml) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(xml.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
            Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }

    // ---- Writing

    private fun parts(rows: List<List<String>>): List<Pair<String, String>> = listOf(
        "[Content_Types].xml" to """$XML_HEAD<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
            """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
            """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
            "</Types>",
        "_rels/.rels" to """$XML_HEAD<Relationships xmlns="$PACKAGE_RELS">""" +
            """<Relationship Id="rId1" Type="$OFFICE_RELS/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
        "xl/workbook.xml" to """$XML_HEAD<workbook xmlns="$MAIN" xmlns:r="$OFFICE_RELS">""" +
            """<sheets><sheet name="$SHEET_NAME" sheetId="1" r:id="rId1"/></sheets>""" +
            """<definedNames><definedName name="_xlnm._FilterDatabase" localSheetId="0" hidden="1">'$SHEET_NAME'!${range(rows)}</definedName></definedNames>""" +
            "</workbook>",
        "xl/_rels/workbook.xml.rels" to """$XML_HEAD<Relationships xmlns="$PACKAGE_RELS">""" +
            """<Relationship Id="rId1" Type="$OFFICE_RELS/worksheet" Target="worksheets/sheet1.xml"/>""" +
            """<Relationship Id="rId2" Type="$OFFICE_RELS/styles" Target="styles.xml"/></Relationships>""",
        "xl/styles.xml" to STYLES,
        "xl/worksheets/sheet1.xml" to sheet(rows),
    )

    private fun sheet(rows: List<List<String>>): String = buildString {
        append("""$XML_HEAD<worksheet xmlns="$MAIN">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("<cols>")
        columnsOf(rows).forEachIndexed { i, width -> append("""<col min="${i + 1}" max="${i + 1}" width="$width" customWidth="1"/>""") }
        append("</cols><sheetData>")
        rows.forEachIndexed { r, row ->
            append("""<row r="${r + 1}">""")
            row.forEachIndexed { c, text ->
                val style = when {
                    r == 0 -> HEADER_STYLE
                    VerificationSheet.isFailed(c, text) -> FAILED_STYLE
                    else -> 0
                }
                append("""<c r="${cell(c, r)}" t="inlineStr"""")
                if (style != 0) append(""" s="$style"""")
                append("><is><t xml:space=\"preserve\">").append(escape(text)).append("</t></is></c>")
            }
            append("</row>")
        }
        append("</sheetData>")
        append("""<autoFilter ref="${range(rows)}"/>""")
        append("</worksheet>")
    }

    /** Each column wide enough for its longest text, within reason. */
    private fun columnsOf(rows: List<List<String>>): List<Int> {
        val columns = rows.maxOfOrNull { it.size } ?: 0
        return (0 until columns).map { c -> (rows.maxOf { it.getOrNull(c)?.length ?: 0 } + 3).coerceIn(10, 60) }
    }

    private fun range(rows: List<List<String>>): String {
        val columns = (rows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
        return "A1:${cell(columns - 1, rows.size.coerceAtLeast(1) - 1)}"
    }

    // ---- Reading

    private fun rowsOf(zip: ZipFile): List<List<String>> {
        val shared = zip.getEntry("xl/sharedStrings.xml")?.let { entry ->
            elements(document(zip, entry.name), "si").map { textOf(it) }
        }.orEmpty()
        val sheet = document(zip, "xl/worksheets/sheet1.xml")
        return elements(sheet, "row").map { row ->
            val cells = sortedMapOf<Int, String>()
            elements(row, "c").forEachIndexed { i, c ->
                val column = c.getAttribute("r").takeIf { it.isNotEmpty() }?.let(::columnOf) ?: i
                val value = elements(c, "v").firstOrNull()?.textContent.orEmpty()
                cells[column] = when (c.getAttribute("t")) {
                    "s" -> shared.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
                    "inlineStr" -> elements(c, "is").firstOrNull()?.let(::textOf).orEmpty()
                    else -> value
                }
            }
            val last = cells.keys.maxOrNull() ?: -1
            (0..last).map { cells[it].orEmpty() }
        }
    }

    private fun document(zip: ZipFile, name: String): Element {
        val entry = zip.getEntry(name) ?: error("$name is missing")
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            // A workbook is data: no DOCTYPE, no outside entities.
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        return zip.getInputStream(entry).use { factory.newDocumentBuilder().parse(it).documentElement }
    }

    /** A string item's text: its own <t>, or its runs' <t>s joined (phonetic hints left out). */
    private fun textOf(item: Element): String =
        elements(item, "t").filterNot { it.parentNode?.localName == "rPh" }.joinToString("") { it.textContent }

    private fun elements(parent: Element, name: String): List<Element> {
        val nodes = parent.getElementsByTagNameNS("*", name)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }.filter { it.nodeType == Node.ELEMENT_NODE }
    }

    private companion object {
        const val SHEET_NAME = "Verification"
        const val HEADER_STYLE = 1
        const val FAILED_STYLE = 2
        const val XML_HEAD = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        const val MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        const val PACKAGE_RELS = "http://schemas.openxmlformats.org/package/2006/relationships"
        const val OFFICE_RELS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

        /** 0 plain; 1 the header, bold on grey; 2 a failure, dark red on light red (Excel's "Bad"). */
        const val STYLES = XML_HEAD + """<styleSheet xmlns="$MAIN">""" +
            """<fonts count="3"><font><sz val="11"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><color rgb="FF9C0006"/><name val="Calibri"/></font></fonts>""" +
            """<fills count="4"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FFD9D9D9"/><bgColor indexed="64"/></patternFill></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FFFFC7CE"/><bgColor indexed="64"/></patternFill></fill></fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
            """<xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>""" +
            """<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""" +
            "</styleSheet>"

        /** A1-style reference of zero-based [column] and [row]. */
        fun cell(column: Int, row: Int): String = letters(column) + (row + 1)

        fun letters(column: Int): String {
            var n = column + 1
            val out = StringBuilder()
            while (n > 0) {
                val rem = (n - 1) % 26
                out.insert(0, 'A' + rem)
                n = (n - 1) / 26
            }
            return out.toString()
        }

        /** Zero-based column of an A1-style reference such as "C7". */
        fun columnOf(reference: String): Int =
            reference.takeWhile { it.isLetter() }.uppercase().fold(0) { acc, ch -> acc * 26 + (ch - 'A' + 1) } - 1

        /** [text] as XML character data; characters XML can't hold are dropped. */
        fun escape(text: String): String = buildString {
            text.forEach { ch ->
                when {
                    ch == '&' -> append("&amp;")
                    ch == '<' -> append("&lt;")
                    ch == '>' -> append("&gt;")
                    ch == '\t' || ch == '\n' || ch == '\r' || ch >= ' ' -> append(ch)
                }
            }
        }
    }
}
