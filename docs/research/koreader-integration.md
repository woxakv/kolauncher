# What KoLauncher can learn about integrating with KOReader

Research date: 2026-12-10. Primary sources only: the three repos' own code and docs, plus
LocalSend's own Android manifest and developer.android.com for platform facts. Every link is pinned to the commit read.

| Repo | Commit read |
| --- | --- |
| [koreader/koreader](https://github.com/koreader/koreader) | `9daeac5` |
| [koreader/android-luajit-launcher](https://github.com/koreader/android-luajit-launcher) (the Android shell; koreader pins it as the submodule `platform/android/luajit-launcher` at `e0c3c86`, [see](https://github.com/koreader/koreader/tree/9daeac52afc3d99c923edf75f4b679750fd6faba/platform/android)) | `e0c3c86` (pinned), `cdade4d` (HEAD) |
| [AndyHazz/bookshelf.koplugin](https://github.com/AndyHazz/bookshelf.koplugin) | `15c84aa` |
| [kaikozlov/localsend.koplugin](https://github.com/kaikozlov/localsend.koplugin) | `965eefd` |

Terms follow `GLOSSARY.md`. **RULE** marks anything that would write to KOReader's data and so
breaks "we only read, never modify". **NET** marks anything that needs network access, which
`docs/reading-sources.md` rules out today.

## What is already built (so it is not re-proposed)

From `docs/reading-sources.md`, `docs/widgets.md` and the code: `settings.reader.lua` (`lastfile`),
`history.lua`, `statistics.sqlite3` (`book`, `page_stat_data`), `vocabulary_builder.sqlite3`, StarDict
dictionaries, book files (cover, series), sidecar `metadata.lua` in all three locations (beside the
book, `docsettings`, `hashdocsettings`; `SidecarLocator`), and `bookinfo_cache.sqlite3`
(`CoverBrowserCache`, covers not read). The docs omit the last two, so `reading-sources.md`
is a little behind the code. The sidecar reader takes `summary.status`, `percent_finished`,
`doc_props` and `doc_pages` (`BookProgressDataSource`). Books open through `OpenBookActivity`
with a `file://` ACTION_VIEW aimed at KOReader's package.

## 1. KOReader on-disk data we do not read yet

All paths are under the KOReader data dir. On Android that is `<primary storage>/koreader`
([`datastorage.lua` L16](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/datastorage.lua#L16)).

| Data | File and shape | Source | What it would give the launcher |
| --- | --- | --- | --- |
| Collections | `settings/collection.lua`. One key per collection, each a list of `{ file, order }` plus a `settings` table. `favorites` is the default name. | [`readcollection.lua` L10, L17, L73-L90](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/readcollection.lua#L10) | A Bookshelf filter or source "from a KOReader collection", Favorites, a hand-ordered shelf. Bookshelf.koplugin already offers this ([filter dimension](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_filter.lua#L35-L44)). Cheap: same LuaJ path as `history.lua`. |
| Highlights and notes | Sidecar `annotations`, an array. Fields: `datetime`, `drawer`, `color`, `text`, `note`, `chapter`, `pageno`, `pos0`, `pos1`. | [`readerannotation.lua` L67-L81](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/apps/reader/modules/readerannotation.lua#L67-L81), [`booklist.lua` L418](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/ui/widget/booklist.lua#L418) | A "Highlight of the day" Reading widget next to Word of the day. Old sidecars may hold the legacy `highlight` table instead ([`booklist.lua` L418-L424](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/ui/widget/booklist.lua#L418)). |
| Highlight and note counts | `book.highlights`, `book.notes` columns in `statistics.sqlite3`. | [`statistics.koplugin/main.lua` L464-L478](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/statistics.koplugin/main.lua#L464-L478) | A count badge without parsing every sidecar. The same file is already copied. |
| Rating and finished state | Sidecar `summary` (`status`, `rating`, `modified`). Status is `reading`, `complete` or `abandoned`; unopened books have no sidecar. | [`booklist.lua` L402-L405](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/ui/widget/booklist.lua#L402-L405), [`readerui.lua` L504-L508](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/apps/reader/readerui.lua#L504-L508) | Status is read already. `rating` is not: a star filter or sort. Note an "unread" tab has to be derived (no sidecar). |
| Last position | Sidecar `last_xpointer` (EPUB and other reflowable) or `last_page` (PDF, CBZ). | [`readerrolling.lua` L174, L207](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/apps/reader/modules/readerrolling.lua#L174), [`readerpaging.lua` L159, L167](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/apps/reader/modules/readerpaging.lua#L159) | Mostly for display ("page 112"). `percent_finished` already covers progress. |
| Custom metadata and cover | `custom_metadata.lua` (`custom_props`) and a custom cover file next to the sidecar. | [`docsettings.lua` L20, L374-L407](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/docsettings.lua#L20), used by Bookshelf at [`bookshelf_book_repository.lua` L336-L355](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_book_repository.lua#L336-L355) | Fixes the case where a user corrected a title, author or series in KOReader and our widget still shows the file's. Our fail-closed title matching would stop false-negatives. |
| Book info cache columns not used | `bookinfo_cache.sqlite3` `bookinfo`: `language`, `keywords`, `description`, `has_cover`, `cover_sizetag`, plus the cover as a zstd-compressed raw blitbuffer (`cover_bb_*`). | [`bookinfomanager.lua` L25-L68](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/coverbrowser.koplugin/bookinfomanager.lua#L25-L68) | `description` gives a blurb for a book popup; `language` gives a filter. The cover blob is KOReader-internal (raw pixels, internal type and stride), so reading it is possible but fragile. Could not verify a stable decode. Keep reading covers from the book. |
| Statistics `book` extras | `md5`, `language`, `series`, `last_open`, `total_read_time`, `total_read_pages`. | [`statistics.koplugin/main.lua` L464-L478](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/statistics.koplugin/main.lua#L464-L478) | The `md5` is the same partial MD5 that names `hashdocsettings` folders. It lets us match a book after a rename or move, instead of title matching ([`docsettings.lua` L118-L140](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/docsettings.lua#L118-L140)). |
| Vocabulary review state | `vocabulary` table: `due_time`, `review_time`, `review_count`, `streak_count`, `prev_context`, `next_context`, `highlight`; `title` table has a `filter` flag. | [`vocabbuilder.koplugin/db.lua` L7-L32](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/vocabbuilder.koplugin/db.lua#L7-L32) | Word of the day could prefer words that are due, or show "N words due". Check what the widget uses first. |
| Reading history times | `history.lua`: entries `{ time, file }`. Opening a book also `touch`es the file's mtime. | [`readhistory.lua` L12, L93, L326-L327](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/readhistory.lua#L326) | A "Recent" order that matches KOReader's, and a "last read on" date. Already partly read for the fallback. |
| Bookshelf's own files | `settings/bookshelf/settings.lua`, `hardcover_links.lua`, `position.lua`; `cache/bookshelf/`; a per-book facts SQLite (page counts, cover colour, finished ledger). | [`bookshelf_paths.lua`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_paths.lua), [`bookshelf_settings_store.lua` L31, L92-L115](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_settings_store.lua#L31), [`bookshelf_book_facts_db.lua`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_book_facts_db.lua) | Not recommended. It is a third-party plugin's private schema that can change and may be absent. Mentioned so nobody is tempted. |

Other sidecar state exists (`stats` fallback for pages, `pagemap_*`, `partial_md5_checksum`), see
[`booklist.lua` L407-L416](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/ui/widget/booklist.lua#L407-L416).
`docsettings.lua` also keeps `metadata.<ext>.lua.old` backups and a legacy `history/` dir
([L143-L145, L182](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/docsettings.lua#L143)).

Gotchas that matter for fidelity:

- A new highlight stays in memory until KOReader flushes the sidecar (closing the book,
  suspend), so widgets lag reading. Read from `annotations` plus counts in `statistics.sqlite3`; neither is live.
  Unverified: exact flush timing, I did not trace every flush call.
- The statistics DB has a schema version; on a migration KOReader copies the old file to `statistics.sqlite3.bkp.<from>-to-<to>`
  ([`statistics.koplugin/main.lua` L290-L370](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/statistics.koplugin/main.lua#L290-L370)).
  The `page_stat` view rescales per-page data to the current page count, so query `page_stat`, not raw `page_stat_data`, for per-page maps ([L429-L440](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/statistics.koplugin/main.lua#L429-L440)).
- Bookshelf keeps a "finished ledger" because KOReader's statistics hold no finished flag and a finished
  book's sidecar disappears with its file ([`bookshelf_finished_ledger.lua`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_finished_ledger.lua)).
  Anything that counts "books finished this year" in the launcher has the same hole. A ledger would be launcher-owned (our own storage), so it does not break the rule.

## 2. Intents, URI schemes and launch extras

What KOReader's Android shell actually exposes (manifest at the pinned `e0c3c86`; HEAD differs only in two MIME lines):

- Activity `.MainActivity`, `exported=true`, `launchMode=singleInstance`:
  - `MAIN` + `LAUNCHER` (+ `LEANBACK_LAUNCHER`).
  - `VIEW` + `DEFAULT` + `BROWSABLE`, schemes `file` and `content`, host `*`, with a list of MIME types
    (epub, pdf, fb2, mobi/azw3, cbz, djvu, docx, rtf, html, txt, markdown, images and more), and a second
    filter by `pathPattern` for file extensions.
- A second exported `.TestActivity` with a bare `MAIN`, not useful.
- `FileProvider` is `exported=false`.
- Package ids: `org.koreader.launcher`, plus `.fdroid` for the F-Droid flavour and `.debug` for debug builds.
  [manifest](https://github.com/koreader/android-luajit-launcher/blob/e0c3c861b043966a8d845392f10d64da095f99bc/app/src/main/AndroidManifest.xml),
  [`build.gradle` flavours](https://github.com/koreader/android-luajit-launcher/blob/e0c3c861b043966a8d845392f10d64da095f99bc/app/build.gradle).

**The only input is a file path.** `getFilePathFromIntent` returns something only for `ACTION_VIEW`, from `intent.data`
([`MainActivity.kt` L410-L417](https://github.com/koreader/android-luajit-launcher/blob/e0c3c861b043966a8d845392f10d64da095f99bc/app/src/main/java/org/koreader/launcher/MainActivity.kt#L410)).
On cold start Lua passes it as `arg[1]` ([`llapp_main.lua` L8-L30](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/platform/android/llapp_main.lua#L8));
on resume it calls `ReaderUI:doShowReader(new_file)` if the path is a file
([`device.lua` L190-L202](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/frontend/device/android/device.lua#L190-L202)).
I found no extras, no custom action, no `koreader://` scheme and no shortcuts resource
(`grep` for `koreader://` in `frontend/` and `plugins/` returned nothing). This agrees with the comment already in
`KoreaderLauncher.kt`.

Answers to the question:

| Goal | Possible? | How |
| --- | --- | --- |
| Open a book | Yes (done) | `ACTION_VIEW` + `file://` + MIME. |
| Open a book **at a position** | No intent for it. KOReader resumes from its own sidecar (`last_xpointer` / `last_page`, section 1), so "open where I left off" works by itself; the project's device test says the same. Opening at a chosen place (a highlight, a chapter) would mean **writing `last_xpointer` / `last_page` in the sidecar. RULE.** | Not available without breaking the rule. |
| Open a **collection** | No. | Nothing in the manifest or Lua reads an extra. The launcher can instead show the collection itself (section 1) and open each book. |
| Open a **screen** (history, statistics, vocabulary) | No intent. | KOReader's Dispatcher actions are only reachable inside KOReader or through the HTTP inspector below. |
| Open KOReader's file manager | Yes | Plain `MAIN` launch (`getLaunchIntentForPackage`). |

**`content://` is a trap.** [`UriExtensions.kt`](https://github.com/koreader/android-luajit-launcher/blob/e0c3c861b043966a8d845392f10d64da095f99bc/app/src/main/java/org/koreader/launcher/extensions/UriExtensions.kt)
resolves `content://` by reading `/proc/self/fd/<n>` to guess a real path. If the path is under `/data` or
`Android/data`, or not readable, it **copies the file into KOReader's own `imported` folder** and opens that copy. So a SAF `content://`
for a book can open a copy KOReader then has its own sidecar for, which splits the reading position and stats from the
original. This is KOReader writing to its own storage, not us, but it makes the book look "new" and
explains the project's finding that `content://` lands on KOReader's home screen
(Unverified: I did not run it; the code path above is what I can show). Keep using `file://` + `StrictMode` as `OpenBookActivity` does.
Cost: `file://` needs the real path, which SAF does not give for every volume (the documented primary-storage-only limit).

**Optional, off by default: the HTTP inspector.** [`httpinspector.koplugin`](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/httpinspector.koplugin/main.lua)
can call methods and broadcast events over HTTP on port 8080 ([L23](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/httpinspector.koplugin/main.lua#L23)),
for example `/koreader/broadcast/EventName/arg1/arg2` ([L1295](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/httpinspector.koplugin/main.lua#L1295)).
It binds `host = "*"` ([L99](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/httpinspector.koplugin/main.lua#L99)) and I saw no authentication.
It would be the only way to open a screen or a position from outside, but it needs `INTERNET` (**NET**), the user to enable it in KOReader,
and exposes KOReader's internals to the whole LAN. Not recommended; recorded so it is a known option.

KOReader also has a `bookshortcuts.koplugin` that registers Dispatcher actions that open a book or folder
([`main.lua` L24-L73](https://github.com/koreader/koreader/blob/9daeac52afc3d99c923edf75f4b679750fd6faba/plugins/bookshortcuts.koplugin/main.lua#L24)).
That is inside KOReader only.

## 3. What bookshelf.koplugin shows or organises that our widgets do not

Bookshelf is a KOReader plugin, a home screen drawn by KOReader itself, AGPL-3.0
([LICENSE](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/README.md#license)).
Read it for ideas, not code: our app is GPLv3 and AGPL adds obligations (network use), so no copying.

| Idea | Bookshelf | Ours today | Fits our model? |
| --- | --- | --- | --- |
| Sources | Library, Recent, Latest, Series, Authors, Genres, Tags, Languages, Favorites, a **collection as a shelf**, shelves of shelves ([`bookshelf_tab_model.lua` L61-L101](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_tab_model.lua#L61-L101), [curated](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_curated.lua)) | Order (latest opened, latest added, series number) plus one author or series filter | Collection and Favorites: yes, data in section 1. Genres, Tags, Languages: `keywords` and `language` are in `bookinfo_cache`; genre is not a KOReader field, so unverified how Bookshelf derives it. |
| Filters | Multi-select Status, Genre, Language, Format, Rating, Collection; Series membership (standalone, in series); folders include/exclude ([`bookshelf_filter.lua` L35-L61](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_filter.lua#L35-L61)) | At most one filter | Our Glossary says "at most one filter" on purpose. Status ("unread / reading / finished") and Collection are the cheapest additions; the one-filter rule is a product choice, not a data limit. |
| Sorts | Priority list of keys: title, author (given or surname), series name or index, last opened, percent read, read status, favorites first, date added, file size, rating, page count, publication year, **time left**, collection order, with reverse per key ([`bookshelf_sort_engine.lua` L621-L796](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_sort_engine.lua#L621-L796)) | Three | Percent read, title, author, rating, page count are all available from data we read or can read. "Ignore The, A, An" and surname ordering matter for correct author sorts ([L28-L50](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_sort_engine.lua#L28)). |
| Views | Covers, list, spines; series shown as a stack or box with a count badge; folders as cards | Covers only | List view suits e-ink (more titles, no cover decode). Series stack is what Next in series nearly is. |
| Per-book popup | Cover, blurb, rating, progress, actions, highlights count ([`bookshelf_book_highlights.lua`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_book_highlights.lua)) | Tap opens the book | A Hosted widget has little interaction (ADR 0003), so a popup would be an activity opened from a long tap or a tap target. |
| Start-menu modules | Clock, battery, reading goal (daily and weekly time, monthly and yearly books), streak, reading stats, last books, **random unread**, countdown, vocab word, quote of the day, on this day, weather ([`micromodules/`](https://github.com/AndyHazz/bookshelf.koplugin/tree/15c84aa0db0c390d267e60e6e46920337a6da435/micromodules)) | Currently Reading, Stats, Activity, Overview, Word of the day | **Reading goal** and **Random unread** are the two that need no network and fit our data. Weather, Wikipedia "on this day", MangaDex and Hardcover need network. **NET.** |
| External libraries | Kindle and Kobo libraries, OPDS catalogues, MangaDex, Hardcover ratings | Books folder only | **NET** for all but Kindle/Kobo, and those are device-specific. Out of scope. |
| Page count | Scans EPUBs for page counts and caches them ([`bookshelf_book_facts_db.lua`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/lib/bookshelf_book_facts_db.lua)) | Uses `doc_pages`, cache `pages`, statistics | We read what KOReader already stored; a book never opened has none. Showing "no page count" is more honest than guessing. |
| Extension API | `registerSource`, with `list` and `fetch` modes ([`SOURCE_API.md`](https://github.com/AndyHazz/bookshelf.koplugin/blob/15c84aa0db0c390d267e60e6e46920337a6da435/SOURCE_API.md)) | n/a | The record shape (`filepath`, `book_pct`, `status`, `series_name`, `series_num`, `rating`, `last_opened`, `added_time`, `format`) is a good checklist for what a Library record should hold. |

Takeaway: the two things that differ from our product are scope (it replaces KOReader's home, we sit outside it) and
write access (it can curate collections and edit metadata; we cannot). We should copy its **vocabulary of
sources, filters and sorts**, not its management features.

## 4. How localsend.koplugin moves files, and what that means for us

- **Mechanism.** The plugin is a thin Lua shell around a bundled **Go binary** (`localsend`) that
  implements the LocalSend protocol; Lua spawns it and talks to it through files in `/tmp` and a Unix control socket
  ([`main.lua` L95-L110](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/lua/main.lua#L95),
  [`localsend_constants.lua`](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/lua/localsend_constants.lua)).
- **Protocol.** LocalSend v2.2: UDP multicast discovery on `224.0.0.167:53317`, then HTTP(S) on TCP 53317; a sender
  `POST`s `/api/localsend/v2/prepare-upload` (metadata, gets a session and per-file tokens), then `/upload`, with optional
  PIN and a SHA-256 check (HTTP 422 on mismatch)
  ([`docs/localsend_protocol_v3.md` section 3](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/docs/localsend_protocol_v3.md)).
  WebRTC (for LocalSend Web) is marked experimental there; the official app ships it disabled.
- **Receiving** lands files in a configurable save directory defaulting to KOReader's home dir, with optional
  allowed extensions and per-type routing to different folders ([README](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/README.md),
  [`localsend_utils.lua` L36-L44](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/lua/localsend_utils.lua#L36)).
  **Sending** is offered from the Network menu and from the long-press menu of a file in the file manager, History and Collections.
- **Platform support.** The release table lists armv7, arm64 and arm-legacy for Kindle, Kobo, reMarkable and PocketBook.
  **Android is not listed**, and I found no Android branch in `main.lua` or `localsend_update.lua`. On Android it is therefore
  unsupported as far as I can verify. It also relies on `iptables` rules on the device
  ([`localsend_firewall.lua`](https://github.com/kaikozlov/localsend.koplugin/blob/965eefd7a4e04da0125c5dc8ad5354eceff3bff8/lua/localsend_firewall.lua)).
  License is MIT.

**Could the launcher offer send or receive?**

| Option | Verdict |
| --- | --- |
| Launcher speaks LocalSend itself | Not recommended. **NET**: needs `INTERNET`, a multicast lock, local-network permission (Android 17 adds `ACCESS_LOCAL_NETWORK`, see LocalSend's [manifest](https://github.com/localsend/localsend/blob/main/app/android/app/src/main/AndroidManifest.xml)), HTTPS cert handling, a foreground service. A large new surface that contradicts "No network access". |
| **Send a book to another device** by handing it to Android's share sheet | Cheap and rule-safe. The official LocalSend Android app registers `SEND` and `SEND_MULTIPLE` for `*/*` (same manifest), so a launcher "Share" action on a book (`ACTION_SEND` with a `content://` grant) shows LocalSend with no network code of ours. Needs a `FileProvider` or the SAF URI we already hold. |
| **Receive into Books** | Do not write a receiver. Set LocalSend's own receive folder to the Books folder, and let the launcher's existing rescan pick files up (`Rescan library`). A hint in Settings > Reading Sources is enough. Whether LocalSend lets the user choose a folder under Books on every Android version is not verified here. |
| Launcher as a share **target** that copies into Books | Possible with a `SEND` filter and SAF write access to the Books folder. That is a **write to the user's library folder**, not to KOReader's data dir, so it does not break the letter of the rule, but it is the first write access the app would have to storage. Needs a product decision, and the Books grant is currently read-only in spirit. |

## 5. Android-side integrations that would make it feel built in

Facts from LocalSend's manifest (a working example of each) and developer.android.com. I checked these pages exist and read the
relevant sections for the two I quote; the rest are from general platform knowledge and not re-read for this note, so verify at build time.

| Integration | What it would do | Notes and cost | Rule |
| --- | --- | --- | --- |
| **Default home role** | Make KoLauncher the Home app | Already built (`HomeAppRequest`, `AndroidDefaultLauncherChecker`). [`RoleManager.ROLE_HOME`](https://developer.android.com/reference/android/app/role/RoleManager). | ok |
| **Launcher shortcuts for books** | Long-press the launcher icon: "Continue reading" (the Currently Reading book), "Next in series". Also pinned shortcuts to one book. | [ShortcutManager docs](https://developer.android.com/develop/ui/views/launch/shortcuts). The manifest already handles `CONFIRM_PIN_SHORTCUT`, so pinned shortcuts are partly there. A dynamic shortcut just fires `OpenBookActivity`. Cheap. | ok |
| **Quick Settings tile** | A tile "Continue reading" that opens the current book | `TileService` + `BIND_QUICK_SETTINGS_TILE` ([LocalSend does](https://github.com/localsend/localsend/blob/main/app/android/app/src/main/AndroidManifest.xml)); on Android 13+ `requestAddTileService()` can ask the user to add it ([docs](https://developer.android.com/develop/ui/views/quicksettings-tiles)). Small. On e-ink a tile is a fast way to resume without a Page. | ok |
| **Share target / file handler** | Accept `ACTION_SEND` / `ACTION_VIEW` for ebook MIME types | As a **handler** we should not claim ebook MIME types: KOReader already does ([manifest](https://github.com/koreader/android-luajit-launcher/blob/e0c3c861b043966a8d845392f10d64da095f99bc/app/src/main/AndroidManifest.xml)) and two claimants make a chooser. As a share **target** to add into Books, see section 4. | write to Books: decide |
| **Share a book out** | Long-press a book, Share via any app (LocalSend, Bluetooth, mail) | `ACTION_SEND` + `FLAG_GRANT_READ_URI_PERMISSION`. See section 4. | ok |
| **Notifications** | "Reading streak" or goal reminders | Needs `POST_NOTIFICATIONS` on 13+ and a scheduler. Little value on e-ink; users of a minimalist launcher usually want fewer. Low priority. | ok |
| **Open in KOReader from anywhere** | Send file paths to KOReader from the app drawer's search | Already possible through the same `OpenBookActivity` path; search results for book titles is a feature, not an integration. | ok |
| **Widget-driven deep links** | Reading widget tap opens the book | Done (ADR 0003). A "KOReader file manager" tap target is a plain `MAIN` launch. | ok |
| **Direct share / app shortcuts to KOReader's own screens** | Open KOReader's history or stats from a launcher shortcut | Not possible: no intent for screens (section 2). | n/a |

## What I could not verify

- Whether KOReader on Android ever resolves `content://` to the original path when the grant does not expose a real path;
  only the code path in `UriExtensions.kt` was read, nothing was run.
- Exact timing of sidecar flushes (when a new highlight or the reading position reaches disk).
- Bookshelf's source for "genre" (not a KOReader field); I did not trace it.
- Whether localsend.koplugin runs on Android: no Android build is listed; I did not try to build the Go binary for Android.
- Whether LocalSend's Android receive folder can be set to a subfolder of the user's Books folder on all Android versions.
- The exact current state of the project's `reading-sources.md` against all code; I only spot-checked `BookProgressDataSource` and `CoverBrowserCache`.
- I did not open the Bookshelf user-guide site; claims come from its code and README.
- Items in section 5 not linked to a quoted source come from general Android platform knowledge.

## Ranked shortlist

Ranked by value for an e-ink reader, against effort and rule risk.

1. **Collections as a Bookshelf source or filter** (and Favorites). Data: `settings/collection.lua`. Read-only, same LuaJ path as `history.lua`, reflects how people already organise their library in KOReader. No rule risk.
2. **Status and rating filters or sorts, plus "Percent read" and "Unread" views.** Data already read (`summary.status`, `percent_finished`) plus `summary.rating`. Matches Bookshelf's most used controls. Mind the "at most one filter" Glossary rule.
3. **Launcher shortcuts and a Quick Settings tile for "Continue reading".** No new data or permission, uses the working `OpenBookActivity`. Makes the launcher feel native.
4. **Share a book out through the Android share sheet** (LocalSend and others). Gives send-to-device with no network code. Write nothing.
5. **Highlights from `annotations` as a "Highlight of the day" Reading widget**, and highlight and note counts from `statistics.sqlite3`. Fits next to Word of the day. Needs care with the legacy `highlight` table.
6. **Use `statistics.book.md5` and `custom_metadata.lua`** to match books after renames and to honour user-edited titles and series. Improves fail-closed matching without loosening it.
7. **Reading goal and Random unread widgets** (ideas from Bookshelf's micro-modules). Local data only.
8. **Vocabulary due state for Word of the day** (`due_time`, `review_count`).
9. **A finished-books ledger owned by the launcher**, if "books finished this year" is ever shown. Needed because KOReader keeps no finished flag in statistics.
10. **Receive into Books** by pointing LocalSend's receive folder at it. A Settings hint only; add a share-target copy only after a decision on write access.

Not recommended: a built-in LocalSend implementation (**NET**), the HTTP inspector (**NET**, LAN-exposed), writing `last_xpointer` / `last_page` to open at a position (**RULE**), reading the cover blob in `bookinfo_cache`, reading Bookshelf's private files, copying Bookshelf code (AGPL).
