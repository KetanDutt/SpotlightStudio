# SpotlightStudio — Android Mobile Wallpaper Engine

Kotlin Android app using `WorkManager` + `WallpaperManager` to fetch `wallpapers.json`, filter by quality/tags, and rotate Home & Lock screen wallpapers on a schedule.

## Setup
1. Open `engines/android/` in Android Studio.
2. Add `androidx.work:work-runtime-ktx:2.9.0` to your `app/build.gradle.kts` dependencies.
3. Build and install on your Android device, then tap **Enable Auto-Rotate**.
