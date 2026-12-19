package com.offlineshare.utils

import android.util.LruCache
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Process-memory LRU caches. Cleared under memory pressure or manual clear.
 */
object MemoryCache {

    data class Entry<T>(val value: T, val expiresAt: Long)

    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 16).toInt().coerceIn(512, 4096)

    private val infoCache = object : LruCache<String, Entry<Any>>(maxKb / 4) {
        override fun sizeOf(key: String, value: Entry<Any>): Int =
            (key.length + 64).coerceAtLeast(16)
    }

    private val blobCache = object : LruCache<String, Entry<ByteArray>>(maxKb / 2) {
        override fun sizeOf(key: String, value: Entry<ByteArray>): Int =
            (value.value.size / 1024).coerceAtLeast(1)
    }

    private val hits = AtomicInteger(0)
    private val misses = AtomicInteger(0)
    private val lastTrim = AtomicLong(0)

    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: String): T? {
        val e = infoCache.get(key) ?: run {
            misses.incrementAndGet()
            return null
        }
        if (e.expiresAt < System.currentTimeMillis()) {
            infoCache.remove(key)
            misses.incrementAndGet()
            return null
        }
        hits.incrementAndGet()
        return e.value as? T
    }

    fun put(key: String, value: Any, ttlMs: Long = 5_000L) {
        infoCache.put(key, Entry(value, System.currentTimeMillis() + ttlMs.coerceAtLeast(500L)))
    }

    fun getBytes(key: String): ByteArray? {
        val e = blobCache.get(key) ?: return null
        if (e.expiresAt < System.currentTimeMillis()) {
            blobCache.remove(key)
            return null
        }
        return e.value
    }

    fun putBytes(key: String, value: ByteArray, ttlMs: Long = 30_000L) {
        if (value.size > 2 * 1024 * 1024) return // skip huge
        blobCache.put(key, Entry(value, System.currentTimeMillis() + ttlMs))
    }

    fun clear() {
        infoCache.evictAll()
        blobCache.evictAll()
    }

    /** Soft trim — keep ~half. */
    fun trim() {
        infoCache.trimToSize(infoCache.maxSize() / 2)
        blobCache.trimToSize(blobCache.maxSize() / 2)
        lastTrim.set(System.currentTimeMillis())
    }

    fun stats(): String =
        "hits=${hits.get()} misses=${misses.get()} info=${infoCache.size()}/${infoCache.maxSize()} blob=${blobCache.size()}/${blobCache.maxSize()}"
}
