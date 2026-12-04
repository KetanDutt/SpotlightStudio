package com.spotlightstudio.tv

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.widget.ImageView
import org.json.JSONArray
import java.io.File
import java.net.URL
import java.util.concurrent.Executors

class SpotlightDreamService : DreamService() {

    companion object {
        private const val WALLPAPERS_URL =
            "https://raw.githubusercontent.com/KetanDutt/SpotlightStudio/refs/heads/main/data/wallpapers.json"
        private const val INTERVAL_MS = 30_000L // 30 seconds default
    }

    private lateinit var imageView: ImageView
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pool: List<String> = emptyList()
    private var running = false

    private val rotateRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            loadNextWallpaper()
            mainHandler.postDelayed(this, INTERVAL_MS)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        setContentView(imageView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        running = true
        executor.execute {
            pool = fetchFilteredUrls()
            mainHandler.post(rotateRunnable)
        }
    }

    override fun onDreamingStopped() {
        running = false
        mainHandler.removeCallbacks(rotateRunnable)
        super.onDreamingStopped()
    }

    private fun fetchFilteredUrls(): List<String> {
        val cacheFile = File(cacheDir, "wallpapers.json")
        val jsonText = try {
            URL(WALLPAPERS_URL).readText().also { cacheFile.writeText(it) }
        } catch (e: Exception) {
            if (cacheFile.exists()) cacheFile.readText() else "[]"
        }
        val arr = JSONArray(jsonText)
        val urls = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val width = obj.optInt("width")
            val height = obj.optInt("height")
            val quality = obj.optString("quality")
            val url = obj.optString("source_url")
            if (url.isNotEmpty() && width >= height && (quality == "4K / UHD" || quality == "FHD (1080p)")) {
                urls.add(url)
            }
        }
        return urls
    }

    private fun loadNextWallpaper() {
        if (pool.isEmpty()) return
        val url = pool.random()
        executor.execute {
            try {
                val bmp = URL(url).openStream().use { BitmapFactory.decodeStream(it) }
                if (bmp != null && running) {
                    mainHandler.post {
                        imageView.alpha = 0f
                        imageView.setImageBitmap(bmp)
                        imageView.animate().alpha(1f).setDuration(600L).start()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
