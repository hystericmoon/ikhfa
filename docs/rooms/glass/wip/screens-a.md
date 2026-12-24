# Where it stopped

# Helper A (worktree <scratchpad>/wt-scr-a, branch glass-screens-a). Nothing committed.
Paths below are under app/src/main/java/com/example/ui.
Compiles: UNKNOWN (no build run). Tests: not run, not yet updated. No screenshots taken.

DONE (edited on disk)
- hadithbooks/SixBooksShelf.kt: spines gone; six grouped RoomRows + one card (download all, size, intro, source). drawingState = ready books set (hadith/HadithRoom.kt).
- hadithbooks/HadithBooksScreen.kt: results, chapters, section, detail, detail bar in cards/grouped rows.
- hadithbooks/HadithBooksComponents.kt: new internal GlassSlice(place, modifier, spacing); HadithEntryCard(place: GroupPlace? = null).
- hadith/HadithScreen.kt (Essentials, Saved, Topics) and hadith/HadithSheets.kt (essentials detail sheet in two cards).
- Removed 6 unused strings in both languages: hadithbooks_state_missing, _open, _download_size, _count_languages, _state_ready, _percent.

NOT STARTED (no edits)
- search/: Gutter 20->16, top RoomContentTop, drawing = null; results as GlassSlice rows with groupPlace (QuranResult place nullable: null when nested in a topic);
  TopicRow as slice; NoBooksLine and facet hint in GlassCard; SearchChoice/JuzCell unselected = Modifier.glass(GlassRole.BUTTON). Drop hairlineBelow.
- surahlist/SurahListScreen.kt: itemsIndexed + place; 16dp sides; remove art=; queue bar in GlassCard; mini player -> floatingBar, GlassCard(GlassRole.FLOAT), bottom row FlowRow;
  RoomFloatBar(continue_reading_action, "<surah> s:a", onResumeReading) when lastReadBookmark != null, nothing playing, not selecting/searching; list bottom = LocalRoomBottomSpace; error state in card.
- Tests: HadithRoomTest, HadithBooksScreenTest. Harness HadithShot. Screenshots for all. Whole suite.

DECIDED
- Arabic book name dropped from rows. Ready row: "more" menu (Remove) plus chevron; not downloaded/failed: round download button; busy: round cancel button, row not clickable.
- Not downloaded line uses hadithbooks_count_size. No new strings.
- With the Continue bar showing, hide the "Last read" title status (test uses room_status only while audio plays, so keep it then).

TRAPS
- hadithbook_remove_* tag is now on the menu item: open tag hadithbook_more_<key> first (HadithBooksScreenTest waitForTag, HadithShot line ~238).
- hadithbook_open_* is gone: tap hadithbook_row_<key> when ready (HadithRoomTest back test). Rewrite "picking a spine changes the book below" (row no longer selectable).
- Row spoken label sits on the status line (clearAndSetSemantics, contentDescription = hadithbooks_spoken, polite live region), merged into the row; tag hadithbooks_status is now one per row (useUnmergedTree).
- Do not use RoomRow spokenLabel on book rows: it silences the trailing buttons.
- RoomRow progress also draws a 1dp line under that row (shared part). GlassCard FLOAT has no blur.


# The brief

You build screens in an Android Compose app. Your worktree: <scratchpad>/wt-scr-a (branch glass-screens-a). First read <scratchpad>/BRIEF-screens.md in full: it holds the goal, the decided design, limits, how to run builds and the report format. Follow it exactly.

Your screens: `ui/surahlist` (Quran list), `ui/hadith` + `ui/hadithbooks` (Hadith room, Six Books), `ui/search` (Unified search). Harnesses: QuranListShot, HadithShot, SearchShot in docs/rooms/screenshots. Tests: SurahListScreenTest, HadithRoomTest, HadithBooksScreenTest, UnifiedSearchScreenTest, AppShellTest.

Decided for these screens:

QURAN LIST. Drawing MUSHAF. JuzStrip stays in the title panel as `signature`. All surahs are one long sheet of grouped rows (gem number, name, line under it, Arabic name). Mini player: floating glass bar (FLOAT or FLOAT_HERO look, same controls and tags) through `floatingBar`. If the last read place is already available to this screen or its view model without new data plumbing, show `RoomFloatBar(label = "Continue", title = "<surah> <s:a>")` when nothing is playing and not selecting or searching; reuse an existing string if there is one. If it is not available, leave it out and report it. Queue-select bar: glass card bottom bar, same controls. Error, empty and loading states inside a card or RoomEmpty/RoomLoading as the parts give them.

HADITH ROOM. Drawing BOOKS with `drawingState = DrawingState(books = <indexes 0..5 of the Six Books on this device, in shelf order: bukhari, muslim, abudawud, tirmidhi, nasai, ibnmajah; check how Home computes downloadedBooks and reuse it>)`. Because the drawing now shows the six spines, the hand-made spine stack goes. The Six Books tab becomes, as in the mock-up, one sheet of six grouped rows: book name, "7,581 hadith" and a short status under it, and at the end a chevron when the book is on the device or a round download button when it is not. Row states: not downloaded, queued, downloading (percent plus RoomRow progress line), preparing, ready, failed (error text plus info icon). Keep the behaviour behind the spines: tapping a ready row opens the book; tapping a row that is not downloaded, or its button, starts the download with the existing metered confirm; a downloading row shows a cancel button; removing a downloaded book must stay reachable with one visible control, not only a long press: put a 48dp "more" RoomMenu (Remove) at the end of ready rows before or instead of the chevron, choose what stays uncluttered. The Arabic name may go at the end of the text or be dropped if it does not fit; say which. Keep test tags where the element still exists (hadithbook_row_*, hadithbook_download_*, hadithbook_remove_*, hadithbooks_download_all, hadithbooks_shelf, hadithbooks_confirm, hadithbooks_status). Spoken status and the polite live region for the active download stay (quarter steps). HadithRoomTest has a test that picks a spine and checks the book below: rewrite it for the new behaviour (row opens or downloads) without losing coverage of any state. "Download all", its size line, the intro and the source line go in one card under the rows. Delete spine code and strings that nothing uses any more, in both languages.
Essentials and Saved: active chips and topic heading inside a card at the top, then hadith as grouped rows; Topics as grouped rows with the subtopic chips below; empty states in a card. Six Books results, chapters, section: grouped rows; the jump field and filters in a first card. Hadith detail: the Arabic text, translation and grades in cards; hadith Arabic is not Quran text but keep its size and line height; bottom action bar as a glass card. `HadithEntryCard` takes an optional `place` and is grouped like a row, used by Search too.

SEARCH. Room NEUTRAL, no drawing (`drawing = null`), search field in the panel, scope tabs, results: per section, a bare heading is fine only if there is no drawing, then grouped rows. Highlighting unchanged. Chips, facet hint and "no books" line unchanged in behaviour. Filter sheet: choices as glass parts.
