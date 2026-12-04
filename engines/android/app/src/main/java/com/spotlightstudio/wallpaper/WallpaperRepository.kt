package com.spotlightstudio.wallpaper

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class WallpaperItem(
    val id: Int,
    val title: String,
    val source: String,
    val sourceUrl: String,
    val width: Int,
    val height: Int,
    val tags: String,
    val quality: String
)

data class EngineConfig(
    val intervalMinutes: Long = 60,
    val mode: String = "random", // "random" or "playlist"
    val playlistIds: List<Int> = emptyList(),
    val qualities: Set<String> = setOf("4K / UHD", "FHD (1080p)"),
    val tags: List<String> = emptyList(),
    val target: String = "both" // "home", "lock", "both"
)

class WallpaperRepository(private val context: Context) {

    companion object {
        const val WALLPAPERS_URL =
            "https://raw.githubusercontent.com/KetanDutt/SpotlightStudio/refs/heads/main/data/wallpapers.json"
    }

    private val cacheFile = File(context.cacheDir, "wallpapers.json")

    fun fetchWallpapers(): List<WallpaperItem> {
        val jsonText = try {
            val conn = URL(WALLPAPERS_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.inputStream.bufferedReader().use { it.readText() }.also {
                cacheFile.writeText(it)
            }
        } catch (e: Exception) {
            if (cacheFile.exists()) cacheFile.readText() else throw e
        }

        val arr = JSONArray(jsonText)
        val list = ArrayList<WallpaperItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val url = obj.optString("source_url", "")
            if (url.isNotEmpty()) {
                list.add(
                    WallpaperItem(
                        id = obj.optInt("id"),
                        title = obj.optString("title"),
                        source = obj.optString("source"),
                        sourceUrl = url,
                        width = obj.optInt("width"),
                        height = obj.optInt("height"),
                        tags = obj.optString("tags"),
                        quality = obj.optString("quality")
                    )
                )
            }
        }
        return list
    }

    fun filter(items: List<WallpaperItem>, config: EngineConfig): List<WallpaperItem> {
        return items.filter { item ->
            val qualityOk = config.qualities.isEmpty() || item.quality in config.qualities
            val tagsOk = config.tags.isEmpty() ||
                config.tags.any { t -> item.tags.contains(t, ignoreCase = true) }
            qualityOk && tagsOk
        }
    }

    fun selectNext(pool: List<WallpaperItem>, config: EngineConfig): WallpaperItem? {
        if (pool.isEmpty()) return null
        val prefs = context.getSharedPreferences("spotlight_prefs", Context.MODE_PRIVATE)

        if (config.mode == "playlist" && config.playlistIds.isNotEmpty()) {
            val byId = pool.associateBy { it.id }
            val ordered = config.playlistIds.mapNotNull { byId[it] }
            if (ordered.isNotEmpty()) {
                val nextIdx = (prefs.getInt("playlist_idx", -1) + 1) % ordered.size
                prefs.edit().putInt("playlist_idx", nextIdx).apply()
                return ordered[nextIdx]
            }
        }
        return pool.random()
    }
}
