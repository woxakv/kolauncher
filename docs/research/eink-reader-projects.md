# What KoLauncher could adopt from four e-ink reader firmwares

Researched 2026-12-10. Question: which features of CrossPoint, CrossInk, Inx and PapyriX are launcher-sized and could fit KoLauncher as a Page, Launcher widget, Reading widget, Settings option or screen?

## How to read this

- All four projects are ESP32 firmware for small e-ink readers (Xteink X3/X4 and similar). They render books themselves; KoLauncher does not (KOReader does). So "launcher-sized" here means their home, library, stats, sleep-screen and navigation layers, never their reader engine.
- Links are to the default branch (`develop` for CrossPoint, `main` for the others) as fetched on 2026-12-10. They are not pinned to commits and may drift.
- "Verified" means I read it in the repo's own docs or source. Anything from my own knowledge or inference is marked **unverified**.
- Effort: S is under a day, M is a few days, L is a week or more, including tests and docs in this repo's style.
- E-ink cost is judged for KoLauncher on Android. None of the four projects runs on Android, so none of their refresh numbers transfer; I only borrow ideas.
- KoLauncher's current state comes from `GLOSSARY.md`, `docs/` and a few domain source files in this repo. Where I could not tell whether something already exists, I say so.

## Already built or decided (not suggested)

Checked against the docs and source so the list below does not repeat them.

| Idea seen in the repos | KoLauncher status |
| --- | --- |
| Hide finished books on a shelf | Built: `BookshelfSettings.hideFinished`, `CoverMarks.finished` (`domain/library/GetBookshelfUseCase.kt`) |
| Sort by title, author, series, recently opened or added | Built: `BookshelfOrder` has LATEST_OPENED, LATEST_ADDED, SERIES_NUMBER, TITLE, AUTHOR |
| Progress bar and check mark on covers | Built: `CoverMarks` |
| Current book with cover, progress and time remaining | Built: Currently Reading widget |
| Streak, heatmap, daily stats | Built: Stats screen and Reading widgets |
| Swipe-up menu on Home | Built in Android form: swipe up opens the app drawer |
| Swipe sideways past the edge to switch | Built: Pages, plus Slide between pages |
| Custom font, theme colours, dark mode, UI scale | Built: Paper and Ink, Design tokens, Card fill, custom font, E-ink preset |
| Settings export | Built: Backup |
| Dictionary lookup, Wi-Fi transfer, OPDS, Calibre, OTA, KOReader sync server | Out: the launcher has no network access (`docs/reading-sources.md`), and KOReader owns reading and lookup |
| Games, Pomodoro, printer, LocalSend (PapyriX Apps menu) | Out of the Minimal launcher idea; PapyriX itself calls them separate from reading |

## CrossPoint Reader

Repo: <https://github.com/crosspoint-reader/crosspoint-reader>. The upstream. Its scope doc says it is deliberately narrow, "efficient, open-source reading experience", and sends stats and extras to forks ([SCOPE.md](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/SCOPE.md)).

**Home screen.** Opens on the most recent book, with entries for Browse Files, Library, File Transfer and Settings; the Lyra theme shows reading progress under the title ([USER_GUIDE.md, section 3.1](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#31-home-screen)). Themes are Classic, Lyra, Lyra Extended (3 books) and RoundedRaff, from the same guide's Display settings. Source: [`src/activities/home/HomeActivity.cpp`](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/src/activities/home/HomeActivity.cpp), [`src/components/themes/lyra/`](https://github.com/crosspoint-reader/crosspoint-reader/tree/develop/src/components/themes/lyra).

**Library.** An index of up to 4,096 books, three tabs (Recent, Title, Author), sort direction shown by an arrow on the tab, search, long-press book options, and a "Hide New Files in Recent" setting ([USER_GUIDE.md, section 3.4](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#34-library-screen)). Index code: [`lib/LibraryIndex/`](https://github.com/crosspoint-reader/crosspoint-reader/tree/develop/lib/LibraryIndex).

**Navigation.** A swipe-down Control Center on touch devices with night mode, "refresh the screen", rotation and frontlight ([USER_GUIDE.md, section 1](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#control-center-and-frontlight)). Lists move a page at a time on a held direction ([section 3.3](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#33-browse-files-screen)).

**E-ink UX.** "Refresh Frequency" does a full refresh every 1, 5, 10, 15 or 30 pages "to reduce ghosting" ([section 3.6.1](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#361-display)). Sleep screens include Cover, Cover + Transparent overlay and a random image from `.sleep/` ([section 3.7](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#37-sleep-screen)). Power-button double click can toggle the frontlight.

**Not adoptable:** reader engine, file browser with delete and rename (KoLauncher never writes to the Books folder), Wi-Fi workflows, SD plugins ([docs/sd-plugins.md](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/docs/sd-plugins.md)).

## CrossInk

Repo: <https://github.com/uxjulia/CrossInk>. A personal fork of CrossPoint "with a focus on improved fonts and minimal reading stats" ([README](https://github.com/uxjulia/CrossInk/blob/main/README.md)). It does not take pull requests. The richest source of launcher-sized ideas, because it adds stats and home layouts.

**Home screen.** Themes: Lyra, Lyra Extended, Lyra Carousel, Minimal ("a large book cover"), Dashboard ("current book cover and reading stats") and Cover Grid ("the current book and up to six additional covers") ([USER_GUIDE.md, section 3.6.1](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#361-display)). The Dashboard source draws Time Left, Progress, Time, Daily average, Pages per minute, Sessions, Average session, Started date, an estimated finish date, a streak and a "Morning / Afternoon / Evening / Night reader" badge ([`DashboardTheme.cpp`](https://github.com/uxjulia/CrossInk/blob/main/src/components/themes/dashboard/DashboardTheme.cpp)).

**Library.** Search by title or author; sort by Date Added, Title, Author, Recently Opened, Series or Genre; list or cover-grid view for Recently Opened; options to hide finished books and filter by format ([section 3.4](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#34-library-screen)).

**Navigation.** On Minimal and Dashboard, swipe down opens Settings, right opens the file browser or Library, up opens a shortcut menu, left shows the next recent book ([docs/touch-navigation.md](https://github.com/uxjulia/CrossInk/blob/main/docs/touch-navigation.md)). A configurable Quick Actions menu with slots such as Force Refresh, Reading Stats and Browse Files ([`src/QuickActions.h`](https://github.com/uxjulia/CrossInk/blob/main/src/QuickActions.h)).

**E-ink UX.** Sleep modes include Reading Stats, Minimal, Minimal Stats, Dashboard, Cover Overlay and Quick Resume ([section 3.7](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#37-sleep-screen)). The Time Left estimate "is based on how fast you have been reading recently", with a "Reset Reading Pace" action ([docs/reader-features.md](https://github.com/uxjulia/CrossInk/blob/main/docs/reader-features.md#time-left)). Per-book stats can be opened from the Library without opening the book ([Reading Stats](https://github.com/uxjulia/CrossInk/blob/main/docs/reader-features.md#reading-stats)).

**Not adoptable:** Focus Reading and Guide Dots (reader rendering), "Move finished books to Read folder" (writes to the Books folder), stats sync between devices (network and a server), Nearby sync.

## Inx

Repo: <https://github.com/obijuankenobiii/inx>. A CrossPoint fork that "completely reimagines the user interface with tabbed navigation" (the claim is CrossPoint's own description of it, in the [CrossPoint README](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/README.md)). Inx's own `USER_GUIDE.md` is stale (it still lists a four-button early version), so I used its README and source instead.

**Home screen and navigation.** Five tabs: Recent, Library, Settings, File Transfer, Statistics ([README](https://github.com/obijuankenobiii/inx/blob/main/README.md); `TAB_COUNT = 5` in [`src/activity/Menu.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/Menu.h)). The Recent tab has switchable layouts: grid, flow carousel, book list (thumbnail, title, author, progress), 3x3 icon grid, single latest cover ([`RECENT_LIBRARY_MODE` in `src/state/SystemSetting.h`](https://github.com/obijuankenobiii/inx/blob/main/src/state/SystemSetting.h)). A home drawer lists Recents, Bookmarks, Annotations, Dictionary, Favorites ([`HomeMenuDrawer.ipp`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/components/recent/HomeMenuDrawer.ipp)).

**Library.** Views: folders, flat list, tags, cover shelf; sorts include "reading state first (reading, then unfinished, then completed)", favorites first, and user tags; 9 items per page, 12 in grid ([`src/activity/page/LibraryActivity.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/LibraryActivity.h)).

**Statistics tab.** A global overview then one book at a time: "Total hours", "Avg. min/session", "Pages read", "Pages per min", books finished and opened, and "N% of your books are finished" ([`StatisticActivity.cpp`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/StatisticActivity.cpp), [`Statistics.h`](https://github.com/obijuankenobiii/inx/blob/main/src/state/Statistics.h)). Global totals load from one small snapshot file for speed; Refresh rescans.

**E-ink UX.** The README lists "Optional half refresh when opening main tabs" and sleep screens Recent book, Transparent cover and Date/time ([README, Display](https://github.com/obijuankenobiii/inx/blob/main/README.md)). Three clock styles with a refresh interval of 10 to 60 minutes (`SLEEP_CLOCK_STYLE`, `SLEEP_CLOCK_REFRESH_INTERVAL` in `SystemSetting.h`).

**Not adoptable:** tags stored by the firmware (KOReader has its own collections, see candidate 7), image rendering, web font builder.

## PapyriX

Repo: <https://github.com/bigbag/papyrix-reader>. A fork with custom themes, FB2/Markdown and extra apps ([README](https://github.com/bigbag/papyrix-reader/blob/main/README.md)).

**Home screen.** Cover, title and author of the open book, and a four-button bottom bar: Read, Books, Apps, Settings ([docs/user_guide.md, section 3.1](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)). Books (Recent) keeps the last ten, shows progress and read time per row, and has a Book Stats view with Progress, Time read and Sessions (section 3.2 of the same guide).

**Apps.** Clock with faces Big, Analog, Retro, Flip and Day & Night, and a power-saving mode that sleeps between minute updates (section 3.8; source [`src/apps/ClockApp.cpp`](https://github.com/bigbag/papyrix-reader/blob/main/src/apps/ClockApp.cpp)). Pomodoro and four games sit beside it.

**Customisation.** Themes are INI files in `/config/themes/` (colours, selection, margins, fonts), up to 16 ([docs/customization.md](https://github.com/bigbag/papyrix-reader/blob/main/docs/customization.md)).

**E-ink UX.** "Pages Per Refresh" 1/5/10/15/30; a "Sunlight Fading Fix" that powers down the panel after each refresh (adds roughly 100 to 200 ms per page turn, hardware specific); Keep Page sleep screen; a sleep image picker with Random ([user_guide.md, section 3.5 Screen](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)).

**Not adoptable:** games, Pomodoro, printer, LocalSend, Calibre, recycle bin, firmware update flows.

## Candidates

Each row: where it lives, what it means here, e-ink cost, effort.

### 1. Library screen with search and sort

- **Seen in:** all four. CrossPoint [Library](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#34-library-screen), CrossInk [Library](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#34-library-screen), Inx [`LibraryActivity.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/LibraryActivity.h), PapyriX Books.
- **Here:** a Library tab next to Stats and Vocabulary in the hub (only with the Books folder granted). Rows of cover thumbnail, title, author, progress; a search box; sort Recent, Title, Author, Series (the `BookshelfOrder` rules already exist in domain). Tap opens the book in KOReader. Today the Library is visible only through Bookshelf and Next in series widgets, so there is no way to find a book that is not on a shelf.
- **E-ink cost:** low if the list is paged (see candidate 8) and has no animation. The cover loads are the Library scan that widgets already do.
- **Effort:** L.
- **Caveat:** ADR 0003 rejected "a richer native version inside the launcher" of the Reading widgets because it needs two UIs. A Library screen is a different thing (browsing, not a widget twin), but it is close enough that it should get its own ADR before work starts. The CrossInk docs also warn big folders are slow on-device; KoLauncher has a phone-class CPU, so that limit does not carry over (**unverified** for e-ink Android devices with weak CPUs).

### 2. Page presets ("Minimal", "Reading dashboard")

- **Seen in:** CrossInk Minimal and Dashboard themes ([section 3.6.1](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#361-display), [`DashboardTheme.cpp`](https://github.com/uxjulia/CrossInk/blob/main/src/components/themes/dashboard/DashboardTheme.cpp)); CrossPoint Lyra and Lyra Extended; Inx Recent layouts.
- **Here:** when adding a Page, offer templates built from existing parts, for example Minimal (Clock + App List) and Reading dashboard (Currently Reading + Reading Stats + Next in series). No new widgets; just saved layouts, close to what a Backup already stores. Fits the open issues about the Minimal launcher guide (#79, #80).
- **E-ink cost:** none beyond the widgets chosen.
- **Effort:** S to M. Needs a decision on which widgets are offered when no KOReader folder is set.

### 3. Library-wide stats tiles

- **Seen in:** Inx ([`StatisticActivity.cpp`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/StatisticActivity.cpp): books finished and opened, "% of your books are finished", avg minutes per session, pages per minute, total hours); CrossInk (total books read, average session time, pages per minute, [Reading Stats](https://github.com/uxjulia/CrossInk/blob/main/docs/reader-features.md#reading-stats)).
- **Here:** extra tiles on the Stats screen and, optionally, in the Reading Overview widget: Books finished (of N in the Library), average session, pages per minute. I could not tell from `docs/features.md` whether these exist (it lists a streak tile, a Week/Month/Year/All-time table, heatmap and graphs); check before building. "Finished" is already read from KOReader's sidecar (the `status = "complete"` cases in `CurrentBookRepositoryImplTest`).
- **E-ink cost:** none; static numbers.
- **Effort:** S.

### 4. Recent-pace time left and estimated finish date

- **Seen in:** CrossInk. [Time Left](https://github.com/uxjulia/CrossInk/blob/main/docs/reader-features.md#time-left) uses recent speed and survives jumps; [`DashboardTheme.cpp`](https://github.com/uxjulia/CrossInk/blob/main/src/components/themes/dashboard/DashboardTheme.cpp) has `estimateFinishDateFromDailyPace` and shows Started and Est. finish dates.
- **Here:** the launcher estimates time remaining from `total_read_time / total_read_pages` over the whole book (`docs/reading-sources.md`). Offer a recent-pace estimate (last N sessions from `page_stat_data`) and an "Est. finish" date line in Currently Reading and in the Stats book view. No setting is needed; maybe one line in Settings to pick "whole book" or "recent".
- **E-ink cost:** none.
- **Effort:** S to M. The finish date needs a sensible rule for days read per week; CrossInk's exact rule I did not trace, **unverified**.

### 5. Lock-screen cover or stats

- **Seen in:** CrossPoint ([sleep screen: Cover, Cover + Transparent](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#37-sleep-screen)), CrossInk ([Reading Stats, Minimal Stats, Cover Overlay](https://github.com/uxjulia/CrossInk/blob/main/docs/user-guide.md#37-sleep-screen)), Inx (recent book, date and time), PapyriX ([Cover, Keep Page](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)).
- **Here:** Android has no sleep screen the launcher owns, but `WallpaperManager` can set the lock-screen wallpaper separately (`FLAG_LOCK` and `setBitmap` are listed in the [API reference](https://developer.android.com/reference/android/app/WallpaperManager)). A Settings option "Lock screen shows the current book's cover" (or a stats card) that refreshes when the current book changes. This is the closest Android analogue of what every project calls its best e-ink feature, since an e-ink panel keeps showing the last image for free.
- **E-ink cost:** low and one-off: one image per book change; no animation.
- **Effort:** M.
- **Unverified:** the permission and manifest requirements; whether e-ink OEM ROMs honour a separate lock wallpaper; it overwrites the user's own lock wallpaper, so it must be opt-in and reversible. It also changes a system setting outside the launcher, which the project has not done before (it already holds the lock-screen accessibility permission for double tap, see `docs/pages-and-drawer.md`).

### 6. "Refresh screen" action and ghost clearing

- **Seen in:** CrossPoint [Control Center refresh](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#control-center-and-frontlight) and "Refresh Frequency"; CrossInk Quick Actions "Force Refresh" ([`QuickActions.h`](https://github.com/uxjulia/CrossInk/blob/main/src/QuickActions.h)); Inx "half refresh when opening main tabs"; PapyriX "Pages Per Refresh".
- **Here:** a gesture or shortcut target that flashes the screen black then white to clear ghosting, plus an optional "clear ghosting when returning Home". Fits the E-ink preset.
- **E-ink cost:** it is the cost: one visible flash per use. Useful only on e-ink; hide it otherwise.
- **Effort:** S for the overlay.
- **Unverified and the main risk:** whether an app-drawn black/white overlay triggers a full panel refresh on Android e-ink devices; many use vendor refresh modes that an app cannot choose. `QA.md` already tracks ghosting on the Palma, so the owner can test this cheaply before committing.

### 7. Bookshelf filters: KOReader Favorites, in progress

- **Seen in:** Inx (favorites first, reading-state sort, [`LibraryActivity.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/LibraryActivity.h)); CrossInk (hide finished, series and genre, Library settings).
- **Here:** Bookshelf currently filters by one author or series. Add "In progress" and "KOReader Favorites". KOReader keeps its default collection named `favorites` in `settings/collection.lua` ([`frontend/readcollection.lua`](https://github.com/koreader/koreader/blob/master/frontend/readcollection.lua)), so the launcher could read it like `history.lua` (LuaJ is already used). `hideFinished` already exists, so "In progress" is mostly a filter on progress above 0 and not finished.
- **E-ink cost:** none.
- **Effort:** M. Collections are KOReader data; keep the launcher read-only. Whether a fixed per-shelf filter model ("at most one filter", `GLOSSARY.md`) still fits needs a look.
- **Unverified:** the collection file's exact on-disk shape in current KOReader releases beyond what the source above shows.

### 8. Paged lists (no fling scroll)

- **Seen in:** Inx (9 items per page, `BOOK_ITEMS_PER_PAGE`, [`LibraryActivity.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/LibraryActivity.h)); CrossPoint "hold a direction to move a page at a time" ([section 3.3](https://github.com/crosspoint-reader/crosspoint-reader/blob/develop/USER_GUIDE.md#33-browse-files-screen)); PapyriX 8 entries per page in the sleep image list.
- **Here:** an Appearance option "Page-by-page lists" for the app drawer, Vocabulary word list and a Library screen: tap-zone or arrow buttons move a screenful, with "Page 2 of 6". The Bookshelf set bar is already this idea for covers. Pairs with Reduce animations.
- **E-ink cost:** this is an e-ink saver: one refresh per screenful instead of a stream of partial updates while scrolling. Whether the existing drawer causes visible trails on a Palma I did not test.
- **Effort:** M. Note the glossary reserves "Page" for a home screen, and the Bookshelf label already says "Page 1 of 5" for a set; a third meaning needs care. Use "screen" or "set" in code and docs.

### 9. Bookshelf list style

- **Seen in:** Inx book-list layout, thumbnail left with title, author and progress ([`RECENT_BOOK_LIST` in `SystemSetting.h`](https://github.com/obijuankenobiii/inx/blob/main/src/state/SystemSetting.h)); PapyriX Books rows with progress and read time ([user_guide.md, section 3.2](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)); CrossInk compact or expanded rows.
- **Here:** a per-Bookshelf option "Covers" or "List". Because cover matching is fail-closed (`docs/reading-sources.md`), a list always has a readable title even when a cover is missing.
- **E-ink cost:** none; text renders crisper than small covers.
- **Effort:** M. Glance widget layout limits apply (ADR 0003).

### 10. Per-book stats from a Bookshelf tap

- **Seen in:** CrossInk (long-press a book in Library, then Reading Stats, [docs](https://github.com/uxjulia/CrossInk/blob/main/docs/reader-features.md#reading-stats)); PapyriX Book Stats ([section 3.2](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)); Inx per-book view ([`StatisticActivity.h`](https://github.com/obijuankenobiii/inx/blob/main/src/activity/page/StatisticActivity.h)).
- **Here:** a Hosted widget gives only one tap target. A per-widget setting "A tap opens: KOReader or Book stats" would open a launcher screen with that book's totals, sessions and finish estimate. A Library screen (1) could carry the same view on a long press.
- **E-ink cost:** none.
- **Effort:** M.

### Lower-ranked

- **Quick actions sheet** (CrossInk [`QuickActions.h`](https://github.com/uxjulia/CrossInk/blob/main/src/QuickActions.h), [Home menu](https://github.com/uxjulia/CrossInk/blob/main/docs/touch-navigation.md)): one gesture opens a list of up to N user-picked shortcuts. Today gestures bind one app or shortcut per edge swipe (`domain/gestures/Gestures.kt`). Cost: a dialog, no animation. Effort M. Overlaps with the drawer and pinned shortcuts, so the gain is small.
- **Clock faces** (PapyriX Big, Analog, Retro, Flip, Day & Night, [section 3.8](https://github.com/bigbag/papyrix-reader/blob/main/docs/user_guide.md)): the Clock widget has alignment, app and show date only (`Page.kt`). Faces are cheap to add but every minute change is a partial refresh. PapyriX itself added a power-saving mode for that reason. Offer "update every 5 minutes" if faces ship. Effort M. Not reading related.
- **Time-of-day reader badge** ("Morning reader", CrossInk `DashboardTheme.cpp`): a gimmick; a time-of-day histogram from `page_stat_data` is the useful version. Effort S to M.
- **Theme files** (PapyriX [customization.md](https://github.com/bigbag/papyrix-reader/blob/main/docs/customization.md)): Backup and Paper and Ink already cover this.
- **Frontlight schedule and brightness panel** (CrossInk Display, PapyriX Screen): vendor-specific hardware APIs on Android, **unverified** and outside launcher scope.

## Ranked shortlist

Ranked by value for a launcher whose job is to reach books, stats and vocabulary, against effort and e-ink cost.

| # | Candidate | Surface | Effort | E-ink cost |
| --- | --- | --- | --- | --- |
| 1 | Library-wide stats tiles (3) | Stats screen, Reading Overview | S | none |
| 2 | Recent-pace time left and finish date (4) | Currently Reading, Stats | S to M | none |
| 3 | Library screen with search and sort (1) | New hub tab | L | low if paged |
| 4 | Page presets (2) | Add-a-Page flow | S to M | none |
| 5 | Lock-screen cover or stats (5) | Settings option | M | low, one-off |
| 6 | Paged lists option (8) | Appearance setting | M | reduces refreshes |
| 7 | Bookshelf filters: Favorites, In progress (7) | Bookshelf settings | M | none |
| 8 | Refresh screen action (6) | Gesture target, E-ink preset | S | one flash, by design |
| 9 | Bookshelf list style (9) | Bookshelf settings | M | none |
| 10 | Per-book stats from a tap (10) | Bookshelf tap setting, screen | M | none |

Notes on the order: 1 and 2 are small, need no new permission and only read data the launcher already parses. 3 is the biggest gap every project fills, but it needs an ADR first (candidate 1 caveat), so it ranks below the cheap wins. 5 is the one idea all four projects share and the most e-ink-native, but its Android behaviour is unverified. 8 would rank higher if an overlay flash is confirmed to clear ghosting on a real device.

## What I could not verify

- Behaviour on real Android e-ink devices for candidates 5, 6 and 8. None of the four projects runs on Android.
- Exact finish-date rule in CrossInk (`estimateFinishDateFromDailyPace`); I read the function name and call site, not its full logic.
- Whether KoLauncher's Stats screen already shows books-finished, average session or pages per minute (candidate 3).
- Inx's own `USER_GUIDE.md` is out of date; Inx details come from its README and headers. The "tabbed navigation" description of Inx also comes from the CrossPoint README.
- Star counts, activity and licence details were not used for any claim; CrossPoint's licence shows as unrecognised by the GitHub API (`NOASSERTION`), so check licence compatibility with this repo's GPLv3 (ADR 0001) before copying any code or assets rather than ideas. Everything above is ideas only.
- The Android WallpaperManager permission and OEM behaviour (candidate 5).
