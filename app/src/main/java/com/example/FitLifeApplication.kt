package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Application entry point configuring Coil image decoding so bitmaps never trigger
 * missing-rendernode hardware buffer failures on software-rendered environments
 * while remaining fast and memory-cached on physical devices.
 */
class FitLifeApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .allowHardware(false)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("fitlife_image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .build()
    }
}
