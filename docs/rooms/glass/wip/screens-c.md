# Where it stopped (second hand-over, 25 December 2026)

`screens-c.patch` beside this file holds ALL the work below, against branch `claude/dazzling-planck-to0jd3`. Apply it with `git apply --3way`; it applies cleanly. Where a line below says "NOT compiled", see section 2.
`<scratchpad>` is any folder outside the repository. Copy `gw.sh` and `lead_sheet.py` from this folder into it and set `S` to it.

## 1. Done per screen (code written; see 2 for what has compiled)
- Glass switch (compiled): ReaderPreferences.glassEnabled=true, key "glass_enabled", repo and ViewModel setters, SettingsRoutes, Look tab switch `settings_glass_switch`, `internal ProvideGlass` in IkhfaApp.
- Settings (compiled, later tidied): four tabs in glass cards, THUMB radio rows, strings shortened EN+ID. Since the compile: SettingsCard has a `spacing` param and AppTab/AudioTab use it; one `below?.invoke()` became `below.invoke()`.
- Update banner (compiled): slim GlassCard bar, UpdateBannerLayout used in IkhfaApp.
- Palette picker (compiled): grid of gems with names, 2 to 6 columns by width and text size, ring plus check badge, tag and spoken name on the cell.
- About (compiled): intro and each source on its own GlassCard; link clipped.
- Display sheet (compiled): drawing = null; options in OptionCard (new, DisplayParts.kt) on all four tabs, one card per tajweed rule; RadioRow THUMB glass with muted=ink when selected; rule legend on TRACK; list sides 16dp, inline preview adds 4dp each side so it keeps 20dp; preview hairline border replaced by `.glass(CARD, 24.dp)` before clip.
- Onboarding (compiled): page glow; new drawings per page (MUSHAF, VOICE, ROSETTE sample, BOOKS all six, NUN); words in a GlassCard over the drawing's lower edge with a GlassScene per page; wide layout puts art beside words; scroll area ends above the buttons; CoveredWords is a FlowRow; HomeCardArt no longer used here.

## 2. Does it compile as it stands? YES
`compileDebugUnitTestKotlin` succeeded on exactly this patch, app and tests, on 25 December 2026. The screenshot harnesses (`.kt.txt`) have not been compiled. No test has run on it.

## 3. Tests and shots
- Tests: none run to completion. No results.
- "Before" shots from unchanged cfe9b18: <scratchpad>/c-before (55 PNGs: DisplayShot light, dark, gold, id160, en200, land complete; tablet partial because the run was stopped). Not looked at yet. If the scratchpad is gone, redo from a `git archive cfe9b18` copy (with `git init`, so shoot.sh works).
- "After" shots: none. Nothing has been visually checked.

## 4. Left to do
1. `gw.sh testDebugUnitTest --tests '*SettingsScreenTest*' --tests '*AppUpdateBannerTest*' --tests '*RoomPartsTest*' --tests '*DisplaySettingsSheetTest*' --tests '*OnboardingScreenTest*' --tests '*AppShellTest*'`; fix compile errors and failures.
2. `gw.sh shoot SettingsShot '*ShotHarness*'` and `gw.sh shoot DisplayShot '*DisplayShotHarness*'`; copy build/shots to <scratchpad>/c-after/<name>/ after each.
3. Look at them: light, dark, ROSE_QUARTZ, OBSIDIAN_GOLD dark, Indonesian 200%, landscape, SOLID. Compare the display preview with c-before (same line breaks and colour).
4. Onboarding: tune art size and overlap (`side`, `over`); they are guesses. Check the bar is at most 56dp and Home's Continue is uncovered.
5. Check the fourth Settings tab at large text, and RoomChoice in Settings and onboarding.
6. grep for unused strings, imports, helpers (app and harnesses).
7. Run the whole suite once; write the report.

## 5. Known faults and traps
- settings_back_button cannot be attached: RoomScaffold has no parameter (also docs/rooms/checks/6-settings.md). Report it.
- ReaderScreen reads navigation insets with `asPaddingValues()` (about lines 524-526), which ignores consumption, so the reader may pad twice while the update bar shows. Not verified; reader is outside these files.
- Indonesian `audio_mgr_isolated_note` ends "Ganti qari tidak menghapus." and reads cut off; add "unduhan".
- LocalBottomDockClearance has no consumers; left as is.
- settings/SettingsParts.largeText() is still used by ThemeScenes, ConcealmentChoice, ChoiceGrid.
- Harnesses need `LocalDrawInline provides true` for real drawings (added).

## 6. Decisions
- Kept HEAD's RoomChoice; dropped the patch's custom Layout.
- Banner stacks into two lines from 1.3x text.
- Preview frame: glass shadow and clip only, no tint over text.
- Onboarding cards use role CARD (no HERO); status icons follow page lightness.

## 7. Tests changed or added (never run)
- SettingsScreenTest: passes onGlassEnabledChange; glass switch added to the Look callbacks and stored-key tests (`glass_enabled`); new test: on by default, off gives SOLID under ProvideGlass (expects LENS when on, sdk 34).
- AppUpdateBannerTest: new: bar at most 56dp at normal text; screen ends above the bar and gets its height back on dismiss.
- RoomPartsTest: new: no word split in RoomChoice at 200% text (NATIVE).
- No existing assertion was removed or weakened.
- Harnesses: SettingsShot (switch param, inline drawings, banner through UpdateBannerLayout, new Rose, Solid, Land, Id200); DisplayShot (inline drawings, all five onboarding pages, new Rose, Solid, Id200).

# The brief

You build screens in an Android Compose app. Your worktree: <scratchpad>/wt-c (branch glass-c2). First read <scratchpad>/BRIEF-screens.md in full: it holds the goal, the decided design, limits, how to run builds and the report format. Follow it exactly.

Your files: `ui/settings`, `ui/components/DisplaySettingsSheet.kt`, `ui/components/display`, `ui/components/ColorPalettePicker`, `ui/components/AboutDialog`, `ui/onboarding`, `ui/components/AppUpdateBanner.kt`, the few lines in `ui/IkhfaApp.kt`/`MainActivity` needed to provide the glass switch, and the settings store. Do not change `ui/room` (RoomChoice was fixed separately; see below). Harnesses: SettingsShot, DisplayShot in docs/rooms/screenshots. Tests: SettingsScreenTest, DisplaySettingsSheetTest, OnboardingScreenTest, AppShellTest, RoomPartsTest.

Decided for these screens:

SETTINGS. Room NEUTRAL, large title, drawing as the parts give for NEUTRAL (mock-up: docs/rooms/glass/4-reader-settings-solid.jpg). Each group is one card: grouped rows with `place`, controls with their label in a GlassCard. First thing in each tab is a card with its heading inside.
 New switch in Look, near the theme choice: title "Glass" / Indonesian "Kaca", supporting "Off makes every surface solid" / "Matikan agar semua permukaan padat". Default on. Store it in the same preferences the other look settings use, under a new key, following their pattern (flow, setter, default, tests). Tag `settings_glass_switch`. Provide it at the app root as `LocalGlassEnabled` (in `com.example.ui.glass`). The reader already reads it through `rememberGlassTier()`; in `IkhfaApp.kt` change only the glass provider and the banner layout. Test: the switch stores its value and defaults to on, and turning it off gives `GlassTier.SOLID` under the app root.
 Palette picker: 11 gems in a card, selection by ring plus check, names readable.
 Known faults to fix: at large text the fourth tab is cut until scrolled (check it now that tabs are 14sp in the glass track; report if it still happens); some supporting lines are wordy, shorten those over about 60 characters in both languages without losing a fact; `RoomChoice` is already fixed (at 1.3x text or more each choice takes its own width): KEEP it, add a test in RoomPartsTest that at 200% text no word is split (NATIVE graphics, GetTextLayoutResult), and if it still looks wrong in Settings report it, do not rewrite it; the tag settings_back_button is not attached to the back button: attach it if RoomScaffold allows, otherwise report.

DISPLAY SETTINGS (over the reader). Preview card with Quran text stays exactly as it is drawn inside (canvas colour, text, size); only its frame becomes the glass rim or a plain rounded clip, never a tint over the text. Tabs, sliders, switches and radio rows on glass cards. Room NEUTRAL with `drawing = null`.

ONBOARDING. Replace HomeCardArt with the new drawings through `rememberRoomPicture(drawing, state)` from `ui/art` (same drawing per page as the Home card it showed: Today NUN, Quran MUSHAF, Memorize ROSETTE, Practice VOICE, Hadith BOOKS; sample state for ROSETTE: juz 1 to 3 complete and 4 started, for BOOKS: all six). Page background is the page glow (`rememberPageGlow().draw`, see BentoHomeScreen). The drawing hangs at the top with the words in a glass card over its lower edge, like a Home card; study `GlassArtCard` in ui/home/HomeCards.kt and set up a `GlassScene` the same way. Buttons and page marks below on the page. Keep pages, copy, order, tags and permission behaviour. At 160 to 200% text the page scrolls under the buttons today: make the words scroll above the buttons without being covered.

UPDATE BANNER. It covers Home's Continue button. Make it one slim glass bar at the bottom, at most 56dp tall at normal text (may grow with large text): one short line ("Update ready" style, reuse existing strings), one text button for the action, one close button, progress as a thin line while downloading. It must take its own room instead of lying over the screen: lay it out below the content in IkhfaApp so screens shrink by its height, and do not double the navigation bar inset. Role CARD or FLOAT glass without live blur. Keep tags. Shot of Home with the bar showing, to prove nothing is covered.

Also binding (from the task that resumed this work): no fixed heights around text (heightIn min); 200% text and landscape 891x411; counts use `lPlural`; spoken text localised, new strings in values and values-in; text over a drawing sits on a card; 48dp; selection never colour alone; clickable after clip, inside the glass; Quran text in the display preview keeps width, padding, size and canvas colour (compare before and after shots); `testTag` before `clearAndSetSemantics`; a test that opens the reader calls `closeReader(viewModel, player)` in tearDown; remove unused strings, imports and helpers (grep the harnesses too); harnesses cover landscape, 200% Indonesian, SOLID, onboarding pages, Home with the banner; never leave a screenshot test in app/src/test; never skip or weaken a test; no commit, push, merge, stash or branch change; no subagents. Run Gradle with `<scratchpad>/gw.sh`; never edit the worktree while Gradle runs in it. The renderer draws no blur or lens. Report: files, test totals from the XML results, shots folder and 8 to open first, tests changed and why, own decisions, shared-part problems, what was not checked.
