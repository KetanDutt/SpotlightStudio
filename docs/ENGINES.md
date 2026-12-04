# Multi-Platform Wallpaper Engines

`SpotlightStudio` includes standalone, lightweight wallpaper engines under `engines/` that fetch `https://raw.githubusercontent.com/KetanDutt/SpotlightStudio/refs/heads/main/data/wallpapers.json`, filter by quality/tags/source, and rotate wallpapers on a customizable schedule.

| Platform | Location | Mechanism |
|---|---|---|
| **Windows** | `engines/windows/` | Python + `SystemParametersInfoW` + Task Scheduler (`install_task.ps1`) |
| **Android Mobile** | `engines/android/` | Kotlin + `WorkManager` + `WallpaperManager` (Home / Lock / Both) |
| **Android TV & Fire TV** | `engines/android-tv/` | Kotlin `DreamService` screensaver for landscape 4K/FHD wallpapers |
| **Roku** | `engines/roku/` | BrightScript + SceneGraph screensaver channel (`FetchTask` + `Timer`) |

See each folder's `README.md` for build and installation instructions.
