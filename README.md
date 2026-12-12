<div align="center">
  <img src="docs/banner.png" alt="PDM — Download Manager" width="100%" />
</div>

<h1 align="center">PDM</h1>

<p align="center">
  <b>A fast, native, monochrome download manager for Android.</b><br/>
  Up to 16 parallel connections · byte-exact resume · built-in browser with ad blocking · no ads, no trackers
</p>

<p align="center">
  <a href="https://github.com/fusagein/PDM/releases/latest"><img src="https://img.shields.io/github/v/release/fusagein/PDM?style=flat-square&color=white&label=download" alt="Latest release" /></a>
  <a href="https://github.com/fusagein/PDM/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/fusagein/PDM/build.yml?style=flat-square&color=black&label=tests" alt="Tests" /></a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-black?style=flat-square" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-1.9-black?style=flat-square" alt="Kotlin" />
  <img src="https://img.shields.io/github/license/fusagein/PDM?style=flat-square&color=black" alt="License" />
</p>

---

## Download

Grab the latest APK from the [**Releases page**](https://github.com/fusagein/PDM/releases/latest).

> Android will warn about installing from an unknown source — expected for sideloaded builds.
> Every release is built by GitHub Actions from a tagged commit, and the APK is signed with the
> project's release key so updates install straight over the previous version.

## Why another download manager?

Browsers still drop connections on big files, and most download managers pay for themselves with
ads. PDM does one thing well: it takes a URL, splits the file into byte ranges, downloads every
range over its own connection, and keeps progress on disk so nothing is lost when you pause, lose
signal, or the process is killed.

## Features

**Engine**

- **16 parallel connections per file** — ranges negotiated with `Range` headers, each written to
  its own part file.
- **True resume** — pause for a day, reboot, come back: every part file knows the exact byte it
  reached and the next request starts there.
- **Download queue** — cap how many files run at once (1/2/3/5); the rest wait in line.
- **Automatic retries** — 0/1/2/5 attempts with backoff, plus resume when the network returns.
- **Wi-Fi only mode** — enforced with `NetworkCapabilities`; a connectivity callback restarts the
  queue the moment Wi-Fi is back.
- **Bandwidth cap** — a global token bucket, per connection, set in MB/s.
- **User agent control** — browser, desktop browser or app, for hosts that block clients.
- **SHA-256 checksums** — computed while the parts are assembled, shown per download.
- **MediaStore output** — finished files land in `Downloads/PDM`, visible to any file manager.

**Browser**

- Full in-app browser: address bar, back/forward, reload, desktop mode.
- **AdBlock** — 87,679 domains from the StevenBlack merged hosts list, enforced at the network
  layer in `shouldInterceptRequest`, with a live block counter.
- **Long-press any link** for a popup with the real file name, content type and size (HEAD
  probe), plus a thread picker before queueing.
- **Links on page** — collect every link in the page, tick the ones you want, queue them in one go.

**Design**

- Dashboard shell: a sidebar drawer (search, Navigation, Favorites with category filters), a big
  greeting, stat tiles and a transfer-rate panel with a bar chart, a dashed read line and a value
  bubble.
- Palette `#080808` canvas / `#0E0E0E` panels / `#161616` highlight / `#1F1F1F` hairlines, one
  near-white ink and two greys.
- Token system: five-step type scale, 4dp spacing grid, three corner radii.
- **Only Tabler Icons** — 50 outline glyphs, launcher mark and notification icon included.
- **Inter** everywhere, with a tight typographic hierarchy.
- Spring motion: press scaling, animated progress with a travelling sheen, a throughput sparkline,
  placement animation in the list.
- **Tabler Icons** (outline set) converted to Compose `ImageVector`s — 28 glyphs, one stroke family.
- Five-destination shell: **Home · Downloads · Browser · Files · Settings**, with per-tab state,
  a collapsible drawer and a clipboard bar.
- Downloads: seven status filters, list ⇄ grid, multi-selection with bulk actions, sorting, search.
- Files: finished downloads grouped by category with sizes, search and per-file actions.
- **Start or Queue** — every link can be started immediately or parked in the list as *held*
  until you press play.
- Home: search, sort (newest/oldest/name/size), live queue hint, clipboard banner, batch add.
- Detail sheet per download: source, size, connections, speed, retries, timings, URL with copy,
  checksum and state-aware actions.
- Foreground service with progress, speed, pause, resume, cancel — and a separate finish
  notification with optional sound.
- Settings with ten sections: downloading (folder picker, concurrency, threads, cataloguing),
  notifications (card, sound, vibration), automation (auto-start, auto-stop, retries), scheduler
  (run window), network and bandwidth, interface, storage, data export, diagnostics and about.
- **Folder for files** through the storage access framework, persisted across reboots.
- **Catalogue into folders**: Video / Music / Images / Documents / Archives / Programs / Other.
- **Export** the download list and the settings as JSON.

**Reliability**

- Crash reporter: uncaught exceptions are stored in `filesDir/crash/` and shown on next launch
  with Copy/Share, so a "keeps stopping" report is actually debuggable.
- Release builds are **not** minified, so the shipped APK runs exactly the code the tests cover.
- The foreground service is only promoted while an activity is visible and stops itself if the
  promotion fails — no more `ForegroundServiceDidNotStartInTimeException` kills.
- Settings are persisted as one JSON document, which is what makes export / import trivial.

## Testing

```bash
./gradlew testDebugUnitTest      # 16 tests, JVM only - no emulator needed
```

| Test | What it proves |
|---|---|
| `EngineTest.downloads_segmented_file_and_publishes_it` | a real 3 MB file is downloaded from a real HTTP server (MockWebServer) through parallel byte-range requests, assembled, checksum-matched and published |
| `EngineTest.queued_links_do_not_start_until_asked` | a queued link stays held at 0 bytes, then completes after start() |
| `EngineTest.rejects_invalid_urls` | bad input never creates a task |
| `LaunchTest` | `MainActivity` composes and renders the home screen under Robolectric |
| `AdBlockTest` | 87k rules load, ad hosts blocked, subdomains matched, normal sites pass |
| `SettingsTest` (×2) | settings JSON round-trip and catalogue folder mapping |
| `UiFlowTest` (×6) | empty state, add sheet, tabs, browser, settings sections, help, search |
| `IconsTest` | all 28 Tabler icons parse into `ImageVector`s |

CI runs the same suite on every push and again before a release is published.

## Build it yourself

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```bash
git clone https://github.com/fusagein/PDM.git
cd PDM
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/
./gradlew :app:assembleRelease
```

**Signing.** Set `PDM_KEYSTORE_PATH`, `PDM_KEYSTORE_PASSWORD`, `PDM_KEY_ALIAS` and
`PDM_KEY_PASSWORD` to sign with your own key. Without them the release is signed with the debug key,
which is fine for sideloading but not for the Play Store.

## Architecture

```
app/src/main/java/com/picxy/download/manager/
├── crash/         CrashHandler — last uncaught exception, on disk and in the UI
├── data/          DownloadItem · DownloadStore (JSON registry + part files) · SettingsStore
├── engine/        DownloadEngine (queue, ranges, retries, throttle) · DownloadService · FileSaver
├── ui/            theme/ · PdmIcons (Tabler) · Components · DownloadCard · detail/add sheets
├── util/          Fmt (bytes, speed, ETA) · UrlKit (names, mime, Content-Disposition)
├── MainActivity   link/`ACTION_SEND` intake, crash gate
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
| Tests | JUnit4, Robolectric, Compose UI test, MockWebServer |
| Min / target | API 24 / API 34 |

## Credits

- Icons: [Tabler Icons](https://tabler.io/icons) — MIT, Copyright (c) Tabler.
- Ad blocking rules: [StevenBlack/hosts](https://github.com/StevenBlack/hosts) consolidated list
  (MIT) — see [docs/BLOCKLIST.md](docs/BLOCKLIST.md).
- Type: [Inter](https://rsms.me/inter/) by Rasmus Andersson — SIL Open Font License 1.1.

## License

MIT — see [LICENSE](LICENSE).
