package com.llunaticsys.llunevie

import com.llunaticsys.llunevie.data.ReaderMemoryBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ReaderMemoryBudgetUnitTest {

    private val mb = 1024L * 1024L

    @Test
    fun smallHeap256MbRespectsQuarterHeapCapAndProportionalDistribution() {
        val budget = ReaderMemoryBudget.calculate(256L * mb)

        assertTrue(budget.totalReaderBitmapKb <= 64 * 1024)
        assertTrue(budget.totalReaderBitmapKb <= ReaderMemoryBudget.MAX_TOTAL_BITMAP_BUDGET_KB)
        assertEquals(17_873, budget.pdfPageBitmapKb)
        assertEquals(11_915, budget.translatedPdfBitmapKb)
        assertEquals(8_936, budget.pdfHighResIllustKb)
        assertEquals(8_936, budget.epubFullResImageKb)
        assertEquals(17_873, budget.epubSnapshotKb)
        assertEquals(65_533, budget.totalReaderBitmapKb)
        assertEquals(32 * 1024 * 1024, budget.coilMemoryCacheBytes)
        assertPositiveAndAtLeastMinimums(budget)
        assertProportionalWeights(budget)
    }

    @Test
    fun mediumHeap512MbCapsAt96MbAnd32MbCoil() {
        val budget = ReaderMemoryBudget.calculate(512L * mb)

        assertTrue(budget.totalReaderBitmapKb <= ReaderMemoryBudget.MAX_TOTAL_BITMAP_BUDGET_KB)
        assertEquals(26_810, budget.pdfPageBitmapKb)
        assertEquals(17_873, budget.translatedPdfBitmapKb)
        assertEquals(13_405, budget.pdfHighResIllustKb)
        assertEquals(13_405, budget.epubFullResImageKb)
        assertEquals(26_810, budget.epubSnapshotKb)
        assertEquals(98_303, budget.totalReaderBitmapKb)
        assertEquals(32 * 1024 * 1024, budget.coilMemoryCacheBytes)
        assertPositiveAndAtLeastMinimums(budget)
        assertProportionalWeights(budget)
    }

    @Test
    fun largeHeap1GbCapsAt96MbAnd32MbCoil() {
        val budget = ReaderMemoryBudget.calculate(1024L * mb)

        assertTrue(budget.totalReaderBitmapKb <= ReaderMemoryBudget.MAX_TOTAL_BITMAP_BUDGET_KB)
        assertEquals(26_810, budget.pdfPageBitmapKb)
        assertEquals(17_873, budget.translatedPdfBitmapKb)
        assertEquals(13_405, budget.pdfHighResIllustKb)
        assertEquals(13_405, budget.epubFullResImageKb)
        assertEquals(26_810, budget.epubSnapshotKb)
        assertEquals(98_303, budget.totalReaderBitmapKb)
        assertEquals(32 * 1024 * 1024, budget.coilMemoryCacheBytes)
        assertPositiveAndAtLeastMinimums(budget)
        assertProportionalWeights(budget)
    }

    @Test
    fun smallAndInvalidHeapsRespectMinimumsAndNeverProduceZeroOrNegativeSizes() {
        val tinyHeaps = listOf(-1L, 0L, 16L * mb)
        for (heapBytes in tinyHeaps) {
            val budget = ReaderMemoryBudget.calculate(heapBytes)
            assertEquals(ReaderMemoryBudget.MIN_PDF_PAGE_BITMAP_KB, budget.pdfPageBitmapKb)
            assertEquals(ReaderMemoryBudget.MIN_TRANSLATED_PDF_BITMAP_KB, budget.translatedPdfBitmapKb)
            assertEquals(ReaderMemoryBudget.MIN_PDF_HIGH_RES_ILLUST_KB, budget.pdfHighResIllustKb)
            assertEquals(ReaderMemoryBudget.MIN_EPUB_FULL_RES_IMAGE_KB, budget.epubFullResImageKb)
            assertEquals(ReaderMemoryBudget.MIN_EPUB_SNAPSHOT_KB, budget.epubSnapshotKb)
            assertEquals(ReaderMemoryBudget.MIN_COIL_MEMORY_CACHE_BYTES, budget.coilMemoryCacheBytes)
            assertPositiveAndAtLeastMinimums(budget)
        }

        val heap64Mb = ReaderMemoryBudget.calculate(64L * mb)
        assertTrue(heap64Mb.totalReaderBitmapKb <= 16 * 1024)
        assertEquals(8 * 1024 * 1024, heap64Mb.coilMemoryCacheBytes)
        assertPositiveAndAtLeastMinimums(heap64Mb)
        assertProportionalWeights(heap64Mb)

        val heap128Mb = ReaderMemoryBudget.calculate(128L * mb)
        assertTrue(heap128Mb.totalReaderBitmapKb <= 32 * 1024)
        assertEquals(16 * 1024 * 1024, heap128Mb.coilMemoryCacheBytes)
        assertPositiveAndAtLeastMinimums(heap128Mb)
        assertProportionalWeights(heap128Mb)
    }

    private fun assertPositiveAndAtLeastMinimums(budget: ReaderMemoryBudget) {
        assertTrue(budget.pdfPageBitmapKb > 0)
        assertTrue(budget.translatedPdfBitmapKb > 0)
        assertTrue(budget.pdfHighResIllustKb > 0)
        assertTrue(budget.epubFullResImageKb > 0)
        assertTrue(budget.epubSnapshotKb > 0)
        assertTrue(budget.coilMemoryCacheBytes > 0)

        assertTrue(budget.pdfPageBitmapKb >= ReaderMemoryBudget.MIN_PDF_PAGE_BITMAP_KB)
        assertTrue(budget.translatedPdfBitmapKb >= ReaderMemoryBudget.MIN_TRANSLATED_PDF_BITMAP_KB)
        assertTrue(budget.pdfHighResIllustKb >= ReaderMemoryBudget.MIN_PDF_HIGH_RES_ILLUST_KB)
        assertTrue(budget.epubFullResImageKb >= ReaderMemoryBudget.MIN_EPUB_FULL_RES_IMAGE_KB)
        assertTrue(budget.epubSnapshotKb >= ReaderMemoryBudget.MIN_EPUB_SNAPSHOT_KB)
        assertTrue(budget.coilMemoryCacheBytes >= ReaderMemoryBudget.MIN_COIL_MEMORY_CACHE_BYTES)
    }

    private fun assertProportionalWeights(budget: ReaderMemoryBudget) {
        val total = budget.totalReaderBitmapKb.toDouble()
        val weightTotal = ReaderMemoryBudget.TOTAL_WEIGHT.toDouble()
        val tolerance = 0.002

        assertTrue(abs(budget.pdfPageBitmapKb / total - ReaderMemoryBudget.WEIGHT_PDF_PAGE_BITMAP / weightTotal) < tolerance)
        assertTrue(abs(budget.translatedPdfBitmapKb / total - ReaderMemoryBudget.WEIGHT_TRANSLATED_PDF_BITMAP / weightTotal) < tolerance)
        assertTrue(abs(budget.pdfHighResIllustKb / total - ReaderMemoryBudget.WEIGHT_PDF_HIGH_RES_ILLUST / weightTotal) < tolerance)
        assertTrue(abs(budget.epubFullResImageKb / total - ReaderMemoryBudget.WEIGHT_EPUB_FULL_RES_IMAGE / weightTotal) < tolerance)
        assertTrue(abs(budget.epubSnapshotKb / total - ReaderMemoryBudget.WEIGHT_EPUB_SNAPSHOT / weightTotal) < tolerance)
    }
}
