package com.llunaticsys.llunevie.data

/**
 * Heap-aware memory budget for reader bitmap LRU caches and Coil's memory cache.
 * Reader cache sizes are in kilobytes to match Android LruCache sizeOf accounting.
 */
data class ReaderMemoryBudget(
    val pdfPageBitmapKb: Int,
    val translatedPdfBitmapKb: Int,
    val pdfHighResIllustKb: Int,
    val epubFullResImageKb: Int,
    val epubSnapshotKb: Int,
    val coilMemoryCacheBytes: Int
) {
    val totalReaderBitmapKb: Int
        get() = pdfPageBitmapKb +
            translatedPdfBitmapKb +
            pdfHighResIllustKb +
            epubFullResImageKb +
            epubSnapshotKb

    companion object {
        const val BYTES_PER_KB = 1024L
        const val KB_PER_MB = 1024

        const val WEIGHT_PDF_PAGE_BITMAP = 48
        const val WEIGHT_TRANSLATED_PDF_BITMAP = 32
        const val WEIGHT_PDF_HIGH_RES_ILLUST = 24
        const val WEIGHT_EPUB_FULL_RES_IMAGE = 24
        const val WEIGHT_EPUB_SNAPSHOT = 48
        const val TOTAL_WEIGHT = WEIGHT_PDF_PAGE_BITMAP +
            WEIGHT_TRANSLATED_PDF_BITMAP +
            WEIGHT_PDF_HIGH_RES_ILLUST +
            WEIGHT_EPUB_FULL_RES_IMAGE +
            WEIGHT_EPUB_SNAPSHOT

        const val MAX_TOTAL_BITMAP_BUDGET_KB = 96 * KB_PER_MB

        // Proportional minimums (64 KB per weight unit; 11 MB total) keep small-heap devices functional.
        const val MIN_PDF_PAGE_BITMAP_KB = 3 * KB_PER_MB
        const val MIN_TRANSLATED_PDF_BITMAP_KB = 2 * KB_PER_MB
        const val MIN_PDF_HIGH_RES_ILLUST_KB = 1536
        const val MIN_EPUB_FULL_RES_IMAGE_KB = 1536
        const val MIN_EPUB_SNAPSHOT_KB = 3 * KB_PER_MB
        const val MIN_TOTAL_BITMAP_BUDGET_KB = MIN_PDF_PAGE_BITMAP_KB +
            MIN_TRANSLATED_PDF_BITMAP_KB +
            MIN_PDF_HIGH_RES_ILLUST_KB +
            MIN_EPUB_FULL_RES_IMAGE_KB +
            MIN_EPUB_SNAPSHOT_KB

        const val MIN_COIL_MEMORY_CACHE_BYTES = 4 * KB_PER_MB * 1024
        const val MAX_COIL_MEMORY_CACHE_BYTES = 32 * KB_PER_MB * 1024

        private val runtimeBudget: ReaderMemoryBudget by lazy {
            calculate(Runtime.getRuntime().maxMemory())
        }

        fun current(): ReaderMemoryBudget = runtimeBudget

        fun calculate(maxHeapBytes: Long): ReaderMemoryBudget {
            val safeHeapBytes = maxHeapBytes.coerceAtLeast(0L)
            val quarterHeapKb = (safeHeapBytes / 4L) / BYTES_PER_KB
            val totalBitmapBudgetKb = quarterHeapKb
                .coerceIn(MIN_TOTAL_BITMAP_BUDGET_KB.toLong(), MAX_TOTAL_BITMAP_BUDGET_KB.toLong())
                .toInt()

            val pdfPageBitmapKb = ((totalBitmapBudgetKb.toLong() * WEIGHT_PDF_PAGE_BITMAP) / TOTAL_WEIGHT)
                .toInt()
                .coerceAtLeast(MIN_PDF_PAGE_BITMAP_KB)
            val translatedPdfBitmapKb = ((totalBitmapBudgetKb.toLong() * WEIGHT_TRANSLATED_PDF_BITMAP) / TOTAL_WEIGHT)
                .toInt()
                .coerceAtLeast(MIN_TRANSLATED_PDF_BITMAP_KB)
            val pdfHighResIllustKb = ((totalBitmapBudgetKb.toLong() * WEIGHT_PDF_HIGH_RES_ILLUST) / TOTAL_WEIGHT)
                .toInt()
                .coerceAtLeast(MIN_PDF_HIGH_RES_ILLUST_KB)
            val epubFullResImageKb = ((totalBitmapBudgetKb.toLong() * WEIGHT_EPUB_FULL_RES_IMAGE) / TOTAL_WEIGHT)
                .toInt()
                .coerceAtLeast(MIN_EPUB_FULL_RES_IMAGE_KB)
            val epubSnapshotKb = ((totalBitmapBudgetKb.toLong() * WEIGHT_EPUB_SNAPSHOT) / TOTAL_WEIGHT)
                .toInt()
                .coerceAtLeast(MIN_EPUB_SNAPSHOT_KB)

            val eighthHeapBytes = safeHeapBytes / 8L
            val coilMemoryCacheBytes = eighthHeapBytes
                .coerceIn(MIN_COIL_MEMORY_CACHE_BYTES.toLong(), MAX_COIL_MEMORY_CACHE_BYTES.toLong())
                .toInt()

            return ReaderMemoryBudget(
                pdfPageBitmapKb = pdfPageBitmapKb,
                translatedPdfBitmapKb = translatedPdfBitmapKb,
                pdfHighResIllustKb = pdfHighResIllustKb,
                epubFullResImageKb = epubFullResImageKb,
                epubSnapshotKb = epubSnapshotKb,
                coilMemoryCacheBytes = coilMemoryCacheBytes
            )
        }
    }
}
