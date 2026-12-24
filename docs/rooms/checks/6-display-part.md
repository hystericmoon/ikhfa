# Task 6 verification, part: Reading display and onboarding

Line-by-line check against `docs/rooms/FEATURES.md` sections 15 and 16.

## Section 15: Reading display (`components/DisplaySettingsSheet.kt`, `components/display/*`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Entry (reader Aa, Quran list menu, Settings card, Home glass tuner) | Unchanged callers of `showAppearanceSheet` |
| Close orb (`appearance_nav_close_button`) and Done (`appearance_close_button`) | One close button in the header, `appearance_close_button`. The second control and Done are gone; changes apply at once |
| Sticky live preview (`display_sticky_live_preview`) | `DisplayPreview`: last-read ayah, or 1:1-2, on the reading surface, at the real text size; scrolls inside when tall. In landscape or from 180% text it is the first item of the options |
| Latin sample (`display_preview_latin_sample`) and translation sample | Same tag; the real text of the previewed ayah, built-in sample if it cannot load. No translation line when translation is off |
| Three tabs | Four: Text (`display_tab_font_script`), Page (`display_tab_layout`), Tajweed (`display_tab_tajweed`, new), Translation (`display_tab_reading`) |
| Arabic font size, value, minus, slider, plus | Text tab stepper (`font_decrease_button`, `font_size_slider`, `font_increase_button`) |
| Mushaf edition carousel (`mushaf_edition_carousel`, `script_style_<key>`) | Text tab radio rows with a sample in the edition's script and font. The script badge is now part of the line under the name |
| `TAJWEED` script style | Shown as the Madani 1421 row, as before |
| Calligraphy font row (`custom_font_override_row`), Auto / Custom | "Change the font" row, "from this edition" / "your choice" |
| Use default (`custom_font_reset_btn`) | "Use the font of this edition", under the row when the font differs |
| Font cards (`font_family_carousel`, `font_card_<key>`) | Six radio rows with samples |
| Reading surface presets (`surface_preset_<key>`) | Page tab, four drawn pages, radio |
| 15-line switch (`sheet_mushaf_15line_switch`, tag now set) | Page tab switch row |
| Line height, word spacing sliders | Page tab steppers (`line_height_slider`, `word_spacing_slider`, `_minus`, `_plus`) |
| Ayah numeral style (`ayah_num_arabic_indic`, `ayah_num_western`) | Page tab choice |
| Translation font size slider | Moved to the Translation tab (`translation_size_slider`). Disabled only when translation and Latin letters are both off |
| Tajweed master switch (`sheet_tajweed_switch`) | Tajweed tab |
| Five rules, switch (`tajweed_rule_chip_<rule>`) | Rule rows. Shown but disabled while the master switch is off (before: hidden) |
| Info (`tajweed_rule_info_<rule>`), legend card (`tajweed_rule_legend_card`) | Same tags; long description and example phrase |
| Legend dots | Each row's sample word, with the colored letters named in its line. `TajweedLegendRow` had no caller and is removed |
| Latin, similar ayat, keep screen on switches | Translation tab, same tags |
| Translation settings shortcut (`sheet_translation_settings_shortcut`) | Translation tab row, same callback |

Unreachable combinations: none found. The preview no longer caps the Arabic size at 32 sp.

## Section 16: Onboarding (`ui/onboarding/OnboardingScreen.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Shown until completed | Unchanged (`IkhfaApp`) |
| Skip (`onboarding_skip_btn`) | Under the main button on every page |
| Three pages | Five: Read, Hide and recite (covered words demo), Memorize, Hadith, Set up |
| Privacy facts | Page 1: offline, no ads, progress saved on device. Page 5: listens only after you start reciting; by default audio goes to Google to be transcribed; on-phone recognition can be preferred |
| Allow microphone (`onboarding_allow_mic_btn`), granted state | Page 5; also says what happens without it, and if denied |
| Page indicator | Five gems, spoken "Page n of 5" (`onboarding_page_marks`) |
| Next / Start reading (`onboarding_primary_btn`) | Unchanged |
| Daily goal (new) | Page 5: 5, 10, 20 ayat or "No goal yet". Written once, on finish or skip, only when a number is picked |

"No goal yet" writes nothing, so the app's default of 10 ayat still applies: there is no stored "no goal".
