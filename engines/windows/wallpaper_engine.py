import ctypes
import json
import os
import random
import sys
import time
import urllib.request
from pathlib import Path
from typing import Any, Dict, List, Optional

WALLPAPERS_URL = "https://raw.githubusercontent.com/KetanDutt/SpotlightStudio/refs/heads/main/data/wallpapers.json"
SPI_SETDESKWALLPAPER = 0x0014
SPIF_UPDATEINIFILE = 0x01
SPIF_SENDCHANGE = 0x02

APP_DIR = Path(os.environ.get("LOCALAPPDATA", Path.home())) / "SpotlightStudio"
CACHE_DIR = APP_DIR / "cache"
STATE_FILE = APP_DIR / "state.json"
DEFAULT_CONFIG_PATH = Path(__file__).parent / "config.json"


def load_json(path: Path, default: Any) -> Any:
    if path.exists():
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    return default


def save_json(path: Path, data: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def fetch_wallpapers(force: bool = False) -> List[Dict[str, Any]]:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    cache_file = CACHE_DIR / "wallpapers.json"
    meta_file = CACHE_DIR / "wallpapers.meta.json"
    meta = load_json(meta_file, {})

    req = urllib.request.Request(WALLPAPERS_URL, headers={"User-Agent": "SpotlightStudio-Windows/1.0"})
    if not force and cache_file.exists():
        if meta.get("etag"):
            req.add_header("If-None-Match", meta["etag"])
        if meta.get("last_modified"):
            req.add_header("If-Modified-Since", meta["last_modified"])

    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            data = resp.read().decode("utf-8")
            wallpapers = json.loads(data)
            cache_file.write_text(data, encoding="utf-8")
            save_json(
                meta_file,
                {
                    "etag": resp.headers.get("ETag"),
                    "last_modified": resp.headers.get("Last-Modified"),
                },
            )
            return wallpapers
    except urllib.error.HTTPError as e:
        if e.code == 304 and cache_file.exists():
            return load_json(cache_file, [])
        if cache_file.exists():
            return load_json(cache_file, [])
        raise
    except Exception:
        if cache_file.exists():
            return load_json(cache_file, [])
        raise


def filter_wallpapers(wallpapers: List[Dict[str, Any]], config: Dict[str, Any]) -> List[Dict[str, Any]]:
    qualities = set(config.get("quality") or [])
    sources = set(config.get("source") or [])
    tags = [t.strip().lower() for t in (config.get("tags") or []) if t.strip()]
    min_width = config.get("min_width", 0)
    min_height = config.get("min_height", 0)

    filtered = []
    for w in wallpapers:
        if qualities and w.get("quality") not in qualities:
            continue
        if sources and w.get("source") not in sources:
            continue
        if w.get("width", 0) < min_width or w.get("height", 0) < min_height:
            continue
        if tags:
            w_tags = (w.get("tags") or "").lower()
            if not any(t in w_tags for t in tags):
                continue
        if w.get("source_url"):
            filtered.append(w)
    return filtered


def select_wallpaper(
    pool: List[Dict[str, Any]], config: Dict[str, Any], state: Dict[str, Any]
) -> Optional[Dict[str, Any]]:
    if not pool:
        return None

    mode = config.get("mode", "random")
    if mode == "playlist":
        playlist_ids = config.get("playlist_ids") or []
        by_id = {w["id"]: w for w in pool}
        ordered = [by_id[i] for i in playlist_ids if i in by_id]
        if ordered:
            idx = (state.get("playlist_index", -1) + 1) % len(ordered)
            state["playlist_index"] = idx
            return ordered[idx]

    recent = set(state.get("recent_ids") or [])
    candidates = [w for w in pool if w["id"] not in recent] or pool
    choice = random.choice(candidates)

    avoid_n = config.get("avoid_recent_count", 20)
    recent_list = state.get("recent_ids") or []
    recent_list.append(choice["id"])
    state["recent_ids"] = recent_list[-avoid_n:]
    return choice


def set_windows_wallpaper(image_path: Path) -> None:
    ok = ctypes.windll.user32.SystemParametersInfoW(
        SPI_SETDESKWALLPAPER,
        0,
        str(image_path.resolve()),
        SPIF_UPDATEINIFILE | SPIF_SENDCHANGE,
    )
    if not ok:
        raise OSError("SystemParametersInfoW failed to set wallpaper.")


def apply_next_wallpaper(config_path: Path, dry_run: bool = False) -> None:
    config = load_json(config_path, {})
    state = load_json(STATE_FILE, {})

    wallpapers = fetch_wallpapers()
    pool = filter_wallpapers(wallpapers, config)
    chosen = select_wallpaper(pool, config, state)
    if not chosen:
        print("No wallpapers matched the current filter.", file=sys.stderr)
        return

    url = chosen["source_url"]
    if not url.startswith(("https://", "http://")):
        print(f"Skipping invalid URL scheme: {url}", file=sys.stderr)
        return

    if dry_run:
        print(f"[DRY RUN] Would apply [{chosen['id']}] {chosen.get('title', '')} ({chosen.get('quality', '')})")
        return

    dest = CACHE_DIR / "current_wallpaper.jpg"
    req = urllib.request.Request(url, headers={"User-Agent": "SpotlightStudio-Windows/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        dest.write_bytes(resp.read())

    set_windows_wallpaper(dest)
    state["last_id"] = chosen["id"]
    save_json(STATE_FILE, state)
    print(f"Applied [{chosen['id']}] {chosen.get('title', '')} ({chosen.get('quality', '')})")


def main() -> None:
    args = sys.argv[1:]
    config_path = DEFAULT_CONFIG_PATH
    if "--config" in args:
        idx = args.index("--config")
        if idx + 1 < len(args):
            config_path = Path(args[idx + 1])

    if "--reset-state" in args and STATE_FILE.exists():
        STATE_FILE.unlink()
        print("Cleared wallpaper state.")

    dry_run = "--dry-run" in args
    daemon = "--daemon" in args

    if daemon:
        while True:
            config = load_json(config_path, {})
            interval = max(1, int(config.get("interval_minutes", 30)))
            try:
                apply_next_wallpaper(config_path, dry_run=dry_run)
            except Exception as exc:
                print(f"Error: {exc}", file=sys.stderr)
            time.sleep(interval * 60)
    else:
        apply_next_wallpaper(config_path, dry_run=dry_run)


if __name__ == "__main__":
    main()
