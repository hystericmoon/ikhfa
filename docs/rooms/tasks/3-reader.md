# Reader and Mushaf page

Read ../DESIGN.md and ../PARTS.md first.

FEATURES.md sections 10.
Files: ui/reader/* except ListenPlayerBar.kt. Signature of the sheets you open stays as it is (task 2 restyles them).
- Header status is short so it stays on one line beside three actions at 360dp: "Juz 29, page 562". The surah meaning goes under the surah name in the opening.
- An ayah is selected in the ViewModel or rememberSaveable, one at a time; tapping it again closes it. Playing audio lifts the playing ayah without stealing a manual selection. Existing gestures on words (word inspector, peek) keep working: a tap on a word in an unselected ayah lifts the ayah; long-press opens word details; "Word details" is also in the More sheet.
- Do not change how Quran text is measured, justified, coloured (tajweed) or drawn. Only what surrounds it.
- Scrolling must stay smooth: no per-frame recomposition of ayah items, stable keys, action row composed only for the lifted ayah.
- "Mark" opens the three states; the ayah's gem number shows the state.
- The slim header collapses on scroll down and returns on scroll up; keep reader_collapsed_header_pill behaviour that ReaderLayoutSwitchTest checks.
- Mushaf mode keeps pagers, spread, recall, anchors, jump, popover actions. Recall/anchors/15-line/Flow go into one quiet control row; jump is a tap on "Page 562".
- Tests: select/deselect, playing vs selected, custom actions present, layout switch keeps position.

## Verify
Go through your FEATURES.md sections line by line and write checks/3-reader.md: each function and state, and where it lives now. List anything you could not place; never drop it silently. Add tests per screen for tabs, actions, spoken state and what is listed above. Take screenshots (screenshots/README.md): light, dark, one gold-accent dark palette, 160% Indonesian at 360dp, tablet 840dp, and each non-default state. Look at every one next to the mock-up. Then run all tests.
