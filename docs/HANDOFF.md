# Handoff

State on 24 December 2026.

## Branches
| Branch | What it is |
|---|---|
| `claude/dazzling-planck-to0jd3` | Complete and working. 215 tests pass and the release build works. This is pull request 1. Safe to pull into AI Studio. |
| `claude/rooms-wip` | The same, plus the unfinished app frame for the redesign. Continue here. Do not merge it yet: with the dock gone, the tabs inside Memorize, Practice, Hadith and Settings cannot be reached until their screens are rebuilt. All 215 tests pass, but it has no tests of its own yet and nobody has looked at it closely. |

## Done
- New brand: the nūn circle logo, Indigo palette, Plus Jakarta Sans.
- Home is five tall swipeable cards: Today, Quran, Memorize, Practice, Hadith.
- The Six Books of hadith, downloaded on request, searchable in Arabic, English and Indonesian.
- Calmer reader glass, search with scope tabs and filters, games removed, bug fixes.
- Shared parts for the redesign in `ui/room`, with tests. No screen uses them on the working branch yet.

## In progress: Rooms
The approved redesign of every screen inside the app. Each Home card opens into its room: the same colour, the same drawing, flat paper below, tabs at the top instead of a bottom dock.

- Design: `rooms/DESIGN.md`. Mock-up: open `rooms/mockup/mockup.html` in a browser. Pictures: `rooms/shots/`.
- Parts and how to call them: `rooms/PARTS.md`.
- Everything the app does today, so nothing gets lost: `rooms/FEATURES.md`.

| Order | Task | State |
|---|---|---|
| 1 | [App frame and Home top row](rooms/tasks/1-shell.md) | Coded on `claude/rooms-wip`, tests and visual check open |
| 2 | [Quran list, saved ayat, player, ayah sheets](rooms/tasks/2-quran-list.md) | Not started |
| 3 | [Reader and Mushaf page](rooms/tasks/3-reader.md) | Not started |
| 4 | [Memorize, Practice, Recite, Commute](rooms/tasks/4-memorize-practice.md) | Not started |
| 5 | [Hadith and Search](rooms/tasks/5-hadith-search.md) | Not started |
| 6 | [Settings, reading display, onboarding](rooms/tasks/6-settings.md) | Not started |
| 7 | [Clean-up](rooms/tasks/7-clean-up.md) | Last |

Tasks 2 to 6 can run side by side once 1 is finished.

Where the mock-up is wrong: Commute is not an audio player. It listens while you recite and whispers the next word. `DESIGN.md` has the right version.

## Never checked on a real phone
Swipe feel and smoothness, TalkBack, the reader glass, launcher icon shapes and the themed icon, a real Six Books download, speed.

## Open decisions for the owner
- Merge pull request 1 to `main` (starts the release build). Suggested after a check on a phone.

## Good to know
- About 4,900 hadith have no Indonesian text in the source and show English with a label. The source does not name its translators, so their copyright status is unclear. That is why the books are downloaded, not bundled.
- The Home screen widget still uses its old fixed colours.
- Gold is 2.4:1 on white, so it is decoration only, never text or the only sign of a state.
