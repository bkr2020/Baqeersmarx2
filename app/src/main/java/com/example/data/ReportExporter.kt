package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportSnapshot(
    val period: ReportPeriod,
    val generatedAtLabel: String,
    val totalStock: Int,
    val availableStock: Int,
    val assignedStock: Int,
    val workingCount: Int,
    val defectiveCount: Int,
    val approvedRequests: Int,
    val rejectedRequests: Int,
    val pendingRequests: Int,
    val planBreakdown: List<PlanReportRow>,
    val recentAssignments: List<AssignmentReportRow>
)

data class PlanReportRow(
    val planName: String,
    val available: Int,
    val assigned: Int,
    val working: Int,
    val defective: Int,
    val unitPrice: Double,
    val currency: String
)

data class AssignmentReportRow(
    val dateKey: String,
    val agentName: String,
    val planName: String,
    val quantity: Long,
    val eventType: String,
    val details: String
)

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun timestampSlug(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    fun exportPdf(context: Context, snapshot: ReportSnapshot): Result<File> = runCatching {
        val file = File(
            reportsDir(context),
            "baqeer_smartx_${snapshot.period.name.lowercase(Locale.ROOT)}_${timestampSlug()}.pdf"
        )
        val doc = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842

        val navyPaint = Paint().apply { color = Color.rgb(7, 13, 27); style = Paint.Style.FILL }
        val cardPaint = Paint().apply { color = Color.rgb(19, 32, 58); style = Paint.Style.FILL }
        val goldPaint = Paint().apply { color = Color.rgb(212, 175, 55); style = Paint.Style.FILL }
        val altRowPaint = Paint().apply { color = Color.rgb(245, 247, 250); style = Paint.Style.FILL }
        val borderPaint = Paint().apply {
            color = Color.rgb(210, 218, 228)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 213, 120)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 195, 215)
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 18, 34)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 213, 120)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 35, 52)
            textSize = 9f
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 202, 218)
            textSize = 8.5f
        }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        // Header banner
        c.drawRect(0f, 0f, pageWidth.toFloat(), 112f, navyPaint)
        c.drawRect(0f, 108f, pageWidth.toFloat(), 112f, goldPaint)
        c.drawText("BAQEER SMARTX WIFI VOUCHER STORE", 32f, 44f, titlePaint)
        c.drawText("${snapshot.period.label.uppercase(Locale.US)} EXECUTIVE REPORT", 32f, 66f, subtitlePaint)
        c.drawText("Generated: ${snapshot.generatedAtLabel}", 32f, 88f, mutedWhitePaint)

        // KPI Row
        val kpis = listOf(
            "TOTAL STOCK" to snapshot.totalStock.toString(),
            "AVAILABLE" to snapshot.availableStock.toString(),
            "ASSIGNED" to snapshot.assignedStock.toString(),
            "WORKING" to snapshot.workingCount.toString(),
            "DEFECTIVE" to snapshot.defectiveCount.toString()
        )
        val cardGap = 8f
        val margin = 32f
        val availW = pageWidth - margin * 2 - cardGap * (kpis.size - 1)
        val cardW = availW / kpis.size
        kpis.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (cardW + cardGap)
            c.drawRoundRect(RectF(left, 130f, left + cardW, 188f), 8f, 8f, cardPaint)
            c.drawText(value, left + 12f, 160f, kpiValuePaint)
            c.drawText(label, left + 12f, 176f, kpiLabelPaint)
        }

        // Request Summary Strip
        var y = 214f
        c.drawText("Request Workflow Summary", margin, y, sectionPaint)
        y += 12f
        c.drawText(
            "Approved: ${snapshot.approvedRequests}   |   Pending: ${snapshot.pendingRequests}   |   Rejected: ${snapshot.rejectedRequests}",
            margin,
            y + 12f,
            bodyCellPaint
        )
        y += 34f

        // Plan Inventory Table
        c.drawText("Inventory Breakdown by Voucher Plan", margin, y, sectionPaint)
        y += 12f
        c.drawRect(margin, y, pageWidth - margin, y + 24f, navyPaint)
        c.drawText("PLAN", margin + 8f, y + 15f, headerCellPaint)
        c.drawText("AVAILABLE", margin + 180f, y + 15f, headerCellPaint)
        c.drawText("ASSIGNED", margin + 260f, y + 15f, headerCellPaint)
        c.drawText("WORKING", margin + 340f, y + 15f, headerCellPaint)
        c.drawText("DEFECTIVE", margin + 415f, y + 15f, headerCellPaint)
        c.drawText("PRICE", margin + 485f, y + 15f, headerCellPaint)
        y += 24f

        snapshot.planBreakdown.forEachIndexed { i, row ->
            if (i % 2 == 1) c.drawRect(margin, y, pageWidth - margin, y + 22f, altRowPaint)
            c.drawRect(margin, y, pageWidth - margin, y + 22f, borderPaint)
            c.drawText(row.planName.take(26), margin + 8f, y + 14f, bodyCellPaint)
            c.drawText(row.available.toString(), margin + 180f, y + 14f, bodyCellPaint)
            c.drawText(row.assigned.toString(), margin + 260f, y + 14f, bodyCellPaint)
            c.drawText(row.working.toString(), margin + 340f, y + 14f, bodyCellPaint)
            c.drawText(row.defective.toString(), margin + 415f, y + 14f, bodyCellPaint)
            c.drawText("${row.currency} %.2f".format(row.unitPrice), margin + 485f, y + 14f, bodyCellPaint)
            y += 22f
        }

        // Assignment History Table
        y += 24f
        c.drawText("Recent Assignment & Activity Log (${snapshot.period.label})", margin, y, sectionPaint)
        y += 12f
        c.drawRect(margin, y, pageWidth - margin, y + 24f, navyPaint)
        c.drawText("DATE", margin + 8f, y + 15f, headerCellPaint)
        c.drawText("AGENT", margin + 82f, y + 15f, headerCellPaint)
        c.drawText("PLAN", margin + 195f, y + 15f, headerCellPaint)
        c.drawText("QTY", margin + 295f, y + 15f, headerCellPaint)
        c.drawText("EVENT", margin + 335f, y + 15f, headerCellPaint)
        y += 24f

        val maxRowsPage1 = ((pageHeight - 50f - y) / 20f).toInt().coerceAtLeast(1)
        val rows = snapshot.recentAssignments.take(maxRowsPage1)
        if (rows.isEmpty()) {
            c.drawText("No assignment events recorded in this reporting window.", margin + 8f, y + 14f, bodyCellPaint)
        } else {
            rows.forEachIndexed { i, row ->
                if (i % 2 == 1) c.drawRect(margin, y, pageWidth - margin, y + 20f, altRowPaint)
                c.drawRect(margin, y, pageWidth - margin, y + 20f, borderPaint)
                c.drawText(row.dateKey, margin + 8f, y + 13f, bodyCellPaint)
                c.drawText(row.agentName.ifBlank { "-" }.take(18), margin + 82f, y + 13f, bodyCellPaint)
                c.drawText(row.planName.take(15), margin + 195f, y + 13f, bodyCellPaint)
                c.drawText(row.quantity.toString(), margin + 295f, y + 13f, bodyCellPaint)
                c.drawText(row.eventType.replace("_", " ").take(26), margin + 335f, y + 13f, bodyCellPaint)
                y += 20f
            }
        }

        // Footer
        c.drawText(
            "Confidential • Baqeer SmartX WiFi Voucher Management System",
            margin,
            pageHeight - 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 8.5f }
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    /**
     * Generates a genuine OOXML Excel (.xlsx) workbook with zero external bloat dependencies.
     */
    fun exportExcelXlsx(context: Context, snapshot: ReportSnapshot): Result<File> = runCatching {
        val file = File(
            reportsDir(context),
            "baqeer_smartx_${snapshot.period.name.lowercase(Locale.ROOT)}_${timestampSlug()}.xlsx"
        )

        val sheet1Rows = buildList {
            add(listOf("BAQEER SMARTX WIFI VOUCHER STORE - ${snapshot.period.label.uppercase(Locale.US)} REPORT"))
            add(listOf("Generated At", snapshot.generatedAtLabel))
            add(emptyList())
            add(listOf("Metric", "Value"))
            add(listOf("Total Stock", snapshot.totalStock.toString()))
            add(listOf("Available Stock", snapshot.availableStock.toString()))
            add(listOf("Assigned Stock", snapshot.assignedStock.toString()))
            add(listOf("Marked Working", snapshot.workingCount.toString()))
            add(listOf("Marked Not Working", snapshot.defectiveCount.toString()))
            add(listOf("Approved Requests", snapshot.approvedRequests.toString()))
            add(listOf("Pending Requests", snapshot.pendingRequests.toString()))
            add(listOf("Rejected Requests", snapshot.rejectedRequests.toString()))
            add(emptyList())
            add(listOf("Plan Name", "Available", "Assigned", "Working", "Not Working", "Unit Price", "Currency"))
            snapshot.planBreakdown.forEach { r ->
                add(listOf(r.planName, r.available.toString(), r.assigned.toString(), r.working.toString(), r.defective.toString(), "%.2f".format(r.unitPrice), r.currency))
            }
            add(emptyList())
            add(listOf("Date", "Agent", "Plan", "Quantity", "Event Type", "Details"))
            snapshot.recentAssignments.forEach { a ->
                add(listOf(a.dateKey, a.agentName, a.planName, a.quantity.toString(), a.eventType, a.details))
            }
        }

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun putXml(entryName: String, content: String) {
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>""".trimIndent()
            )

            putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>""".trimIndent()
            )

            putXml(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="SmartX Report" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>""".trimIndent()
            )

            putXml(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>""".trimIndent()
            )

            val sheetXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                sheet1Rows.forEachIndexed { rowIdx, cells ->
                    val rNum = rowIdx + 1
                    append("""<row r="$rNum">""")
                    cells.forEachIndexed { colIdx, value ->
                        val ref = "${columnLetter(colIdx)}$rNum"
                        val escaped = xmlEscape(value)
                        val asNumber = value.toDoubleOrNull()
                        if (asNumber != null && !value.startsWith("0") && value.length < 12) {
                            append("""<c r="$ref"><v>$value</v></c>""")
                        } else {
                            append("""<c r="$ref" t="inlineStr"><is><t>$escaped</t></is></c>""")
                        }
                    }
                    append("""</row>""")
                }
                append("""</sheetData></worksheet>""")
            }
            putXml("xl/worksheets/sheet1.xml", sheetXml)
        }

        file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun columnLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A'.code + (i % 26)).toChar())
            i = (i / 26) - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
