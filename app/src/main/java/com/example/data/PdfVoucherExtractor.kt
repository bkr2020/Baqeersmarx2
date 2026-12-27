package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.Inflater

data class ExtractedCodesResult(
    val fileName: String,
    val rawTextLength: Int,
    val uniqueCodes: List<String>,
    val inFileDuplicates: Int
)

object PdfVoucherExtractor {

    private var pdfBoxInitialized = false

    private val COMMON_NOISE_WORDS = setOf(
        "VOUCHER", "VOUCHERS", "HOTSPOT", "WIFI", "PASSWORD", "USERNAME", "USER",
        "PASS", "CODE", "CODES", "LOGIN", "PROFILE", "HOURS", "HOUR", "WEEKLY",
        "DAILY", "PLAN", "PRICE", "VALID", "EXPIRES", "EXPIRE", "DURATION",
        "BAQEER", "SMARTX", "STORE", "TOTAL", "LIMIT", "DATA", "TIME", "PAGE",
        "DATE", "SERIAL", "NUMBER", "BATCH", "ADMIN", "AGENT", "STATUS", "ACTIVE",
        "HTTP", "HTTPS", "WWW", "COM", "NET", "ORG", "PRINTED", "POWERED", "BY",
        "MIKROTIK", "ROUTER", "ACCESS", "CONNECT", "NETWORK", "SPEED", "MBPS",
        "UNLIMITED", "SESSION", "UPTIME", "BYTES", "DOWNLOAD", "UPLOAD", "SUPPORT",
        "SERVICE", "CUSTOMER", "THANKS", "THANK", "YOU", "WELCOME", "INSTRUCTIONS",
        "KODE", "ZONE"
    )

    // Matches voucher codes: alphanumeric tokens with optional hyphens, 6-24 chars
    private val VOUCHER_PATTERN = Regex("""\b([A-Za-z0-9][A-Za-z0-9\-]{4,23}[A-Za-z0-9])\b""")
    private val STREAM_REGEX = Regex("""stream\r?\n(.*?)\r?\nendstream""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val BFCHAR_BLOCK = Regex("""beginbfchar(.*?)endbfchar""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val BFRANGE_BLOCK = Regex("""beginbfrange(.*?)endbfrange""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val HEX_PAIR = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""")
    private val HEX_TRIPLE = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""")
    private val TJ_HEX = Regex("""<([0-9A-Fa-f]+)>\s*Tj""")
    private val TJ_STR = Regex("""\(([^()\\]*(?:\\.[^()\\]*)*)\)\s*Tj""")
    private val TJ_ARRAY = Regex("""\[(.*?)]\s*TJ""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val ARRAY_HEX = Regex("""<([0-9A-Fa-f]+)>""")
    private val ARRAY_STR = Regex("""\(([^()\\]*(?:\\.[^()\\]*)*)\)""")

    fun ensureInitialized(context: Context) {
        if (!pdfBoxInitialized) {
            try {
                PDFBoxResourceLoader.init(context.applicationContext)
                pdfBoxInitialized = true
            } catch (_: Exception) {
                // Continue safely; fast stream parser + plain-text fallback still work
            }
        }
    }

    fun getFileName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else null
            } ?: uri.lastPathSegment ?: "vouchers.pdf"
        } catch (_: Exception) {
            "vouchers.pdf"
        }.take(150)
    }

    fun extractFromUri(
        context: Context,
        uri: Uri,
        onProgress: (String) -> Unit = {}
    ): Result<ExtractedCodesResult> = runCatching {
        val fileName = getFileName(context, uri)
        val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
        val isPdf = mimeType.contains("pdf") || fileName.lowercase(Locale.ROOT).endsWith(".pdf")

        if (!isPdf) {
            onProgress("Reading text file...")
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: error("Unable to read selected file.")
            return@runCatching extractFromRawText(text, fileName)
        }

        // Fast path: pure-Kotlin FlateDecode + ToUnicode CMap stream parser.
        // Handles 12-page 10,000+ object Chrome/Skia Mikhmon PDFs in ~50ms without parsing StructTreeRoot.
        onProgress("Reading PDF voucher streams...")
        val pdfBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open selected PDF file.")

        val fastResult = extractFromPdfBytesFast(pdfBytes, fileName)
        if (fastResult.uniqueCodes.isNotEmpty()) {
            return@runCatching fastResult
        }

        // Fallback path: PdfBox-Android with temp-file memory & sortByPosition=false for speed
        onProgress("Deep-scanning PDF with fallback reader...")
        ensureInitialized(context)
        val fallbackText = java.io.ByteArrayInputStream(pdfBytes).use { input ->
            PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = false
                }
                val sb = StringBuilder()
                val totalPages = doc.numberOfPages
                for (page in 1..totalPages) {
                    if (totalPages > 1) {
                        onProgress("Scanning page $page of $totalPages...")
                    }
                    stripper.startPage = page
                    stripper.endPage = page
                    sb.append(stripper.getText(doc)).append('\n')
                }
                sb.toString()
            }
        }
        extractFromRawText(fallbackText, fileName)
    }

    /**
     * Ultra-fast pure-Kotlin PDF content stream & /ToUnicode CMap extractor.
     * Avoids loading thousands of /StructTreeRoot accessibility objects produced by Chrome/Skia PDF print.
     */
    fun extractFromPdfBytesFast(pdfBytes: ByteArray, fileName: String): ExtractedCodesResult {
        val latin = String(pdfBytes, Charsets.ISO_8859_1)
        val decompressedStreams = mutableListOf<String>()
        val cmaps = mutableListOf<Map<String, String>>()

        for (match in STREAM_REGEX.findAll(latin)) {
            val rawStream = match.groupValues[1]
            val inflated = tryInflate(rawStream.toByteArray(Charsets.ISO_8859_1)) ?: rawStream
            if (inflated.contains("beginbfchar") || inflated.contains("beginbfrange")) {
                val parsed = parseToUnicodeCMap(inflated)
                if (parsed.isNotEmpty()) cmaps.add(parsed)
            } else if (inflated.contains("BT") && (inflated.contains("Tj") || inflated.contains("TJ"))) {
                decompressedStreams.add(inflated)
            }
        }

        val collectedText = StringBuilder()
        for (content in decompressedStreams) {
            // 1. Plain ASCII literal strings: (67862455) Tj
            for (m in TJ_STR.findAll(content)) {
                val decoded = unescapePdfLiteral(m.groupValues[1])
                if (decoded.isNotBlank()) collectedText.append(decoded).append(' ')
            }
            // 2. Hex CID strings: <001A001B...> Tj decoded with every discovered /ToUnicode CMap
            for (m in TJ_HEX.findAll(content)) {
                val hex = m.groupValues[1]
                appendDecodedHex(hex, cmaps, collectedText)
            }
            // 3. TJ arrays: [(abc) -10 (def)] TJ or [<0013> 10 <0014>] TJ
            for (arr in TJ_ARRAY.findAll(content)) {
                val body = arr.groupValues[1]
                val strBuf = StringBuilder()
                for (sm in ARRAY_STR.findAll(body)) {
                    strBuf.append(unescapePdfLiteral(sm.groupValues[1]))
                }
                if (strBuf.isNotBlank()) collectedText.append(strBuf).append(' ')

                val hexBuf = StringBuilder()
                for (hm in ARRAY_HEX.findAll(body)) {
                    hexBuf.append(hm.groupValues[1])
                }
                if (hexBuf.isNotEmpty()) {
                    appendDecodedHex(hexBuf.toString(), cmaps, collectedText)
                }
            }
            collectedText.append('\n')
        }

        return extractFromRawText(collectedText.toString(), fileName)
    }

    private fun appendDecodedHex(
        hex: String,
        cmaps: List<Map<String, String>>,
        out: StringBuilder
    ) {
        if (hex.isEmpty()) return
        if (cmaps.isNotEmpty() && hex.length % 4 == 0) {
            for (cmap in cmaps) {
                val sb = StringBuilder()
                var matchedCount = 0
                var totalChunks = 0
                var idx = 0
                while (idx + 4 <= hex.length) {
                    val key = hex.substring(idx, idx + 4).uppercase(Locale.ROOT)
                    val ch = cmap[key]
                    if (ch != null) {
                        sb.append(ch)
                        matchedCount++
                    }
                    totalChunks++
                    idx += 4
                }
                // Only accept decode when this CMap actually owns the glyphs of this string
                if (totalChunks > 0 && matchedCount == totalChunks) {
                    val candidate = sb.toString().trim()
                    if (candidate.isNotBlank()) {
                        out.append(candidate).append(' ')
                    }
                }
            }
        } else if (hex.length % 2 == 0) {
            // Try plain ASCII/UTF-8 hex bytes fallback
            val bytes = ByteArray(hex.length / 2)
            var ok = true
            for (i in bytes.indices) {
                val b = hex.substring(i * 2, i * 2 + 2).toIntOrNull(16)
                if (b == null) {
                    ok = false
                    break
                }
                bytes[i] = b.toByte()
            }
            if (ok) {
                val ascii = String(bytes, Charsets.ISO_8859_1).trim()
                if (ascii.all { it.code in 32..126 } && ascii.isNotBlank()) {
                    out.append(ascii).append(' ')
                }
            }
        }
    }

    private fun parseToUnicodeCMap(cmapText: String): Map<String, String> {
        val map = HashMap<String, String>()
        for (block in BFCHAR_BLOCK.findAll(cmapText)) {
            for (m in HEX_PAIR.findAll(block.groupValues[1])) {
                val cid = m.groupValues[1].uppercase(Locale.ROOT).padStart(4, '0')
                val uni = hexToUtf16String(m.groupValues[2])
                if (uni.isNotEmpty()) map[cid] = uni
            }
        }
        for (block in BFRANGE_BLOCK.findAll(cmapText)) {
            for (m in HEX_TRIPLE.findAll(block.groupValues[1])) {
                val start = m.groupValues[1].toIntOrNull(16) ?: continue
                val end = m.groupValues[2].toIntOrNull(16) ?: continue
                val uniStart = m.groupValues[3].toIntOrNull(16) ?: continue
                if (end < start || end - start > 1024) continue
                for (offset in 0..(end - start)) {
                    val cid = "%04X".format(Locale.ROOT, start + offset)
                    map[cid] = (uniStart + offset).toChar().toString()
                }
            }
        }
        return map
    }

    private fun hexToUtf16String(hex: String): String {
        if (hex.isEmpty() || hex.length % 2 != 0) return ""
        val bytes = ByteArray(hex.length / 2)
        for (i in bytes.indices) {
            bytes[i] = hex.substring(i * 2, i * 2 + 2).toIntOrNull(16)?.toByte() ?: return ""
        }
        return if (bytes.size >= 2) {
            String(bytes, Charsets.UTF_16BE)
        } else {
            String(bytes, Charsets.ISO_8859_1)
        }
    }

    private fun unescapePdfLiteral(raw: String): String =
        raw.replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
            .replace("\\n", " ")
            .replace("\\r", " ")
            .replace("\\t", " ")

    private fun tryInflate(input: ByteArray): String? {
        if (input.isEmpty()) return null
        val inflater = Inflater()
        return try {
            inflater.setInput(input)
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var loops = 0
            while (!inflater.finished() && loops < 1000) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buffer, 0, count)
                }
                loops++
            }
            if (out.size() == 0) null else String(out.toByteArray(), Charsets.ISO_8859_1)
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    fun extractFromRawText(rawText: String, fileName: String = "manual_import.txt"): ExtractedCodesResult {
        val seen = LinkedHashSet<String>()
        var duplicates = 0

        for (match in VOUCHER_PATTERN.findAll(rawText)) {
            val token = match.value.trim().uppercase(Locale.ROOT)
            if (isLikelyVoucherCode(token)) {
                if (!seen.add(token)) {
                    duplicates++
                }
            }
        }

        return ExtractedCodesResult(
            fileName = fileName.take(150),
            rawTextLength = rawText.length,
            uniqueCodes = seen.toList(),
            inFileDuplicates = duplicates
        )
    }

    fun isLikelyVoucherCode(raw: String): Boolean {
        if (raw.length < 6 || raw.length > 24) return false
        if (raw in COMMON_NOISE_WORDS) return false
        if (raw.all { it == '-' }) return false
        // Skip pure dates or clock strings like 2026-12-26 or 12-00-00
        if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(raw)) return false
        if (Regex("""^\d{2}-\d{2}-\d{4}$""").matches(raw)) return false
        if (raw.startsWith("-") || raw.endsWith("-") || raw.contains("--")) return false

        val hasDigit = raw.any { it.isDigit() }
        val hasLetter = raw.any { it.isLetter() }
        val hasHyphen = raw.contains('-')

        // Accept: alphanumeric mix, hyphenated code, or pure numeric PIN (6-16 digits, e.g. 67862455)
        return (hasDigit && hasLetter) ||
            (hasHyphen && (hasDigit || hasLetter) && raw.length >= 7) ||
            (raw.all { it.isDigit() } && raw.length in 6..16)
    }

    /**
     * Generates a deterministic, Firestore-safe document ID for any voucher code.
     * Enforces uniqueness at the database primary-key level so duplicates can never be inserted.
     */
    fun deterministicVoucherDocId(code: String): String {
        val normalized = code.trim().uppercase(Locale.ROOT)
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { "%02x".format(it) }
        return "v_$hex"
    }
}
