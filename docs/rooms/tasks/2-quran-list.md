# Quran list, saved ayat, listen player, ayah sheets

Read ../DESIGN.md and ../PARTS.md first.

FEATURES.md sections 1, 11, 12, 13, and the ayah sheets.
Files: ui/surahlist/*, ui/reader/ListenPlayerBar.kt, components/SavedBookmarksSheet.kt, AyahNoteSheet.kt, TafsirBottomSheet.kt, WordAndMutashabihatSheets.kt, VoiceCompareSheet.kt, TranslationComponents.kt (all as RoomSheet or Room parts). Keep the public signatures of everything ReaderScreen calls: task 3 rewrites the Reader.
- Memorized share per surah and per juz for the strip and the row hairlines come from the same source HomeJuz/JuzStrength uses. Compute once per data change.
- The juz strip and the list stay in step both ways with no feedback loop: a drag drives the list; a user scroll drives the marker. Search text hides the strip.
- Header search field: opens in place of the title with the keyboard, back closes it first.
- Tests: strip-to-list mapping for all 30 juz (juz that start mid-surah included), hairline share, queue selection order, 48dp on player controls.

## Verify
Go through your FEATURES.md sections line by line and write checks/2-quran-list.md: each function and state, and where it lives now. List anything you could not place; never drop it silently. Add tests per screen for tabs, actions, spoken state and what is listed above. Take screenshots (screenshots/README.md): light, dark, one gold-accent dark palette, 160% Indonesian at 360dp, tablet 840dp, and each non-default state. Look at every one next to the mock-up. Then run all tests.
