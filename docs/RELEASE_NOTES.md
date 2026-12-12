# PDM 1.0.0 — first public build

A native, monochrome download manager for Android. Fast, quiet, no ads, no trackers.

### Highlights

- **Up to 16 parallel connections** — files are split into byte ranges and pulled simultaneously.
- **Real pause and resume** — progress is written to per-connection part files, so a paused or killed download continues from the exact byte.
- **Live foreground service** — keeps working with the screen off, with progress, pause, resume and cancel from the notification shade.
- **Instant link capture** — share a link to PDM from any browser, or tap a download link and pick PDM.
- **Monochrome UI** — pure black canvas, white ink, Inter typography, spring-based motion.
- **Built-in bandwidth cap** and a configurable per-download connection count.
- **Saves to `Downloads/PDM`** through MediaStore, so files survive uninstalls.

### Technical

| | |
|---|---|
| Package | `com.picxy.download.manager` |
| Version | 1.0.0 (code 1) |
| Minimum Android | 7.0 (API 24) |
| Target Android | 14 (API 34) |
| Engine | OkHttp 4 + Kotlin coroutines |
| UI | Jetpack Compose, Material 3, custom design system |
| Size | ~3 MB |

### Install

1. Download `PDM-1.0.0.apk` below.
2. Allow installation from this source when Android asks.
3. Open PDM, paste a link, done.

> The APK is signed with a debug key. If you build from source yourself, uninstall the
> released APK first — Android refuses updates signed with a different key.
