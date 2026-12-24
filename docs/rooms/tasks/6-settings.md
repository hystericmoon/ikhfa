# Settings, Reading display, onboarding, About, update banner

Read ../DESIGN.md and ../PARTS.md first.

FEATURES.md sections 14, 15, 16, 17.
Files: ui/settings/*, components/DisplaySettingsSheet.kt, ColorPalettePicker.kt, AboutDialog.kt, AppUpdateBanner.kt, ui/onboarding/*.
- Settings tabs: Look (theme, colours, language, "Reading display" row), Reciting (hide mode, hidden word style, strictness, pause before a hint, feedback, recognition engine, auto-scroll, whisper), Audio (storage, reciters, speed, repeat gap), App (translation, reminder, updates, backup, about). Hide modes keep a small drawn example each; one is open at a time. The "Studio", "Smart" and "Editorial" names go; "Smart Fade" becomes "Gradual hiding" / "Sembunyi bertahap" in Settings only if the same label is used everywhere, otherwise note it.
- Reading display (decided design): full-screen NEUTRAL room. Top third: live preview on the REAL reading surface, showing ayah 1:1-2 or the last-read ayah with translation, pinned while the options scroll; on landscape or at 200% text it scrolls away instead. Header: close and title only; changes apply at once, no Done button (keep the appearance_close_button tag on close). Tabs: Text (size stepper + slider, five mushaf editions as large specimen rows each written in its own script and font, calligraphy font under "Change the font"), Page (surface as four small page drawings, 15-line switch, line height, word spacing, ayah number style), Tajweed (one master switch, then the rules as rows: a sample word in its colour, name, one-line meaning, switch), Translation (on/off, size, Latin letters, similar-ayat alerts, keep screen on). Script style merges into the edition rows as today's logic allows; list any combination that would no longer be reachable instead of dropping it.
- Sliders show their value in words or units and have minus/plus buttons.
- Onboarding: five pages max, one drawing from HomeCardArt each, one line of text, gems as page marks, Skip always visible, then microphone permission and daily goal (uses the existing goal preference; skippable).
- Tests: every preference still writes the same key and value as before; preview reflects changes; onboarding completes with and without permission.

## Verify
Go through your FEATURES.md sections line by line and write checks/6-settings.md: each function and state, and where it lives now. List anything you could not place; never drop it silently. Add tests per screen for tabs, actions, spoken state and what is listed above. Take screenshots (screenshots/README.md): light, dark, one gold-accent dark palette, 160% Indonesian at 360dp, tablet 840dp, and each non-default state. Look at every one next to the mock-up. Then run all tests.
