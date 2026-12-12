# PDM 1.2.0

This release fixes the crash that 1.1.0 shipped with — using the stack trace from a real
device — and adds the settings and navigation of a desktop-class download manager.

### The crash, and why it happened

```
android.app.RemoteServiceException$ForegroundServiceDidNotStartInTimeException:
  Context.startForegroundService() did not then call Service.startForeground()
```

Android gives a service started with `startForegroundService()` a few seconds to call
`startForeground()`. If it does not — because the promotion threw, or because the process was
restarted by `START_STICKY` while the app was in the background — the OS kills the process on the
main thread. That is what "PDM keeps stopping" was.

Fixed by four changes:

1. **Never promote from the background.** `DownloadService.nudge()` only calls
   `startForegroundService()` while an activity is visible (`AppForeground`). If the service is
   already running it uses a plain `startService()`, which has no promotion deadline.
2. **Fail cleanly.** If `startForeground()` throws anyway, the service stops itself immediately
   instead of leaving the system waiting for a promotion that will never come.
3. **`START_STICKY` → `START_NOT_STICKY`.** The OS no longer restarts the service in the
   background without the app open.
4. The foreground type (`dataSync`) is passed explicitly on every API level that supports it.

If PDM ever dies again, the crash screen shows the exact trace with Copy / Share.

### Settings, rebuilt (ADM-style)

| Section | What is inside |
|---|---|
| **Downloading** | folder for files (system folder picker, persisted), simultaneous downloads, threads per download, catalogue into folders |
| **Notifications** | progress card, sound when finished, vibration |
| **Automation** | auto-start downloads on open, auto-stop service, auto-retry with 0/1/2/5 attempts |
| **Scheduler** | run only between a start and stop hour, crossing midnight |
| **Network & bandwidth** | Wi-Fi only, speed cap, user agent |
| **Interface** | compact rows, live speed on cards, clipboard suggestions, SHA-256, overwrite |
| **Storage** | downloaded / finished / cache stats, clear completed, clear cache |
| **Data** | export download list (JSON), export settings, reset settings |
| **Diagnostics** | last crash log |
| **About** | version and credits |

**Folder for files** really works: pick any directory with the storage access framework, the
grant is persisted, and finished downloads are written straight into it.

**Catalogue into folders** sorts output into `Video`, `Music`, `Images`, `Documents`, `Archives`,
`Programs` and `Other`, under `Downloads/PDM`.

**Export** writes `pdm-downloads.json` and `pdm-settings.json` and opens the share sheet.

### Navigation

The home screen now matches a desktop download manager:

- bottom bar with **pause/resume all**, **settings**, a big **add** button, and **Queue** /
  **Finished** tabs that carry live counts;
- the header shows what you are looking at (`QUEUE` / `FINISHED`), the live speed graph, search
  and a help sheet;
- a sort control with newest / oldest / name / size;
- a clipboard banner ("PDM found a link in your clipboard") instead of a silent toast.

### Verified

11 tests, all green, run by CI before every release:

```
EngineTest        2  real 3 MB download over parallel ranges, assembled + SHA-256 matched
SettingsTest      2  settings JSON round-trip, catalogue folder mapping
LaunchTest        1  activity composes and renders
UiFlowTest        5  empty state, add sheet, bottom-bar tabs, settings, help, search
IconsTest         1  all 32 Tabler icons parse
```

### Install

Same signing key — installs straight over 1.1.0.
