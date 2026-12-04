package com.spotlightstudio.wallpaper

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("spotlight_prefs", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "SpotlightStudio"
            textSize = 22f
            setPadding(0, 0, 0, 24)
        }

        val qualityLabel = TextView(this).apply { text = "Quality Filter" }
        val qualityOptions = listOf("ALL", "4K", "FHD")
        val qualitySpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, qualityOptions)
            val saved = prefs.getString("quality_filter", "ALL")
            setSelection(qualityOptions.indexOf(saved).coerceAtLeast(0))
        }

        val intervalLabel = TextView(this).apply {
            text = "Rotation Interval"
            setPadding(0, 24, 0, 0)
        }
        val intervalOptions = listOf(15L, 30L, 60L, 180L, 720L, 1440L)
        val intervalLabels = listOf("15 minutes", "30 minutes", "1 hour", "3 hours", "12 hours", "24 hours")
        val intervalSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, intervalLabels)
            val saved = prefs.getLong("interval_minutes", 60L)
            setSelection(intervalOptions.indexOf(saved).coerceAtLeast(2))
        }

        val applyNowBtn = Button(this).apply {
            text = "Apply Next Wallpaper Now"
            setOnClickListener {
                prefs.edit()
                    .putString("quality_filter", qualityOptions[qualitySpinner.selectedItemPosition])
                    .apply()
                WorkManager.getInstance(this@MainActivity)
                    .enqueue(OneTimeWorkRequestBuilder<WallpaperWorker>().build())
                Toast.makeText(this@MainActivity, "Applying wallpaper...", Toast.LENGTH_SHORT).show()
            }
        }

        val scheduleBtn = Button(this).apply {
            text = "Enable Auto-Rotate"
            setOnClickListener {
                val intervalMin = intervalOptions[intervalSpinner.selectedItemPosition]
                prefs.edit()
                    .putString("quality_filter", qualityOptions[qualitySpinner.selectedItemPosition])
                    .putLong("interval_minutes", intervalMin)
                    .apply()

                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val req = PeriodicWorkRequestBuilder<WallpaperWorker>(intervalMin, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                    "spotlight_wallpaper_rotation",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    req
                )
                Toast.makeText(this@MainActivity, "Scheduled every $intervalMin min", Toast.LENGTH_SHORT).show()
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop Auto-Rotate"
            setOnClickListener {
                WorkManager.getInstance(this@MainActivity).cancelUniqueWork("spotlight_wallpaper_rotation")
                Toast.makeText(this@MainActivity, "Auto-rotation stopped", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(qualityLabel)
        layout.addView(qualitySpinner)
        layout.addView(intervalLabel)
        layout.addView(intervalSpinner)
        layout.addView(applyNowBtn)
        layout.addView(scheduleBtn)
        layout.addView(stopBtn)
        setContentView(layout)
    }
}
