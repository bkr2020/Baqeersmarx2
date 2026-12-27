package com.example

import com.example.data.MobileNetwork
import com.example.data.PdfVoucherExtractor
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoucherExtractorTest {

    @Test
    fun extractsUniqueCodesAndRemovesNoiseAndDuplicates() {
        val sample = """
            BAQEER SMARTX WIFI VOUCHER STORE
            PLAN: 14 HOURS HOTSPOT
            DATE: 2026-12-26
            SX14-8829A   SX14-9910B
            SX14-8829A   48291038
            INVALID   PASSWORD   USERNAME
            77382910   WK168-44ZX
        """.trimIndent()

        val result = PdfVoucherExtractor.extractFromRawText(sample, "test_sheet.pdf")
        assertEquals(1, result.inFileDuplicates)
        assertTrue(result.uniqueCodes.contains("SX14-8829A"))
        assertTrue(result.uniqueCodes.contains("SX14-9910B"))
        assertTrue(result.uniqueCodes.contains("48291038"))
        assertTrue(result.uniqueCodes.contains("77382910"))
        assertTrue(result.uniqueCodes.contains("WK168-44ZX"))
        assertTrue(!result.uniqueCodes.contains("PASSWORD"))
        assertTrue(!result.uniqueCodes.contains("2026-12-26"))
    }

    @Test
    fun deterministicDocIdsPreventDuplicateKeys() {
        val id1 = PdfVoucherExtractor.deterministicVoucherDocId("sx14-8829a")
        val id2 = PdfVoucherExtractor.deterministicVoucherDocId("  SX14-8829A  ")
        val id3 = PdfVoucherExtractor.deterministicVoucherDocId("SX14-8829B")
        assertEquals(id1, id2)
        assertNotEquals(id1, id3)
        assertTrue(id1.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
    }

    @Test
    fun fastPdfExtractorReadsAll500VouchersFromUserSamplePdf() {
        val candidates = listOf(
            File("../public/assets/aistudio/Voucher-IBS_WIFI_ZONE-WEEKLY-vc-127-12.17.26-_6da88dbb.pdf"),
            File("public/assets/aistudio/Voucher-IBS_WIFI_ZONE-WEEKLY-vc-127-12.17.26-_6da88dbb.pdf")
        )
        val pdfFile = candidates.firstOrNull { it.exists() }
        assertTrue("Sample PDF not found in workspace", pdfFile != null)
        val bytes = pdfFile!!.readBytes()
        val result = PdfVoucherExtractor.extractFromPdfBytesFast(bytes, pdfFile.name)
        assertEquals(500, result.uniqueCodes.size)
        assertTrue(result.uniqueCodes.contains("67862455"))
        assertTrue(result.uniqueCodes.contains("24648839"))
    }

    @Test
    fun detectsNigerianMobileNetworksByPrefix() {
        assertEquals(MobileNetwork.MTN, MobileNetwork.detectFromPhone("08031234567"))
        assertEquals(MobileNetwork.AIRTEL, MobileNetwork.detectFromPhone("08021234567"))
        assertEquals(MobileNetwork.GLO, MobileNetwork.detectFromPhone("08051234567"))
        assertEquals(MobileNetwork.NINE_MOBILE, MobileNetwork.detectFromPhone("08091234567"))
        assertEquals(MobileNetwork.MTN, MobileNetwork.detectFromPhone("+2348031234567"))
    }
}

