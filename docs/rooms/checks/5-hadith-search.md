# Task 5 Verification: Hadith room and Unified Search

Line-by-line check against `docs/rooms/FEATURES.md` sections 2, 3 and 4.

## Section 2, Unified Search (`ui/search/*`, `ui/shell/HadithRoutes.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Top bar "Search & Topics" and back (`unified_search_back_btn`) | Neutral `RoomScaffold`; back button and the title "Search" sit in `titleContent`. Pressing the title brings the query field back after scrolling |
| Search field (`unified_search_input`) | Large `RoomTextField` in the header. Focus and keyboard on first visit with a blank query only; keyboard Search key hides it. Placeholder is now short ("Word or 2:255"); the longer examples stay in the no-results hint |
| Scope tabs (`search_scope_{all,quran,hadith,notes,topics}`) | Room tabs with Tab role and selection; no swiping (one scope in state at a time) |
| `search_scope_row` tag | **Not placed**: the scaffold's tab row takes no modifier. No test used it |
| Filters button with count (`search_filter_button`) | Header action (shared `components/FilterAction.kt`); number shown and spoken "Filters, N on"; only in All, Quran and Hadith |
| Removable active filters (`search_facets_row`, `search_active_*`) | `RoomChip`s above the results. The row is there only when a filter is on |
| Indexing | `RoomLoading`, header stays |
| Searching with nothing to show yet | `RoomLoading` labelled "Searching" |
| Curated topics (`topic_card_<id>`) | Flat rows: title, subtitle, ayah count, expanded or collapsed spoken; preview ayat inline in the Quran result style |
| Topics query that matches no topic | "No results" (before: a bare heading) |
| Facet browse line | Quiet line above the results |
| No results, with "Clear all" when filtered | `RoomEmpty` |
| Notes empty | `RoomEmpty` "No notes yet" with a line saying how to add one |
| Quran hits, Read and Recite, juz | Flat result: "Al-Baqara 2:153, juz 2", Arabic drawn as before, translation. Tap reads; mic button and custom actions recite (`search_quran_hit_<s>_<a>`, `search_recite_<s>_<a>`) |
| Hadith hits (`search_hadith_hit_<id>`) | One node: title, "source, grade", snippet |
| Six Books hits and "See all" (`search_books_see_all`) | Heading with action, then `HadithEntryCard` (unchanged signature) |
| Note hits | "Your note on Al-Mulk 67:2" and the note; tap reads (`search_note_hit_<s>_<a>`) |
| Section headings with counts | "Quran (N)" and so on, marked as headings |
| Filter sheet (`search_filter_sheet`, `search_filter_sheet_content`) | `RoomSheet` "Filters"; scope labels when both apply |
| Juz All + 1 to 30 (`search_facet_juz*`) | "All" bar and a grid of 48dp radio cells; selected is filled, ringed and bold |
| Revealed, Memorization, Collection, Grade (`search_facet_*`) | Wrapping radio buttons, filled and ticked (private `SearchChoice`, because `RoomChoice` broke "Medinan" across two lines) |
| Offline only (`search_facet_offline`) | `RoomSwitchRow` |
| "Clear all", "Show N results" (`search_clear_filters_btn`, `search_filter_show`) | Pinned `RoomButtonRow` |

### New
- Match marks: `SearchHighlights.kt`. Translation, hadith and note text get a gold wash and bold. On Quran text the wash and underline are painted behind the unchanged text, placed by word position.
- No books downloaded: a line and "Open Six Books" (`search_no_books`, `search_open_six_books`) in the Hadith scope, and under All beside other results (not on the All no-results screen).
- `QuranSearchHit.matchWords` added so marks can be mapped. Search behaviour is unchanged.

### Private parts that could move to `ui/room`
`SearchChoice`, `SearchHeading` (heading with a tagged action), the placeholder colour override (on a room colour `muted` equals `ink`, so placeholders look typed).

## Section 3, Hadith hub (`ui/hadith/HadithRoom.kt`, `HadithScreen.kt`, `HadithSheets.kt`, `HadithHifzSheet.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Entry from Home, search hit and `hadith?hadithId` link | `ui/shell/HadithRoutes.kt` hosts one `HadithRoom`. Home opens `defaultHadithTab()`: Six Books if a book is downloaded, else Essentials |
| Library, Saved, Topics and Six Books screens | One `RoomScaffold(Room.HADITH)` with swipeable tabs Six Books, Essentials, Saved, Topics |
| Title and source subtitle | Title "Hadith"; status line depends on the tab: Six Books counts books on the device, Saved "N saved", Essentials and Topics "Explained hadith from HadeethEnc"; the source is also in the list footer and the detail sheet |
| Back to Home (`hadith_back_btn`) | Room back button, found by its label "Back". The tag is gone: `ui/room` cannot tag it |
| Search field (`hadith_search_input`) | Header Search action (`hadith_search_btn`) opens a field in place of the title |
| Filter button with count (`hadith_filter_btn`) | Header Filters action on Essentials and Saved, with a count badge and "Filters, N on" (shared `components/FilterAction.kt`) |
| Category strip | Heading "Essentials", or "Topic" when one is picked (the chip names it), with "Change topic", which opens Topics |
| Active topic chip (`hadith_active_topic_chip`) | `RoomChip`, plus one for the category and for each sheet filter |
| Loading | `RoomLoading` under the heading |
| Offline error and Retry | Error block in the list (`hadith_retry_btn`) |
| Empty and filter-empty, Reset filters, Load more | Empty block in the list (`hadith_reset_filters_btn`, `hadith_load_more_btn`) |
| Card list (`hadith_list`, `hadith_card_<id>`) | Flat rows: title, "On this device", grade, source, bookmark toggle. Saved uses `hadith_saved_list` |
| Saved item not on the device | "Saved hadith #N" / "Not available offline" row |
| Saved empty | Mark, "Nothing saved yet", how to save one, "Browse essentials" |
| Load more and attribution footer | Kept |
| Topics (`hadith_topics_list`) | Flat rows with counts; sub-topics as 48dp buttons; picking goes to Essentials |
| Filter sheet (offline switch, collection, grade, reset, Done) | `RoomSheet` with `RoomSwitchRow` and `RoomChoice`; same tags |
| Detail sheet | `RoomSheet`: title and bookmark, Arabic, "grade, source" line, translation, explanation, benefits, vocabulary, source, HadeethEnc.com button, "Memorize this hadith" pinned (`hadith_memorize_btn`) |
| Detail loading and error (`hadith_detail_error`, `hadith_detail_retry_btn`) | `RoomSheet` |
| Hifz sheet: hide styles, progress, hints, errors, permission, Start/Stop, Reset, Close | `RoomSheet`; four styles in two rows; Start/Stop (`hadith_hifz_mic_btn`) and Reset pinned |
| Hifz words and status colours | Covered words are ink bars, announced "Hidden word", never read. Said words are plain; a slip has a gem below and a spoken status, as in Recite |

## Section 4, Six Books (`ui/hadithbooks/SixBooksShelf.kt`, `HadithBooksScreen.kt`, `HadithBooksComponents.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Step back detail > section > chapters > shelf | Room back and system back (`HadithRoom`) |
| Title: book name inside a book | Compact header with no tabs. The citation is the content heading |
| Back button (`hadithbooks_back_btn`) | Room back button, found by its label. The tag is gone |
| Loading (states null) | `RoomLoading` |
| Search field (`hadithbooks_search_input`) | Header Search action, shown once a book is installed |
| Shelf (`hadithbooks_shelf`), six book rows (`hadithbook_row_<key>`) | Stack of six spines (radio buttons) and one block for the selected book |
| Book row: name, Arabic name, counts, status, progress | Block under the stack; a spine shows percent, progress line, busy gem, tick or failure mark |
| Open book (row tap) | "Open" button (`hadithbook_open_<key>`) |
| Download, Cancel, Retry, Remove | Buttons in the block, same tags and spoken labels |
| Intro, Download all / other books, device size, source line | Below the block (`hadithbooks_download_all`) |
| Metered and remove confirmations (`hadithbooks_confirm`) | Private copy of `RoomDialog` so the button keeps its tag |
| Failure texts (network, checksum, storage) | Status line in the error colour with an info mark |
| Filter pills (All, books, Hide weak) | Filters action (`hadithbooks_filter_btn`) opens a sheet with the same tags; active ones are chips |
| Grade chip (`hadithbooks_filter_grade`) | `RoomChip` above the results |
| Count line, keep typing, searching | Kept (`hadithbooks_count`) |
| No results, clear filters, download other books | Kept, same tags; no "0 results" line above it |
| Results and Show more | Flat `HadithEntryCard` rows with the gold match mark (`hadithbooks_load_more`) |
| Chapter jump, missing number message | `RoomTextField` and "Go" (same tags) |
| Chapters and section lists | Flat rows; section heading |
| Detail: citation, chapter, Arabic, translation, missing notices | Flat on paper |
| Grades card | Quiet "grader: grade · source" line; all graders listed under "Grades" when there is more than one; full source line at the end |
| Copy, Share | Header actions; "Copied" toast and tick |
| Previous, Next | Bottom bar |

## Could not place
- `hadith_back_btn` and `hadithbooks_back_btn` tags: two tests now find the back button by its label, as the Quran list test does.

## Not checked
- On a real phone: swiping between tabs, TalkBack, the spine animation, the toast, a real download.
