# Reader glass: saved state (24 Dec 2026)
Worktree: <scratchpad>/wt-reader (branch glass-reader). Nothing committed or pushed.

## Done
- Floating glass top bar (r28), bottom pill (r32), collapsed button, listen player (r32; menu tint when settings open).
- LocalReaderGlassSolid + rememberReaderGlassSource (lens 33+, Haze blur 31-32, solid below or when asked).
- Tint: bars .85, menu .89, frosted .95. Lens refraction 4dp, bevel 10dp, blur 13/14dp.
- Changed: ui/reader/{ReaderGlassBar,ReaderScreen,ListenPlayerBar}.kt, ui/components/{GlassTunerState,OpticalGlassSurface}.kt
- Tests: ReaderGlassContrastTest extended (menu alpha; lens asserts 0/0 became 4/10 because the look changed).
  New ReaderPageUnchangedTest (page bounds from the OLD code, list bottom room, glass source tiers).

## Status
- Compiles: yes. Full testDebugUnitTest after the last edit: 297 tests, 0 failed, 0 skipped.
- assembleRelease: not run.
- Page pixels compared before/after: yes (light+dark, mushaf+list, 411x891, 100% text), before the last header edit.
  Mushaf identical. List identical except rows 1608-1612, which the old bar covered. Bounds test covers
  200% text, 360dp, landscape and playing state, and passes on the final code.

## Half done / not started
- Last edit (header action gap 6dp -> 2dp, to stop "page 5..." truncation at 360dp) has NOT been looked at in shots.
- Final ReaderShot run (light/dark/gold/id160/tablet) not repeated. reader-shots/ holds PagePixels shots from
  BEFORE that edit: <scratchpad>/reader-shots/ (light, dark, rtl, land, big200: mushaf, playing, settings, list).
- Baseline shots: <scratchpad>/glass-base/

## Decisions
- Recite/Commute keep visible labels under icons (mock shows icons only).
- Large text (>=1.3) keeps the old stacked buttons inside a wider panel, so reserved height is unchanged.
- Status-bar scrim (canvas .92) under the floating header.
- MushafAyahActionPopover left solid (it is inside the recorded page layer; glass there would recurse).

## Traps
- 200% Mushaf lines overlap in shots: page code untouched, likely already so before (no old 200% shot to confirm).
- Never put a bar inside the node carrying glass.modifier.
- Host renderer draws no blur or lens: needs a phone check.
- Temp pixel harness moved to <scratchpad>/glass-new/PagePixelsShot.kt.txt (copy into docs/rooms/screenshots to run, then remove).
- LocalReaderGlassSolid is not yet provided by the app.
