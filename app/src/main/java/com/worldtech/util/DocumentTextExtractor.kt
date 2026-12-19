package com.worldtech.util

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

object DocumentTextExtractor {
    private const val MAX_ENTRIES = 200
    private const val MAX_UNCOMPRESSED_BYTES = 2 * 1024 * 1024 // 2 MB zip-bomb safety cap
    private const val MAX_OUTPUT_CHARS = 50_000

    private val textExtensions = setOf(
        "txt", "csv", "md", "markdown", "json", "xml", "yaml", "yml",
        "kt", "java", "py", "js", "ts", "tsx", "jsx", "html", "htm",
        "css", "sql", "sh", "log", "tex"
    )

    fun isOfficeOrTextDocument(displayName: String, mimeType: String): Boolean {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in textExtensions || ext in setOf("docx", "xlsx", "pptx")) return true
        return mimeType.startsWith("text/") ||
            mimeType == "application/json" ||
            mimeType == "application/xml" ||
            mimeType.contains("wordprocessingml") ||
            mimeType.contains("spreadsheetml") ||
            mimeType.contains("presentationml")
    }

    fun extractText(displayName: String, mimeType: String, bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)

        return when {
            ext == "docx" || mimeType.contains("wordprocessingml") -> extractDocx(bytes)
            ext == "xlsx" || mimeType.contains("spreadsheetml") -> extractXlsx(bytes)
            ext == "pptx" || mimeType.contains("presentationml") -> extractPptx(bytes)
            ext in textExtensions || mimeType.startsWith("text/") ||
                mimeType == "application/json" || mimeType == "application/xml" -> {
                String(bytes, StandardCharsets.UTF_8)
                    .replace("\u0000", "")
                    .trim()
                    .take(MAX_OUTPUT_CHARS)
                    .ifBlank { null }
            }
            else -> null
        }
    }

    private fun extractDocx(bytes: ByteArray): String? {
        val entries = readSafeZipEntries(bytes) { name ->
            name == "word/document.xml" || name.startsWith("word/header") || name.startsWith("word/footer")
        }
        val docBytes = entries["word/document.xml"] ?: return null
        val text = extractXmlTextByParagraphTag(docBytes, paragraphTag = "p", textTag = "t")
        return text.trim().take(MAX_OUTPUT_CHARS).ifBlank { null }
    }

    private fun extractPptx(bytes: ByteArray): String? {
        val entries = readSafeZipEntries(bytes) { name ->
            name.startsWith("ppt/slides/slide") && name.endsWith(".xml")
        }
        if (entries.isEmpty()) return null
        val sortedKeys = entries.keys.sortedBy { key ->
            Regex("""slide(\d+)\.xml""").find(key)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
        }
        val out = StringBuilder()
        sortedKeys.forEachIndexed { idx, key ->
            val slideBytes = entries[key] ?: return@forEachIndexed
            val slideText = extractXmlTextByParagraphTag(slideBytes, paragraphTag = "p", textTag = "t").trim()
            if (slideText.isNotBlank()) {
                out.appendLine("--- Slide ${idx + 1} ---")
                out.appendLine(slideText)
                out.appendLine()
            }
        }
        return out.toString().trim().take(MAX_OUTPUT_CHARS).ifBlank { null }
    }

    private fun extractXlsx(bytes: ByteArray): String? {
        val entries = readSafeZipEntries(bytes) { name ->
            name == "xl/sharedStrings.xml" || (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetKeys = entries.keys
            .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedBy { key ->
                Regex("""sheet(\d+)\.xml""").find(key)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
            }
        if (sheetKeys.isEmpty()) return null

        val out = StringBuilder()
        sheetKeys.forEachIndexed { idx, key ->
            val sheetBytes = entries[key] ?: return@forEachIndexed
            val sheetRows = parseWorksheetRows(sheetBytes, sharedStrings)
            if (sheetRows.isNotEmpty()) {
                out.appendLine("--- Sheet ${idx + 1} ---")
                sheetRows.take(300).forEach { row -> out.appendLine(row.joinToString("\t")) }
                out.appendLine()
            }
        }
        return out.toString().trim().take(MAX_OUTPUT_CHARS).ifBlank { null }
    }

    private fun readSafeZipEntries(
        bytes: ByteArray,
        entryFilter: (String) -> Boolean
    ): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        var totalBytes = 0
        var entryCount = 0

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ENTRIES) break
                val name = entry.name
                val isSafePath = !name.contains("..") && !name.startsWith("/") && !name.contains("\\")
                if (!entry.isDirectory && isSafePath && entryFilter(name)) {
                    val buf = ByteArrayOutputStream()
                    val chunk = ByteArray(4096)
                    while (true) {
                        val read = zis.read(chunk)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_UNCOMPRESSED_BYTES) {
                            return result
                        }
                        buf.write(chunk, 0, read)
                    }
                    result[name] = buf.toByteArray()
                }
                zis.closeEntry()
            }
        }
        return result
    }

    private fun extractXmlTextByParagraphTag(
        xmlBytes: ByteArray,
        paragraphTag: String,
        textTag: String
    ): String {
        val parser = newSafeParser(ByteArrayInputStream(xmlBytes))
        val out = StringBuilder()
        val lineBuf = StringBuilder()
        var insideText = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val localName = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (localName == textTag) {
                        insideText = true
                    } else if (localName == "tab") {
                        lineBuf.append('\t')
                    } else if (localName == "br") {
                        lineBuf.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideText) {
                        lineBuf.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (localName == textTag) {
                        insideText = false
                    } else if (localName == paragraphTag) {
                        val line = lineBuf.toString().trimEnd()
                        if (line.isNotEmpty()) {
                            out.appendLine(line)
                        }
                        lineBuf.setLength(0)
                    }
                }
            }
            if (out.length >= MAX_OUTPUT_CHARS) break
            event = parser.next()
        }
        val leftover = lineBuf.toString().trim()
        if (leftover.isNotEmpty() && out.length < MAX_OUTPUT_CHARS) {
            out.appendLine(leftover)
        }
        return out.toString()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val parser = newSafeParser(ByteArrayInputStream(xmlBytes))
        val strings = mutableListOf<String>()
        val current = StringBuilder()
        var inSi = false
        var inT = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val localName = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (localName == "si") {
                        inSi = true
                        current.setLength(0)
                    } else if (inSi && localName == "t") {
                        inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    if (localName == "t") {
                        inT = false
                    } else if (localName == "si") {
                        inSi = false
                        strings.add(current.toString())
                        if (strings.size >= 10_000) break
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetRows(
        xmlBytes: ByteArray,
        sharedStrings: List<String>
    ): List<List<String>> {
        val parser = newSafeParser(ByteArrayInputStream(xmlBytes))
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inValue = false
        var inInlineText = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val localName = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> when (localName) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        valueBuf.setLength(0)
                    }
                    "v" -> {
                        inValue = true
                        valueBuf.setLength(0)
                    }
                    "t" -> {
                        if (cellType == "inlineStr") {
                            inInlineText = true
                            valueBuf.setLength(0)
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) valueBuf.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (localName) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val rawVal = valueBuf.toString()
                        val resolved = when (cellType) {
                            "s" -> rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: rawVal
                            "b" -> if (rawVal == "1") "TRUE" else "FALSE"
                            else -> rawVal
                        }
                        if (resolved.isNotBlank()) {
                            currentRow.add(resolved)
                        }
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) rows.add(currentRow)
                        if (rows.size >= 300) break
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun newSafeParser(stream: InputStream): XmlPullParser {
        return Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            runCatching { setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
            runCatching { setFeature(XmlPullParser.FEATURE_VALIDATION, false) }
            setInput(stream, "UTF-8")
        }
    }
}
