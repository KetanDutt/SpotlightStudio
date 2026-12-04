package com.spotlightstudio.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

class WallpaperWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val repo = WallpaperRepository(applicationContext)
            val prefs = applicationContext.getSharedPreferences("spotlight_prefs", Context.MODE_PRIVATE)
            val qualityPref = prefs.getString("quality_filter", "ALL") ?: "ALL"
            val qualities = when (qualityPref) {
                "4K" -> setOf("4K / UHD")
                "FHD" -> setOf("FHD (1080p)")
                else -> setOf("4K / UHD", "FHD (1080p)")
            }
            val config = EngineConfig(
                intervalMinutes = prefs.getLong("interval_minutes", 60L),
                qualities = qualities,
                target = prefs.getString("target_screen", "both") ?: "both"
            )
            val pool = repo.filter(repo.fetchWallpapers(), config)
            val chosen = repo.selectNext(pool, config) ?: return@withContext Result.failure()

            val wm = WallpaperManager.getInstance(applicationContext)
            URL(chosen.sourceUrl).openStream().use { stream ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val flag = when (config.target) {
                        "home" -> WallpaperManager.FLAG_SYSTEM
                        "lock" -> WallpaperManager.FLAG_LOCK
                        else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    }
                    wm.setStream(stream, null, true, flag)
                } else {
                    wm.setStream(stream)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
