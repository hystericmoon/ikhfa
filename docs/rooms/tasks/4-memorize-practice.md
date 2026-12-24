# Memorize, map, Practice, Recite, summary, Commute

Read ../DESIGN.md and ../PARTS.md first.

FEATURES.md sections 5, 6, 7, 8, 9.
Files: ui/memorization/*, ui/practice/*, ui/recite/*.
- Memorize flower is JuzFlower from ui/room with JuzStrength data. Recent sessions and Progress by juz move to the Map tab under the activity chart. "Weak spots" keeps its list and drill button.
- The day dots use real activity; days before the first use are plain outlines, never shown as missed.
- Practice sentence: one string resource per language with placeholders, parsed into text and blank parts by a tested pure function. Indonesian example: "Baca %1$s dari ayat %2$s sampai %3$s dan sembunyikan %4$s". Blanks wrap as units. The Commute tab uses "Recite [..] from ayah [..] to [..] hands-free". "Or repeat" offers due review, else last read. Whisper hints on/off becomes a small line with a switch in the hide-mode sheet.
- Salah: a list of prayer presets, each two rows (first and second rak'ah) with Start; the hard-coded English "R1"/"R2" becomes strings.
- Recite: do not touch the aligner, recognition, or ReciteViewModel logic. Only presentation. Hidden words expose no Quran text to semantics or logs. Hide mode and Smart Fade level live in a sheet opened from the hide-mode label under the title; the peek hint is one line shown once per session.
- Commute: see the corrected paragraph in DESIGN.md. Replace the 13 hard-coded colours with room tones.
- Tests: sentence parser both languages, hidden word semantics, slip gem never overlaps the word's text bounds, summary counts, goal gems 0 / partial / full / over.

## Verify
Go through your FEATURES.md sections line by line and write checks/4-memorize-practice.md: each function and state, and where it lives now. List anything you could not place; never drop it silently. Add tests per screen for tabs, actions, spoken state and what is listed above. Take screenshots (screenshots/README.md): light, dark, one gold-accent dark palette, 160% Indonesian at 360dp, tablet 840dp, and each non-default state. Look at every one next to the mock-up. Then run all tests.
