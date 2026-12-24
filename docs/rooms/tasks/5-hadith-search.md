# Hadith, Six Books, Search

Read ../DESIGN.md and ../PARTS.md first.

FEATURES.md sections 2, 3, 4.
Files: ui/hadith/*, ui/hadithbooks/*, ui/search/*, components/FilterChips.kt.
- One Hadith room with four tabs even though the code has two screens. Default tab Six Books only when at least one book is downloaded, otherwise Essentials, so a new user sees content at once. The existing HadithHubTab names stay.
- Book stack: real buttons in reading order with "Sahih al-Bukhari, 7,581 hadith, downloaded, selected" as the spoken label. The metered-network confirmation, progress, cancel, remove and failure states stay.
- Hadith text: Arabic first, large; source and grade as one quiet line; grade is words, not a coloured pill only.
- Search: autofocus and debounce as now. Filters stay behind one Filters button with a count; active filters are removable RoomChips.
- Never bundle, commit or fetch hadith data; tests use the existing fixtures.
- Tests: default tab rule, stack selection, result highlighting ranges in EN, ID and Arabic without diacritics.

## Verify
Go through your FEATURES.md sections line by line and write checks/5-hadith-search.md: each function and state, and where it lives now. List anything you could not place; never drop it silently. Add tests per screen for tabs, actions, spoken state and what is listed above. Take screenshots (screenshots/README.md): light, dark, one gold-accent dark palette, 160% Indonesian at 360dp, tablet 840dp, and each non-default state. Look at every one next to the mock-up. Then run all tests.
