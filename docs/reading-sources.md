# Reading sources and storage

KOReader is the only Reading source. The launcher reads its on-disk data and never writes to it.
The app makes no outgoing connections. The one network use is the Library's Receive screen, a short-lived web page on the local network (ADR 0007).

```mermaid
flowchart LR
    SAF[Storage Access Framework grant] --> Lua[settings.reader.lua, history.lua<br/>parsed with LuaJ]
    SAF --> DB[statistics.sqlite3<br/>vocabulary_builder.sqlite3<br/>copied to app cache]
    SAF --> Books[Books folder<br/>EPUB, PDF, MOBI, ...]
    SAF --> Dict[StarDict dictionaries]
    Lua --> Current[Current book]
    DB --> Stats[Stats, Vocabulary]
    Books --> Library[Library: covers, series]
    Dict --> Stats
    Current --> W[Reading widgets]
    Stats --> W
    Library --> W
```

## Data sources

| Source | What it gives |
| --- | --- |
| `settings.reader.lua` (`lastfile`) | Path of the last-opened book |
| `history.lua` | Fallback: most recently opened entry |
| `settings/statistics.sqlite3` (`book`) | Title, authors, pages, read time and pages |
| `settings/statistics.sqlite3` (`page_stat_data`) | Furthest page, per-day stats for heatmap and graphs |
| The book file | Cover and title, series and page count (EPUB, PDF, MOBI, AZW3, FB2, CBZ, CBR, DjVu) |
| `vocabulary_builder.sqlite3` + StarDict dictionaries | Words, context, definitions |

`.lua` files are parsed with [LuaJ](https://sourceforge.net/projects/luaj/): sandboxed
(`io`, `os`, `package`, `luajava` removed) and timeout-guarded. `SQLiteDatabase` cannot open a
`content://` URI, so the SQLite files are copied to the private cache before querying.

## Folder access

No `MANAGE_EXTERNAL_STORAGE`. Two folders can be granted: **KOReader** and **Books** (the
Library). Pick the device's root "Internal Storage" volume so a sibling `Books/` folder is
reachable under the same grant. Lost access re-shows the picker; folders can be re-granted or
removed in Settings > Reading Sources. Granting or removing access refreshes the widgets at once.

```mermaid
stateDiagram-v2
    [*] --> NoFolder
    NoFolder --> Granted: choose folder
    Granted --> NoFolder: remove or access lost
    NoFolder: No KOReader folder<br/>Minimal launcher
    Granted: KOReader folder set<br/>Stats, Vocabulary, widgets
```

## Fail-closed matching

A cover is shown only when the EPUB title and the statistics title match after normalisation
(`BookTitleMatcher`); otherwise the book shows without a cover rather than with the wrong one.
Time remaining is an estimate from `total_read_time / total_read_pages`.

## Limits

The Books folder may be on an SD card or another volume: a granted folder `<volume>:<folder>` is read as `/storage/<volume>/<folder>`
(`/mnt/media_rw/<volume>` is also accepted when matching KOReader's recorded paths to files). The KOReader folder is whichever
folder the user grants for it: files such as `history.lua` and `settings/` are looked up inside it whatever it is
named or wherever it is, and in `/storage/emulated/0/koreader` when the whole volume is granted.
