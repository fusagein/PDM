# PDM 1.5.0

The interface is now built on the dashboard language of the reference: a sidebar with search
and sections, a big greeting, stat tiles and a chart panel — in `#080808` / `#161616`.

### Palette

| Token | Value | Used for |
|---|---|---|
| canvas | `#080808` | window, page background |
| panel | `#0E0E0E` | cards, sheets, list container |
| highlight | `#161616` | active nav row, inputs, pressed state |
| hairline | `#1F1F1F` | 1px borders and rules |
| text | `#F2F2F2` | primary ink |
| muted | `#8A8A8A` · faint `#5C5C5C` | metadata, structure |

### Sidebar (drawer)

Matches the reference panel row for row:

- brand tile + **PDM** + collapse icon;
- search field with the `⌘ K` hint (styled from Tabler’s *command* glyph);
- **Navigation** section — Dashboard (active, `#161616`), Queue, Finished, Browser, Settings,
  Help, each with a leading Tabler icon and a trailing chevron or count;
- **Favorites** section — Video, Music, Images, Documents with a right-aligned `FOLDER` label.
  Tapping one filters the finished list by that category (with a clearable chip in the header);
- “Pause everything”, and the live rate / version in the footer.

### Dashboard

- Breadcrumb row: menu · grid · **Downloads** · “3 live”.
- Large time-based greeting (`Good morning / afternoon / evening.`) with a one-line summary.
- Horizontally scrolling **stat tiles**: Active, Throughput, Completed — big numbers, small
  notes, Tabler glyph in the corner.
- **Transfer rate** panel: value, delta line, a bar per sample with the current bar highlighted,
  a dashed read line and a floating value bubble; the axis is labelled `-90s … now`.
- Then the download list, separated by hairlines.

### Settings

Same grammar: a page header with breadcrumb + big title, then a panel of categories — icon,
title, one-line summary, chevron. Each category opens its own panel of controls.

### Icons

Everything is **Tabler Icons** (outline set, MIT): 50 glyphs converted to Compose
`ImageVector`s at build-prep time, including the launcher mark and the notification icon, which
are the Tabler `download` glyph. There is no other icon source in the app.

### Verified

15 tests, all green, run by CI before the APK is built: engine (3), settings (2), ad block (1),
launch (1), UI flows (7), icon parsing (1).

### Install

Same signing key — installs straight over 1.4.0.
