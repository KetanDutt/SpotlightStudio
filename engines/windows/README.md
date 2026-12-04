# SpotlightStudio — Windows Wallpaper Engine

Lightweight Python engine for Windows that fetches `wallpapers.json`, filters by quality/tags/source, and rotates your desktop wallpaper via `SystemParametersInfoW`.

## Usage

1. Edit `config.json` to set `interval_minutes`, `mode` (`"random"` or `"playlist"`), `quality`, `tags`, etc.
2. Run once:
   ```powershell
   python wallpaper_engine.py --once
   ```
3. Or run continuously in the background:
   ```powershell
   python wallpaper_engine.py --daemon
   ```
4. Or register a Windows Task Scheduler job:
   ```powershell
   .\install_task.ps1 -IntervalMinutes 30
   ```
