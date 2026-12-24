# Handoff

State on 24 December 2026.

## Branches
| Branch | What it is |
|---|---|
| `main` | Active branch for AI Studio handoff (merged from `claude/rooms-wip`). Tasks 1–4 are complete, tested (**241/241 unit tests pass**), and visually verified via screenshots. Continue here with Task 5, then Task 6 and Task 7. |
| `claude/rooms-wip` | Same state as `main` at the Tasks 1–4 handoff. |
| `claude/dazzling-planck-to0jd3` | Earlier PR 1 branch (already included in `main`). |

## Done
- New brand: the nūn circle logo, Indigo palette, Plus Jakarta Sans.
- Home is five tall swipeable cards: Today, Quran, Memorize, Practice, Hadith.
- The Six Books of hadith, downloaded on request, searchable in Arabic, English and Indonesian.
- Calmer reader glass, search with scope tabs and filters, games removed, bug fixes.
- Shared parts for the redesign in `ui/room`, with tests.
- **Rooms Task 1 (`456a7ba`):** App frame, Home top row, `GemNumber` learning ticks, `JuzFlower`, shell/part/contrast tests.
- **Rooms Task 2 (`5cbded7`):** Quran list (`JuzStrip`, header search, queue, mini player), `ListenPlayerBar`, saved bookmarks & all ayah sheets (`docs/rooms/checks/2-quran-list.md`).
- **Rooms Task 3 (`c2ee87d`):** Reader & 604-page Mushaf (slim collapsing Quran header, single-select ayah, playing-without-stealing, TalkBack custom actions, quiet Mushaf bar; `docs/rooms/checks/3-reader.md`).
- **Rooms Task 4 (`70e819e`):** Memorize (`JuzFlower`, goal & real-activity week gems, settling tiers, `RoomSheet` dialogs), Mastery Map (16-week chart, 604-page grid, juz progress), Practice (tested EN/ID sentence blanks + sheets, Salah presets, Commute tab), Recite (covered ink bars with zero Arabic semantics leak, non-overlapping slip gems below words, waveform), Session Summary, and Commute Murajaah (`docs/rooms/checks/4-memorize-practice.md`).

## In progress: Rooms
The approved redesign of every screen inside the app. Each Home card opens into its room: the same colour, the same drawing, flat paper below, tabs at the top instead of a bottom dock.

- Design: `rooms/DESIGN.md`. Mock-up: open `rooms/mockup/mockup.html` in a browser. Pictures: `rooms/shots/`.
- Parts and how to call them: `rooms/PARTS.md`.
- Everything the app does today, so nothing gets lost: `rooms/FEATURES.md`.

| Order | Task | State |
|---|---|---|
| 1 | [App frame and Home top row](rooms/tasks/1-shell.md) | Done (`456a7ba`), verified |
| 2 | [Quran list, saved ayat, player, ayah sheets](rooms/tasks/2-quran-list.md) | Done (`5cbded7`), verified |
| 3 | [Reader and Mushaf page](rooms/tasks/3-reader.md) | Done (`c2ee87d`), verified |
| 4 | [Memorize, Practice, Recite, Commute](rooms/tasks/4-memorize-practice.md) | Done (`70e819e`), verified |
| 5 | [Hadith and Search](rooms/tasks/5-hadith-search.md) | **Next** |
| 6 | [Settings, reading display, onboarding](rooms/tasks/6-settings.md) | Not started |
| 7 | [Clean-up](rooms/tasks/7-clean-up.md) | Last (also run `assembleRelease` check) |

Tasks 5 and 6 can run in order (or side by side), followed by Task 7 last.

Where the mock-up is wrong: Commute is not an audio player. It listens while you recite and whispers the next word. `DESIGN.md` has the right version (already implemented in Task 4).

## Notes for Tasks 5–7
- Keep unused glass/dock/grain files (including `ReaderGlassBar.kt`, `ReaderGlassContrastTest.kt`, and `ListenPlayerBar.kt` contrast constants) intact until Task 7 removes them cleanly.
- Do not edit `ui/room` or `ui/home` unless a task explicitly requires it; build screens from the existing `ui/room` parts.
- `RoomTextField` places its `modifier` on the outer `Column`, so UI tests typing text should target `hasSetTextAction()` (or a descendant) rather than the outer tag directly.
- Place `.testTag(...)` before `.clearAndSetSemantics { ... }` if a test queries that tag; `clearAndSetSemantics` drops semantics modifiers attached after it.
- Screenshot harnesses live as `.kt.txt` files under `docs/rooms/screenshots/` (never commit a screenshot test inside `app/src/test`). Run `bash docs/rooms/screenshots/shoot.sh <Name> '<Pattern>'` with `ANDROID_HOME` set from `local.properties`.

## Never checked on a real phone
Swipe feel and smoothness, TalkBack, the reader glass, launcher icon shapes and the themed icon, a real Six Books download, speed.

## Open decisions for the owner
- None blocking Tasks 5–7 (`claude/rooms-wip` has been merged into `main` so AI Studio can pull and push directly; release APK builds on push are expected during pre-launch development).

## Good to know
- About 4,900 hadith have no Indonesian text in the source and show English with a label. The source does not name its translators, so their copyright status is unclear. That is why the books are downloaded, not bundled.
- The Home screen widget still uses its old fixed colours.
- Gold is 2.4:1 on white, so it is decoration only, never text or the only sign of a state.
