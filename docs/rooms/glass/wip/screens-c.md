# Where it stopped

# Helper C notes (worktree wt-scr-c, branch glass-screens-c). Nothing committed. Full task: brief + BRIEF-screens.md.
Compiles: UNKNOWN (no build or test run at all). Tests: not run, none written or changed. Shots: none.

## Done in code (unverified)
- Glass switch store: ReaderPreferences.glassEnabled=true, key "glass_enabled", repo setter, ViewModel setter,
  SettingsRoutes wiring, onGlassEnabledChange on SettingsScreen/LookTab, switch `settings_glass_switch`.
- IkhfaApp: internal ProvideGlass(preferences) provides LocalGlassEnabled (re-indented by script: check braces).
- Update banner: rewritten slim GlassCard bar + UpdateBannerLayout (consumeWindowInsets) used in IkhfaApp.
- Settings: all 4 tabs in glass cards, RadioRow THUMB glass, ChoiceGrid BUTTON glass, hairline() removed,
  CardTitle/SettingsCard in SettingsParts. Strings shortened EN+ID, setting_glass(_desc) added.
- RoomChoice (ui/room/RoomControls.kt): custom Layout that stacks when a word would split (4 -> 2x2 -> 1).

## Half done
- AudioTab/AppTab use GlassCard+Column+CardTitle with odd indentation (should compile). Optional tidy:
  give SettingsCard a `spacing` param and use it. Check brace balance in AppTab/AudioTab first.

## Not started
- ColorPaletteGems: names under gems in a grid, ring + check badge (name Text clearAndSetSemantics, tag on cell).
- AboutDialog: sections in GlassCards. DisplaySettingsSheet + components/display: drawing = null, options in cards,
  RadioRow THUMB (muted=ink when selected), legend on TRACK; preview: keep 20dp padding, drop hairline border,
  optional .glass(CARD,24) before clip for shadow only.
- Onboarding: page glow, rememberRoomPicture(NUN/MUSHAF/ROSETTE(juz1-3 complete,4 started)/VOICE/BOOKS(0..5)),
  words in glass card over drawing's lower edge (GlassScene like HomeCards.GlassArtCard), scrolls above buttons;
  CoveredWords Row -> FlowRow.
- Tests: glass default/stored key/SOLID via ProvideGlass; RoomChoice at 200% (needs @GraphicsMode NATIVE);
  banner <=56dp and content above it. Harnesses: SettingsShot needs onGlassEnabledChange (2 call sites),
  Banner harness should use UpdateBannerLayout; DisplayShot.

## Decisions / traps
- settings_back_button cannot be attached: RoomScaffold has no param (also noted in docs/rooms/checks/6-settings.md). Report.
- Reader can read the switch from LocalGlassEnabled (com.example.ui.glass), provided at the app root.
- LocalBottomDockClearance has no consumers; left as is.
- settings/SettingsParts.largeText() still used by ThemeScenes, ConcealmentChoice, ChoiceGrid.
- Fourth tab at large text: not checked yet.


# The brief

You build screens in an Android Compose app. Your worktree: <scratchpad>/wt-scr-c (branch glass-screens-c). First read <scratchpad>/BRIEF-screens.md in full: it holds the goal, the decided design, limits, how to run builds and the report format. Follow it exactly.

Your files: `ui/settings`, `ui/components/DisplaySettingsSheet.kt`, `ui/components/display`, `ui/components/ColorPalettePicker`, `ui/components/AboutDialog`, `ui/onboarding`, `ui/components/AppUpdateBanner.kt`, the few lines in `ui/IkhfaApp.kt`/`MainActivity` needed to provide the glass switch, and the settings store. Exception to the limits: you may also change `RoomChoice` in `ui/room/RoomControls.kt` as described below, nothing else there. Harnesses: SettingsShot, DisplayShot in docs/rooms/screenshots. Tests: SettingsScreenTest, DisplaySettingsSheetTest, OnboardingScreenTest, AppShellTest, RoomPartsTest.

Decided for these screens:

SETTINGS. Room NEUTRAL, large title, drawing as the parts give for NEUTRAL (mock-up: docs/rooms/glass/4-reader-settings-solid.jpg). Each group is one card: grouped rows with `place`, controls with their label in a GlassCard. First thing in each tab is a card with its heading inside.
 New switch in Look, near the theme choice: title "Glass" / Indonesian "Kaca", supporting "Off makes every surface solid" / "Matikan agar semua permukaan padat". Default on. Store it in the same preferences the other look settings use, under a new key, following their pattern (flow, setter, default, tests). Tag `settings_glass_switch`. Provide it at the app root as `LocalGlassEnabled` (in `com.example.ui.glass`). The reader has its own `LocalReaderGlassSolid` being built elsewhere: do not touch it, only say in your report where the value is available. Test: the switch stores its value and defaults to on, and turning it off gives `GlassTier.SOLID` under the app root.
 Palette picker: 11 gems in a card, selection by ring plus check, names readable.
 Known faults to fix: at large text the fourth tab is cut until scrolled (check it now that tabs are 14sp in the glass track; report if it still happens); some supporting lines are wordy, shorten those over about 60 characters in both languages without losing a fact; `RoomChoice` splits words in half at large text: make it stack its options in a column, or in a grid as `ChoiceGrid` in ui/settings/SettingsParts.kt does, whenever an option's longest word does not fit its share of the width, and add a test at 200% text; the tag settings_back_button is not attached to the back button: attach it if RoomScaffold allows, otherwise report.

DISPLAY SETTINGS (over the reader). Preview card with Quran text stays exactly as it is drawn inside (canvas colour, text, size); only its frame becomes the glass rim or a plain rounded clip, never a tint over the text. Tabs, sliders, switches and radio rows on glass cards. Room NEUTRAL with `drawing = null`.

ONBOARDING. Replace HomeCardArt with the new drawings through `rememberRoomPicture(drawing, state)` from `ui/art` (same drawing per page as the Home card it showed: Today NUN, Quran MUSHAF, Memorize ROSETTE, Practice VOICE, Hadith BOOKS; sample state for ROSETTE: juz 1 to 3 complete and 4 started, for BOOKS: all six). Page background is the page glow (`rememberPageGlow().draw`, see BentoHomeScreen). The drawing hangs at the top with the words in a glass card over its lower edge, like a Home card; study `GlassArtCard` in ui/home/HomeCards.kt and set up a `GlassScene` the same way. Buttons and page marks below on the page. Keep pages, copy, order, tags and permission behaviour. At 160 to 200% text the page scrolls under the buttons today: make the words scroll above the buttons without being covered.

UPDATE BANNER. It covers Home's Continue button. Make it one slim glass bar at the bottom, at most 56dp tall at normal text (may grow with large text): one short line ("Update ready" style, reuse existing strings), one text button for the action, one close button, progress as a thin line while downloading. It must take its own room instead of lying over the screen: lay it out below the content in IkhfaApp so screens shrink by its height, and do not double the navigation bar inset. Role CARD or FLOAT glass without live blur. Keep tags. Shot of Home with the bar showing, to prove nothing is covered.
