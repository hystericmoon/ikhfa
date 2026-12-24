# Task 5 Verification: Hadith room and Unified Search

Line-by-line check against `docs/rooms/FEATURES.md` sections 2, 3 and 4.

## Section 2, Unified Search

## Section 3, Hadith hub (`ui/hadith/HadithRoom.kt`, `HadithScreen.kt`, `HadithSheets.kt`, `HadithHifzSheet.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Entry from Home, search hit and `hadith?hadithId` link | `ui/shell/HadithRoutes.kt` hosts one `HadithRoom`. Home opens `defaultHadithTab()`: Six Books if a book is downloaded, else Essentials |
| Library, Saved, Topics and Six Books screens | One `RoomScaffold(Room.HADITH)` with swipeable tabs Six Books, Essentials, Saved, Topics |
| Title and source subtitle | Title "Hadith"; status line counts books and hadith on the device; the HadeethEnc source is in the Essentials and Saved footer and the detail sheet |
| Back to Home (`hadith_back_btn`) | Room back button, found by its label "Back". The tag is gone: `ui/room` cannot tag it |
| Search field (`hadith_search_input`) | Header Search action (`hadith_search_btn`) opens a field in place of the title |
| Filter button with count (`hadith_filter_btn`) | Header Filters action on Essentials and Saved, with a count badge and "Filters, N active" |
| Category strip | Heading = current topic with "Change topic", which opens Topics (one place to choose) |
| Active topic chip (`hadith_active_topic_chip`) | `RoomChip`, plus one for the category and for each sheet filter |
| Loading | `RoomLoading` under the heading |
| Offline error and Retry | Error block in the list (`hadith_retry_btn`) |
| Empty and filter-empty, Reset filters, Load more | Empty block in the list (`hadith_reset_filters_btn`, `hadith_load_more_btn`) |
| Card list (`hadith_list`, `hadith_card_<id>`) | Flat rows: title, "On this device", grade, source, bookmark toggle. Saved uses `hadith_saved_list` |
| Saved item not on the device | "Saved hadith #N" / "Not available offline" row |
| Saved empty | Mark, "Nothing saved yet.", "Browse essentials" |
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
| No results, clear filters, download other books | Kept, same tags |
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
