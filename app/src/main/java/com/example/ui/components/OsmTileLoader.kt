package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight OpenStreetMap raster tile loader with memory + disk caching.
 * Works online with real street/city maps and fails silently offline so the vector
 * India/Karnataka outline and NGO pins remain fully interactive.
 */
class OsmTileLoader(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "osm_tiles").apply {
        mkdirs()
    }

    private val memoryCache = object : LruCache<String, ImageBitmap>(72) {}
    private val failedKeys = mutableSetOf<String>()
    private val downloadSemaphore = Semaphore(4)

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun getCached(z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "$z/$x/$y"
        return memoryCache.get(key)
    }

    suspend fun loadTile(z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "$z/$x/$y"
        memoryCache.get(key)?.let { return it }
        synchronized(failedKeys) {
            if (key in failedKeys) return null
        }

        return withContext(Dispatchers.IO) {
            val diskFile = File(cacheDir, "${z}_${x}_${y}.png")
            if (diskFile.exists() && diskFile.length() > 0L) {
                val bmp = runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()
                if (bmp != null) {
                    val img = bmp.asImageBitmap()
                    memoryCache.put(key, img)
                    return@withContext img
                }
            }

            downloadSemaphore.withPermit {
                memoryCache.get(key)?.let { return@withPermit it }
                val url = "https://tile.openstreetmap.org/$z/$x/$y.png"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "NGOConnectIndia/1.0 (https://ngoconnect.app)")
                    .build()
                runCatching {
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            synchronized(failedKeys) { failedKeys.add(key) }
                            return@withPermit null
                        }
                        val bytes = response.body?.bytes() ?: return@withPermit null
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withPermit null
                        runCatching { diskFile.writeBytes(bytes) }
                        val img = bmp.asImageBitmap()
                        memoryCache.put(key, img)
                        img
                    }
                }.getOrElse {
                    synchronized(failedKeys) { failedKeys.add(key) }
                    null
                }
            }
        }
    }

    fun clearTransientFailures() {
        synchronized(failedKeys) { failedKeys.clear() }
    }
}
