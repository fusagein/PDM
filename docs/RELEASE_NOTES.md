# PDM 1.1.0

Stability release plus the parts that turn PDM into a real download manager: a queue,
network rules, retries, a library you can search, per-download details and a crash reporter.

### Fixed

- **"PDM keeps stopping" fixed.** The 1.0.0 release shipped through R8 shrinking, which is the
  one code path that unit tests cannot exercise. Release builds are now **not** minified, so the
  published APK is byte-for-byte the same code the test suite runs against.
- **Crash reporter.** Any uncaught exception is written to `filesDir/crash/last_crash.txt` and
  shown on the next launch with a Copy/Share button — no more guessing without a log.
- The foreground service now always calls `startForeground()` with the `dataSync` type, so it can
  never be killed by the "service did not call startForeground" rule.
- Removed the locale resource filter and the `collectAsStateWithLifecycle` dependency on
  lifecycle 2.8, both of which can break on specific device configurations.

### Added

- **Download queue** — up to N files at once (1/2/3/5), the rest wait with a "queue is waiting" hint.
- **Automatic retries** — 0/1/2/5 attempts with backoff, plus resume-when-network-returns.
- **Wi-Fi only** — enforced by the engine through `NetworkCapabilities`, with a live network
  callback that resumes the queue when Wi-Fi is back.
- **User agent choice** — browser, desktop browser or plain app, for hosts that block clients.
- **Batch downloads** — paste a whole list of links, each one becomes a queued download.
- **Search and sort** — instant filter over name/URL, plus newest/oldest/name/size ordering.
- **Detail sheet** — source, size, connections, speed, retries, timings, full URL with copy,
  saved folder and the SHA-256 fingerprint, with per-state actions.
- **SHA-256 checksums**, computed while the parts are assembled (toggleable).
- **Finish notifications** — a separate notification per completed file, with optional sound.
- **Clipboard suggestions** — a copied link is offered as a one-tap download.
- **Overwrite or numbered copies** when a file name already exists.
- **Settings** rebuilt around seven sections, including storage stats and diagnostics.

### Verified

`./gradlew testDebugUnitTest` — 7 tests, all green:

| Test | What it proves |
|---|---|
| `EngineTest.downloads_segmented_file_and_publishes_it` | a real 3 MB file is downloaded from a real HTTP server with parallel byte-range requests, assembled and checksum-matched |
| `EngineTest.rejects_invalid_urls` | bad input never creates a task |
| `LaunchTest` | the activity composes and renders the home screen |
| `UiFlowTest` (×3) | empty state, add sheet, settings screen and search all open |
| `IconsTest` | all 28 Tabler icons parse into `ImageVector`s |

### Install

Download `PDM-1.1.0.apk`, allow install from this source, open PDM, paste a link.
Signed with the same release key as 1.0.0, so it installs straight over it.
