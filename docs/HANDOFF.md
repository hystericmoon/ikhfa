# Handoff

State on 25 December 2026.

## Read this first
The redesign (pull request 2) and the fixes after it (pull request 3) are on `main` and released as v1.0.24. The owner chose liquid glass with Ikhfa's own drawings, and tall swipe cards on Home. It is on every screen.

Branch `claude/dazzling-planck-to0jd3` (pull request 4, open) now holds one fix: with tajweed colours on, each Quran word gets the width it is drawn at, so no word is cut off or touches the next one. The owner approved it on 25 December 2026. Do not merge it to `main` until the owner asks: that starts the release build.

Read next: `rooms/DESIGN.md` (the design), `rooms/glass/BUILD.md` (how the glass is built), `rooms/PARTS.md` (parts). `rooms/glass/GLASS.md` and the four pictures beside it keep the reasons and the mock-ups.

### Order from here
1. Try v1.0.24 on a real phone (list below).
2. The owner decides on the hadith translators and licence (see Good to know).
3. Merge pull request 4 (tajweed width) when the owner asks.
4. The IndoPak font bug under Look into. The owner has not decided yet. Suggested fix: when that font draws Uthmani text, swap U+06E5 for U+0657 and U+06E6 for U+0656 in `quranDrawChars` (`ArabicFormatters.kt`), as `toIndoPakDisplay` already does. Check the other Madinah-only signs in that font too. It affects up to 2,214 words. Pictures: `bash docs/rooms/screenshots/shoot.sh QuranTextShot`.

### Look into
- The Mushaf page now scrolls when it is too short for 15 readable lines (landscape, very large text). Before, words overlapped at 200% text and the last lines went missing in landscape. The owner approved this change on 25 December 2026. A page that fits is drawn exactly as before.
- In a window shorter than 480dp (a phone held sideways) the Mushaf page opens alone, as the owner asked on 25 December 2026. The header, control row and page buttons wait for a tap on the page margin or on the round "Show reader controls" button between the pages. They lie over the page, so no word moves. Scrolling or swiping the page hides them; turning pages with the buttons does not. The audio player stays while something plays. A page that scrolls shows a mark on its outer frame line.
- The unit tests share one 512 MB process. A test that opens the reader must call `closeReader` in `tearDown`, or each one keeps a copy of the Quran and the run ends in OutOfMemoryError.
- `settings_back_button`: `RoomScaffold` has no parameter for a tag on its back button.
- Tajweed colours split joined letters, so Android draws some words wider than it measures them. `DrawnWidth.kt` gives the word the width it is drawn at. Any new place that shows coloured Quran words must use `rememberDrawnWidthRoom()`. `DrawnWidthTest` checks every coloured word in all six fonts.
- Not fixed: the IndoPak Nastaliq font picked by hand for the Uthmani text (Change font). That font draws other signs for the small waw and small ya (U+06E5, U+06E6), a small pause sign for example, so `إِنَّهُۥ` in 2:37 is wrong in the verse list, and on the 15-line page the letter is missing because the page clips it. The IndoPak edition is fine: it swaps those letters first. It touches Quran text: show the owner before and after first.
- With tajweed on in that font, the tip of the kaf in four words (`كَلَٰمَ` and similar) still reaches about a tenth of the text size past its box.
- Android backup is on (`allowBackup="true"`), so progress may be copied to the user's Google account. The owner keeps it on; onboarding and About say so.

## Branches
| Branch | What it is |
|---|---|
| `main` | Released, and used by AI Studio. Everything up to pull request 3. |
| `claude/rooms-wip` | Same state as `main` at the Tasks 1–4 handoff. |
| `claude/dazzling-planck-to0jd3` | **Current work.** `main` plus the fix above. |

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
- **Glass and Tasks 5-7:** five drawings made from data (30 petals are the 30 juz, spines are the Six Books on the phone); glass on Home, the reader bars and every room; a Glass switch in Settings, and solid surfaces on Battery Saver; Hadith and Search; Settings, reading display and onboarding; the new widget; old code and strings removed, `JuzFlower` and `RoomArt` among them: the room drawing shows the 30 petals now (`docs/rooms/checks/5-hadith-search.md`, `6-settings.md`).
- **Simpler drawings (25 December 2026):** one shape each, seen whole, with fluted ribs that follow it. The owner chose them from mock-ups.
- The Quran list's player is one row in landscape and from 1.3x text. The Recite bar is one row in landscape. Search cards have narrow sides so Quran text is as wide as before the glass.

## Rooms
Each Home card opens into its room: the same drawing, tabs at the top, no bottom dock. All seven tasks in `rooms/tasks/` are done. Everything the app does, so nothing gets lost: `rooms/FEATURES.md`. The older flat mock-up is in `rooms/mockup/` and `rooms/shots/`.

Where the mock-up is wrong: Commute is not an audio player. It listens while you recite and whispers the next word. `DESIGN.md` has the right version (already implemented in Task 4).

## Notes for coding
- `RoomTextField` places its `modifier` on the outer `Column`, so UI tests typing text should target `hasSetTextAction()` (or a descendant) rather than the outer tag directly.
- Place `.testTag(...)` before `.clearAndSetSemantics { ... }` if a test queries that tag; `clearAndSetSemantics` drops semantics modifiers attached after it.
- Screenshot harnesses live as `.kt.txt` files under `docs/rooms/screenshots/` (never commit a screenshot test inside `app/src/test`). Run `bash docs/rooms/screenshots/shoot.sh <Name> '<Pattern>'` with `ANDROID_HOME` set from `local.properties`.

## Never checked on a real phone
Swipe feel and smoothness, TalkBack, the reader glass, launcher icon shapes and the themed icon, a real Six Books download, speed.

## Good to know
- About 4,900 hadith have no Indonesian text in the source and show English with a label. The source does not name its translators, so their copyright status is unclear. That is why the books are downloaded, not bundled.
- Gold is 2.4:1 on white, so it is decoration only, never text or the only sign of a state.
