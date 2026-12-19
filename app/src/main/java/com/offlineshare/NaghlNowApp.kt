package com.offlineshare

import android.app.Application
import android.util.Log
import com.offlineshare.utils.AppLog
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.Level
import com.offlineshare.utils.LocaleHelper

class NaghlNowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try { com.offlineshare.utils.LocalDb.get(this).purgeExpiredNetworkCache() } catch (_: Exception) {}
        AppLog.init(this)
        LocaleHelper.applyFromPrefs(this)
        initFfmpeg()
    }

    private fun initFfmpeg() {
        try {
            // Less log spam → less main-thread/logcat overhead
            FFmpegKitConfig.setLogLevel(Level.AV_LOG_ERROR)
            // Keep few sessions in memory
            FFmpegKitConfig.setSessionHistorySize(3)
            AppLog.i(AppLog.Cat.MEDIA, "FFmpegKit configured for low overhead")
        } catch (e: Exception) {
            AppLog.w(AppLog.Cat.MEDIA, "FFmpegKit config skipped: ${e.message}", e)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            try { com.offlineshare.utils.MemoryCache.trim() } catch (_: Exception) {}
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
            try { com.offlineshare.utils.MemoryCache.clear() } catch (_: Exception) {}
        }
    }
}
