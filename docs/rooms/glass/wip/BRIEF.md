# Glass on the screens: rules for all three helpers

Goal: move the room screens onto the liquid glass that Home and the shared parts already have, so they look like `docs/rooms/glass/2-rooms.jpg`, `3-dark.jpg` and `4-reader-settings-solid.jpg`. Look at those pictures first.

Read before you edit: `AGENTS.md`, `docs/rooms/PARTS.md` (the parts and their glass options), `docs/rooms/glass/BUILD.md`. Map of the screens: `<scratchpad>/screens-map.md` (line numbers may be a little off). Example of finished work: `ui/home/HomeCards.kt`.

## Decided design (do not redesign)
1. Layout, copy, behaviour, test tags and spoken labels stay unless your part of the brief says otherwise. The surface changes.
2. **Bare text never lies on the page's drawing.** The first thing in every tab is a glass card, starting at `RoomContentTop`. Simplest rule: every block of content is in a `GlassCard` or is a row with `place`. Section headings between cards, further down, may be bare. A small bare heading as the first item is not allowed: put it inside the card.
3. Lists: side padding 16dp; rows of one list are one long sheet: `RoomRow(place = groupPlace(index, count))` with no space between rows. No hairlines or dividers any more between grouped rows. 12dp between cards.
4. One HERO card at most per tab: the main thing to do there (due today, start reciting). Its main button is a normal `RoomButton`/`RoomPlayButton` (the parts recolour themselves on HERO).
5. Hand-made surfaces (`background(colors.lifted)`, `colors.ground` bars, own borders) become `GlassCard`, `Modifier.glass(role, radius)` or the parts. Bottom bars that hold controls: a floating glass card via `floatingBar`, or `bottomBar` with `Modifier.glass(GlassRole.CARD, 28.dp)` and 16dp margins; content adds `LocalRoomBottomSpace.current` to its bottom padding when `floatingBar` is used. Selected things in a set: `MAIN`/`THUMB` glass plus a check mark or gem, never colour alone.
6. Quran text itself (glyphs, size, spacing, justification, tajweed colours, the surface it was measured on) is not touched.
7. Colours only from `roomColors()`, `glassColors` paints or the theme. No raw hex. Must work in 11 palettes, light, dark, FROST and SOLID.
8. Text 4.5:1, shapes and state 3:1, targets 48dp, one spoken label per control, works at 200% text and in landscape 891x411.
9. Speed: no live blur anywhere except `RoomFloatBar`. Grouped rows are cheap; do not put `GlassCard`s in rows of a long list. Do not read scroll state in composition.
10. Every new string goes in both `values/strings.xml` and `values-in/strings.xml`, read with `lString()`. Avoid new strings. Copy: plain, short, no em dashes.

## Limits
- Work only in your worktree. Do not touch `ui/glass`, `ui/art`, `ui/room`, `ui/home`, `ui/reader`, Gradle files, or another helper's screens. If a shared part is missing something or is wrong, work round it and report it.
- Do not commit, push, merge, or delete branches. No GitHub calls.
- Never skip or weaken a test. If a test asserts a look or structure this brief replaces, update it to the new behaviour and say which in your report.
- Screenshot test files stay as `.kt.txt` in `docs/rooms/screenshots`, never in `app/src/test`.

## Running things (shared machine, two build slots)
From your worktree root:
- Tests: `<scratchpad>/gw.sh testDebugUnitTest --tests '<pattern>'` (whole suite once, at the end)
- Shots: `<scratchpad>/gw.sh shoot <HarnessName> '<ClassPattern>'` then copy `build/shots/*.png` to your own folder (the folder is wiped each run).
It waits for a free slot, so give it a long timeout or run it in the background. Do not edit files in your worktree while Gradle runs there. In harnesses wrap content in `CompositionLocalProvider(LocalDrawInline provides true)` so the real drawings show. Contact sheet: `python3 <scratchpad>/lead_sheet.py <dir> <out.png> <height> <names without .png...>`.
**Look at your own screenshots** against the mock-ups and fix what is off before you report: light, dark, one soft palette (ROSE_QUARTZ), OBSIDIAN_GOLD dark, Indonesian at 200% text, landscape, SOLID (`LocalGlassTier provides GlassTier.SOLID`).

## Report (short)
Files changed; test totals; shots folder and which 6 to open first; tests changed and why; anything you decided yourself; problems in shared parts; what you did not check. State plainly what fails.
