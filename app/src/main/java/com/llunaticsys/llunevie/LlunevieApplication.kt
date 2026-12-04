package com.llunaticsys.llunevie

import android.app.Application
import android.content.ComponentCallbacks2
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.llunaticsys.llunevie.data.ReaderMemoryBudget
import com.llunaticsys.llunevie.data.local.LlunevieDatabase
import com.llunaticsys.llunevie.data.local.ShelfEntity
import com.llunaticsys.llunevie.data.local.UserPreferencesRepository
import com.llunaticsys.llunevie.data.parser.EpubNativeParser
import com.llunaticsys.llunevie.data.parser.PdfNativeRenderer
import com.llunaticsys.llunevie.data.remote.MultiBookApiRepository
import com.llunaticsys.llunevie.ui.reader.clearEpubSnapshotCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LlunevieApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var coilImageLoader: ImageLoader? = null

    val database: LlunevieDatabase by lazy { LlunevieDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val apiRepository: MultiBookApiRepository by lazy { MultiBookApiRepository() }

    override fun newImageLoader(): ImageLoader {
        val budget = ReaderMemoryBudget.current()
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(budget.coilMemoryCacheBytes)
                    .build()
            }
            .build()
            .also { coilImageLoader = it }
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            val existing = database.dao().getAllShelvesOnce()
            if (existing.isEmpty()) {
                database.dao().upsertShelf(ShelfEntity(name = "eReader", sortOrder = 0, isDefault = true))
                database.dao().upsertShelf(ShelfEntity(name = "Koleksi Fisik", sortOrder = 1, isDefault = true))
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                val evictAll = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                PdfNativeRenderer.clearMemoryCaches(evictPageBitmaps = evictAll)
                EpubNativeParser.clearMemoryCaches()
                clearEpubSnapshotCache(evictAll = evictAll)
                if (evictAll) {
                    PdfNativeRenderer.closeCachedDoc()
                    coilImageLoader?.memoryCache?.clear()
                } else {
                    coilImageLoader?.memoryCache?.trimMemory(level)
                }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> {
                PdfNativeRenderer.trimMemoryCaches()
                EpubNativeParser.trimMemoryCaches()
                clearEpubSnapshotCache(evictAll = false)
                coilImageLoader?.memoryCache?.trimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        PdfNativeRenderer.clearMemoryCaches(evictPageBitmaps = true)
        EpubNativeParser.clearMemoryCaches()
        clearEpubSnapshotCache(evictAll = true)
        PdfNativeRenderer.closeCachedDoc()
        coilImageLoader?.memoryCache?.clear()
    }
}
