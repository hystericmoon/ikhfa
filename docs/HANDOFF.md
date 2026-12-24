# Handoff

State on 24 December 2026.

## Read this first (24 December 2026, late evening)
Branch `claude/dazzling-planck-to0jd3` (pull request 2) holds everything after Tasks 1-4. Do not merge it to `main` until the owner asks: that starts the release build.

**The owner's decision:** Adwam's liquid glass everywhere, with Ikhfa's own drawings. "Go with the tall swipe cards, build the glass into the app." This replaces the flat paper look in `rooms/DESIGN.md`. Layout, copy and behaviour there still hold.

Read next: `rooms/glass/GLASS.md` (design), `rooms/glass/BUILD.md` (how it is built), the four `.jpg` mock-ups beside them, `rooms/PARTS.md` (parts).

### Done, on this branch as code
342 unit tests, 0 failures. `assembleRelease` not run since the glass went in.
- The five drawings, made from data (30 petals are the 30 juz, spines are the Six Books on the phone).
- Glass in the shared room parts, with solid surfaces on Battery Saver or when switched off.
- Home on glass with the real drawings. Screenshots match the mock-up. Not yet approved by the owner.
- Reader bars on calm floating glass, reviewed. The Quran page is unchanged: a test compares its measured positions with the old code. Two small visual flaws are listed below.
- Tasks 5 and 6 in the older flat look, and the new widget.

**Not ready to ship:** until the screens below are finished, some of them show bare text over a drawing.

### Unfinished, saved as patches in `rooms/glass/wip/`
Each has a note with what is done, what is left, and the traps. `BRIEF.md` holds the shared rules, `screens-map.md` maps the screens. All three patches apply cleanly to this branch, one at a time (`git apply --3way`). Applied together, expect small conflicts in the two `strings.xml` files: keep both sides.

| Patch | Screens | State |
|---|---|---|
| `screens-a.patch` | Hadith, Six Books. Quran list and Search not started | Never compiled |
| `screens-b.patch` | Memorize, Practice, Recite, Commute | Written in full, compiles. Tests and screenshots still to do. **Do this one next** |
| `screens-c.patch` | Settings, Glass switch, slim update bar. Palette picker, About, reading display and onboarding not started | Never compiled |

### Order from here
1. In `ReaderGlassBar.kt`, make the bars solid when `rememberGlassTier()` is SOLID, not only when `LocalReaderGlassSolid` is true. Today nothing sets that value, so Battery Saver and the Glass switch do not reach the reader.
2. Two flaws seen in the `ReaderShot` screenshots. Joined with the new shared parts, the header icons each got their own white disc: they should sit plain on the bar, with only the selected one filled (`RoomIconButton` inside `ReaderGlassBar`, see `LocalGlassOn`). In the ayah list the "Commute" label touches the right edge of the bottom pill: add end padding without changing its height. The header at 360dp has still not been looked at.
3. Finish b, then a, then c, then merge. Delete each patch as it lands. The owner asked for one helper at a time.
4. Show the owner the screenshots.
5. Clean-up (Task 7): remove what is truly unused. Keep the glass parts.
6. Rewrite `rooms/DESIGN.md` for glass, run the full tests and `assembleRelease`, update the pull request.

### Look into
- **Mushaf at 200% text: words at the line ends print on top of each other**, so the Quran text cannot be read there. The glass work did not touch the page code, so it is probably older. Confirm on commit `e920369`. Fixing it changes how Quran text is laid out, so ask the owner first.
- Reader translation colour on true black paper in a light theme, and the gap before the last word of 1:1 with tajweed on.
- Privacy copy: the Gemini engine sends audio to Google. "Saved on your device" sits beside `allowBackup="true"`.

## Branches
| Branch | What it is |
|---|---|
| `main` | Tasks 1-4, for AI Studio. |
| `claude/rooms-wip` | Same state as `main` at the Tasks 1–4 handoff. |
| `claude/dazzling-planck-to0jd3` | **Current work.** Everything above. |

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
| 5 | [Hadith and Search](rooms/tasks/5-hadith-search.md) | Built, moving to glass |
| 6 | [Settings, reading display, onboarding](rooms/tasks/6-settings.md) | Built, moving to glass |
| 7 | [Clean-up](rooms/tasks/7-clean-up.md) | Last (also run `assembleRelease` check) |

Tasks 5 and 6 can run in order (or side by side), followed by Task 7 last.

Where the mock-up is wrong: Commute is not an audio player. It listens while you recite and whispers the next word. `DESIGN.md` has the right version (already implemented in Task 4).

## Notes for Tasks 5–7
- Task 7 must not remove the glass files: they are in use again.
- Build screens from the existing `ui/room` parts.
- `RoomTextField` places its `modifier` on the outer `Column`, so UI tests typing text should target `hasSetTextAction()` (or a descendant) rather than the outer tag directly.
- Place `.testTag(...)` before `.clearAndSetSemantics { ... }` if a test queries that tag; `clearAndSetSemantics` drops semantics modifiers attached after it.
- Screenshot harnesses live as `.kt.txt` files under `docs/rooms/screenshots/` (never commit a screenshot test inside `app/src/test`). Run `bash docs/rooms/screenshots/shoot.sh <Name> '<Pattern>'` with `ANDROID_HOME` set from `local.properties`.

## Never checked on a real phone
Swipe feel and smoothness, TalkBack, the reader glass, launcher icon shapes and the themed icon, a real Six Books download, speed.

## Open decisions for the owner
- None blocking Tasks 5–7 (`claude/rooms-wip` has been merged into `main` so AI Studio can pull and push directly; release APK builds on push are expected during pre-launch development).

## Good to know
- About 4,900 hadith have no Indonesian text in the source and show English with a label. The source does not name its translators, so their copyright status is unclear. That is why the books are downloaded, not bundled.
- Gold is 2.4:1 on white, so it is decoration only, never text or the only sign of a state.
