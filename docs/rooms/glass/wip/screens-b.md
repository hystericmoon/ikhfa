# Where it stopped

# Helper B (memorization, practice, recite) - paused
Worktree: <scratchpad>/wt-scr-b (branch glass-screens-b). Nothing committed.

## Done (code written, never compiled)
- Memorize Today/Plans/Weak (MemorizationScreen.kt): large title + ROSETTE, JuzFlower removed, HERO due card, grouped rows, goal card.
- Map (MasteryMapScreen.kt): heatmap card, mosaic card drawn in lazy slices (MosaicSlice), rows grouped.
- Practice hub: fullColor dropped, sentence card + HERO start card, salah cards, sheet rows grouped.
- Recite session, hide sheet, summary, commute session: cards / glass as briefed.
- Strings (both files): memorize_of_30_juz + memorize_juz_flower_cd replaced by memorize_juz_status.
- Harness docs/rooms/screenshots/MemorizePracticeShot.kt.txt rewritten (Light/Dark/Gold/Rose/Id200/Land/Solid, more screens).

## Half done / not started
- Nothing half edited. Not done: compile, tests, after screenshots and visual fixes, Quran before/after compare, report.

Compiles: unknown. Tests: none run.
Baseline shots: a shoot of the UNEDITED code was started (temp copy of the tree) and still ran at pause;
log scratchpad/scrb-before.log ("done" at end), PNGs go to scratchpad/scrb/before/. Harness untested: may fail to compile.
Redo if empty: copy the harness into a clean checkout of c3048bc and shoot MemorizePracticeShot '*MemorizePracticeShot*'.

## Decisions
- Status line shows "N of 30 juz memorized" (visible = spoken; "Open map" dropped with the tap).
- Due hero button text = due_queue_review_btn ("Recite now"), no new string. due_today_hero tag on card, due_review_* on button.
- Practice HERO heading reuses tab label (Recite / Commute). Room.PRACTICE for all three tabs.
- Recite list keeps 20dp side padding so ayah width / line breaks stay; summary preview inner width unchanged (16+20 = 20+16).
- Weak-spot slip count colour passed through atLeast(4.5) on the chip.
- Plan and juz progress use RoomProgress in `below` (not RoomRow progress, which draws a hairline).

## Traps
- Build: scratchpad/gw.sh testDebugUnitTest --tests '...' ; shots: gw.sh shoot <Harness> '<pattern>' (pattern required).
- Check AppShellTest (411x891): practice_start_*_btn and daily_goal_shield_card must be on screen under the drawing;
  the lower HERO card / lazy goal card may fall below the fold. If so it is a real layout issue to weigh, not a test to weaken.
- Check by eye: control bar button stacking (narrower now), heatmap empty cells (now colors.hairline), landscape recite height.


# The brief

You build screens in an Android Compose app. Your worktree: <scratchpad>/wt-scr-b (branch glass-screens-b). First read <scratchpad>/BRIEF-screens.md in full: it holds the goal, the decided design, limits, how to run builds and the report format. Follow it exactly.

Your screens: `ui/memorization`, `ui/practice`, `ui/recite` (ReciteScreen, SessionSummaryView, CommuteMurajaahScreen). Harness: MemorizePracticeShot (and any other covering these) in docs/rooms/screenshots. Tests: MemorizePracticeReciteTest, HifzTrackingFixesTest, AppShellTest, RoomPartsTest.

Decided for these screens:

MEMORIZE. `largeTitle = true`, drawing ROSETTE with `drawingState = DrawingState(juz = <the 30 juz strengths the flower uses now>)`. The drawing replaces the JuzFlower signature: 30 petals are the 30 juz. Status line under the title says how many juz are known, reusing the text now inside the flower; its spoken label must still carry the same information the flower gave to TalkBack. Tapping the flower opened the map: the Map tab already does that, so drop the tap. Keep `ui/room/JuzFlower` itself (not your file). Tabs as now.
 Today: due passage in a HERO GlassCard (label "Due today", passage as heading, line with what comes next, main button starts the review; keep tag due_today_hero). Other due passages: grouped rows. Nothing due: a normal card with the same text and buttons. Daily goal: one card (progress, week gems, rest day row; tag daily_goal_shield_card on the card). "How it settles": card or grouped rows under a heading.
 Plans, Weak spots: grouped rows with the heading inside the first card or in the panel; empty states in a card. Word chips on weak spots stay readable.
 Map: heatmap in a card; recent sessions as grouped rows; mosaic (legend, juz filter, page tiles) in a card; juz progress as grouped rows. Do not put one GlassCard per tile. Tile states keep their non-colour marks.

PRACTICE. Drop `fullColor`; `largeTitle = true`, drawing VOICE, title "Practice". The three tabs stay in the title panel. Recite tab: the fill-in sentence (practice_sentence_flow, its slots and pickers) in a normal card; then a HERO card with heading, hint and a wide main start button with the mic icon (replaces the big round start block; keep its tag and spoken label). Repeat target and whisper status stay in the first card. Commute tab: same shape with headphones icon. Salah tab: each preset is one card with its two rakah rows and the delete button; empty state in a card.

RECITE SESSION. Room NEUTRAL, no drawing (`drawing = null`). The ayat stay plain on the page: no glass over or behind Quran words beyond what is there, and no change to how words are drawn, sized or coloured. Banners become cards. The control bar becomes a glass card bar at the bottom with the same controls and tags. It must not cover the ayah being recited: keep it as `bottomBar` (takes its own room), not floating. Hide mode sheet, range sheet, surah picker: parts only.
 Summary: header plus score in the first card, passage preview in a card (Quran text unchanged), mistakes as grouped rows or cards, no dividers.

COMMUTE SESSION. Keep fullColor: it is used with eyes closed and big targets. Replace hand-made surfaces with glass on the room colour (the parts do this in full colour rooms); keep the peek zone, its size and tags.

Quran text rule: compare before and after screenshots of one recite session at the same size and confirm the ayah words have the same line breaks and positions relative to each other.
