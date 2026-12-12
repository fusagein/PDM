<div align="center">
  <img src="docs/banner.png" alt="PDM — Download Manager" width="100%" />
</div>

<h1 align="center">PDM</h1>

<p align="center">
  <b>A fast, native, monochrome download manager for Android.</b><br/>
  Up to 16 parallel connections · byte-exact resume · no ads · no trackers
</p>

<p align="center">
  <a href="https://github.com/fusagein/PDM/releases/latest"><img src="https://img.shields.io/github/v/release/fusagein/PDM?style=flat-square&color=white&label=download" alt="Latest release" /></a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-black?style=flat-square" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-1.9-black?style=flat-square" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Compose-Material%203-black?style=flat-square" alt="Compose" />
  <img src="https://img.shields.io/github/license/fusagein/PDM?style=flat-square&color=black" alt="License" />
</p>

---

## Download

Grab the latest APK from the [**Releases page**](https://github.com/fusagein/PDM/releases/latest).

> Android will warn you about installing an app from an unknown source — that is expected for
> sideloaded builds. The source of every release is this repository, and the APK is built by
> GitHub Actions from a tagged commit.

## Why another download manager?

Because browsers still drop connections on big files and the average download manager is
cluttered with ads. PDM does one thing: it takes a URL, splits the file into byte ranges,
downloads every range over its own connection, and writes progress to disk so nothing is lost
when you pause, lose signal, or the process is killed.

## Features

**Engine**

- **16 parallel connections per file** — ranges are negotiated through `Range` headers and
  written into independent part files.
- **True resume** — pause for a day, reboot, come back: each part file knows exactly how many
  bytes it already holds, and the next request starts from that offset.
- **Automatic retries** with backoff per connection, `ETag` / size validation to detect a
  changed file, and a global bandwidth cap.
- **Foreground service** with a live notification: progress, speed, pause, resume, cancel —
  it keeps running with the screen off.
- **MediaStore output** — finished files land in `Downloads/PDM`, visible to every file manager.

**Interface**

- Pure black canvas, white ink, hairline structure — a deliberately monochrome design system.
- **Inter** across the whole app, with a tight, typographic hierarchy.
- Spring-based motion: press scaling, animated progress with a travelling sheen, a throughput
  sparkline in the header, and placement animation for the list.
- **Tabler Icons** (outline set) converted to Compose `ImageVector`s — one consistent stroke
  family, no icon dependency.
- Instant link capture: share a URL to PDM from any browser, or tap a direct download link.

## Screens

| Active | Completed | New download |
|---|---|---|
| progress, speed, ETA, connections | size, location, open / share | paste, filename preview, threads |

The whole UI is a single Compose surface — no fragments, no XML layouts.

## Build it yourself

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```bash
git clone https://github.com/fusagein/PDM.git
cd PDM
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/
./gradlew :app:assembleRelease    # minified + resource-shrunk
```

CI builds every push to `main` and attaches the debug APK as an artifact; pushing a `v*` tag
builds and publishes a signed release.

**Signing.** Set `PDM_KEYSTORE_PATH`, `PDM_KEYSTORE_PASSWORD`, `PDM_KEY_ALIAS` and
`PDM_KEY_PASSWORD` to sign with your own key. Without them the release is signed with the debug
key, which is fine for sideloading but not for the Play Store.

## Architecture

```
app/src/main/java/com/picxy/download/manager/
├── data/          DownloadItem · DownloadStore (JSON registry + part files) · SettingsStore
├── engine/        DownloadEngine (ranges, retries, throttle) · DownloadService · FileSaver
├── ui/            theme/ · PdmIcons (Tabler) · Components · DownloadCard · sheets
├── util/          Fmt (bytes, speed, ETA) · UrlKit (names, mime, Content-Disposition)
├── MainActivity   link/`ACTION_SEND` intake
└── PdmApp         manual DI: store, settings, engine
```

No Hilt, no Room, no reflection — the dependency surface is Compose, OkHttp and AndroidX. The
download registry is a small JSON document written atomically, and progress lives in part files
next to it, which is what makes resume exact.

## Tech

| Layer | Choice |
|---|---|
| Language | Kotlin 1.9 |
| UI | Jetpack Compose (BOM 2024.06), Material 3 |
| Networking | OkHttp 4.12 + Kotlin coroutines |
| Storage | `filesDir/pdm` for parts, MediaStore `Downloads/PDM` for output |
| Min / target | API 24 / API 34 |

## Credits

- Icons: [Tabler Icons](https://tabler.io/icons) — MIT, Copyright (c) Tabler.
- Type: [Inter](https://rsms.me/inter/) by Rasmus Andersson — SIL Open Font License 1.1.

## License

MIT — see [LICENSE](LICENSE).
