# PDM 1.4.0

Two changes you asked for: every link now offers **Start** or **Queue**, and the whole shell
follows the layout of the reference screenshots — in the same black-and-white palette.

### Start or Queue

When a link is picked — in the browser, in the long-press popup, from "links on page", or from
the paste sheet — you now get two actions:

- **Start** — added to the queue and transfers immediately (subject to your concurrency limit).
- **Queue** — added to the list but **held**: nothing is transferred until you press play.

Held items are a first-class state (`HELD`), not a paused download: they are not picked up by the
queue pump, they do not keep the foreground service alive, and they survive a restart. Press the
play button on the row (or the detail sheet) to release them.

### Shell layout, matching the reference

**Home**

- Top bar exactly as in the reference: hamburger menu, large screen title (`Queue` / `Finished`),
  then search, help and filter on the right, with the live speed under the title.
- Bottom bar with seven controls: pause/resume all, settings, browser, the outlined **+**,
  **Queue** and **Finished** (each with a count badge and a label), and sort.
- Clipboard bar above the bottom bar: *"PDM pasted from your clipboard"* with an add action and
  a dismiss cross.
- The hamburger opens a drawer with the sections and a live speed readout.

**Settings**

- Now a menu of nine categories, each with an icon chip, a title and a one-line summary —
  `Folder for files • Simultaneous downloads • Threads per download`, and so on.
- Tapping a category opens its own page with the real controls: downloading, notifications,
  automation, cataloguing, scheduler, interface, browser, data, about.
- Every row is a full-width hairline list; switches, chips and steppers are the same components
  used everywhere else.

Colour is unchanged: `#0A0B0D` canvas, one near-white text tone, hairline structure. The
reference uses coloured category bubbles; here they are monochrome chips so the palette stays
black and white.

### Verified

15 tests, all green, run by CI before the APK is built. New in this release:

```
EngineTest.queued_links_do_not_start_until_asked
  ↳ a queued link stays HELD with 0 bytes transferred, then completes after start()
UiFlowTest.settings_is_a_menu_of_categories_that_open
UiFlowTest.browser_settings_open
```

### Install

Same signing key — installs straight over 1.3.0.
