# PDM 2.0.0

The Android client now follows the full five-destination structure, and it ships with a desktop
sibling: **PDM Desktop 2.0.0** for Windows (separate repository).

### Shell

A bottom navigation bar with the five destinations from the blueprint:

| Destination | What it holds |
|---|---|
| **Home** | greeting, link field, throughput panel, stat tiles, active tasks, recent files |
| **Downloads** | seven status filters, list ⇄ grid, sort, multi-selection with bulk actions, FAB |
| **Browser** | address bar, tabs, AdBlock, long-press link popup, links-on-page picker |
| **Files** | category folders, search, per-file share / delete |
| **Settings** | ten categorised pages |

Every destination keeps its own state; back returns to Home.

### Downloads

- Filter chips: All · Downloading · Queued · Paused · Completed · Failed · Scheduled.
- **List and grid** layouts from the app bar.
- **Multi-selection**: checkbox or long-press, then resume / pause / remove in bulk.
- Sort by newest, oldest, name or size; search filters name and URL.
- Row menu: play/pause, retry, open, share, copy link, remove.

### Files

Completed downloads grouped by category (Video, Music, Images, Documents, Archives, Programs,
Other) with counts and sizes, a flat recent list, and share/delete per file.

### Unchanged

Engine (16 parallel ranges, byte-exact resume, queue, Wi-Fi only, scheduler, throttle),
AdBlock (87,679 domains), link confirmation with Start/Queue, SHA-256, export, crash reporter.

### Verified

16 unit tests run by CI before every release: engine (3), settings (2), ad block (1),
launch (1), UI flows (8), icons (1).

### Install

Same signing key — installs straight over 1.5.0.
