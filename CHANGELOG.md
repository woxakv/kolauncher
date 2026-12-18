# Changelog

All notable changes to this project are documented here. Format loosely
follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.3.0] - 2026-12-18

### Added
- **Several Background pictures.** Settings > Appearance > Background now takes as many pictures as you like. Tap one to
  make it current, remove one, or Remove all to go back to a solid background. Your current picture is kept as the first.
- **Rotate your Background pictures.** With two or more pictures, a Rotate pictures switch moves to the next one after the
  hours you type (0.5 is 30 minutes), In order or Random. It changes when you open the launcher, with no background timer. A Backup keeps the Rotation settings (the pictures are chosen again).
- **Every tab is an entry in the app drawer**, beside your apps: Library (once the Books folder is chosen), Vocabulary,
  Reading stats and Settings. Stats and Vocabulary are no longer hidden from the drawer without a KOReader folder.
- **Arrangement** for the app drawer (Settings > App Drawer) and for each App List (its options): keep a **List**, now
  with an **Icons only** choice, or switch to a **Grid** with the name under each icon or icons alone. A Grid has 2 to 6
  **Columns** (4 by default) and an App List Grid fills row by row. Each list also sets its **icon size** (Small,
  Medium, Large, Extra large). Work and Private Space apps keep Android's corner badge on the icon.

- **Icon packs**: in Settings > Appearance > Advanced settings > Icons, choose an installed icon pack (the standard
  Android format, so Arcticons works) and the app drawer and App Lists draw their icons from it. An app the pack does
  not cover keeps its own icon, and a pack you uninstall leaves the choice in place with the apps' own icons shown.
  A Backup holds the pack by name. Most packs are drawn for dark backgrounds, so pick a light variant (or the Dark
  theme) to see them.

- **Grayscale icons**: a switch beside the icon pack choice that draws every app icon in grays, from an icon pack or
  not. Off by default; a Backup keeps it.

- **The Library tab remembers its Sort and Group by** after you close the launcher, and keeps your search while you
  switch tabs and come back. A Bookshelf tap that opens a Stack no longer changes your Group by. A Backup holds them.
- **A more compact Library tab.** One bar at the bottom holds a filter button, the search and `‹ 2/4 ›` paging (it
  wraps at the ends). The filter button opens a dialog with Sort, Group by and Receive a Book; tap outside it or
  press Back to close it. Books are compact rows (small cover, title, author · progress) and Share moved to each row's
  ⋮ menu.

### Changed
- **External and Gap spacing** replace the Side margins (Settings > Pages & Widgets): External is the padding between a
  widget's content and the edge of its box, Gap the space between the items inside a widget (the title, author and
  bar of Current book, the rows of Stats, the covers of a Bookshelf), both 0 to 48 dp. A widget's box never changes
  size. If you already had Side margins they stay as they were, with nothing added above or below until you change
  External. Every widget's Options has a **Spacing** section to give it its own External and Gap, or follow the global
  ones. The Reading widgets no longer have built-in padding of their own.
- **The Page grid fills the screen**: the width and height left over after whole cells are now shared across the
  columns and rows instead of leaving blank space at the sides and bottom, which was noticeable on small screens.
  Cells are slightly wider or taller than the cell size you chose; your widgets keep their columns and rows.
- A Backup is now version 3 to hold the Arrangements. Older Backup files still import, but older KoLauncher versions
  reject a version 3 file as newer.

## [1.2.0] - 2026-12-16

### Added
- **French, Spanish and Chinese (Simplified)**: the whole launcher, its widgets, their settings, tiles, shortcuts and the Receive a Book web page are
  translated. It follows the system language; **Settings > Language** overrides it, and a Backup keeps the choice.
  Dates, day and month names, numbers and counts follow that language; 12 or 24-hour time still follows the device.
  Pages the launcher creates are named in the language in use at the time.
- **A complete Backup**: it now also holds the app drawer, grid, navigation bar and status bar settings, hidden and
  renamed apps, the vocabulary filter and review progress, and every widget on your Pages (Reading widgets with their
  settings). Importing replaces the widgets on the device, after warning you; Android asks once for permission to
  create them. Older Backup files still import.
- **Several Custom fonts**: add as many .ttf or .otf files as you like in Appearance, name them, pick a Default font
  and give each kind of text its own: Screen title, Section header, Body, Supporting, Caption and the new Quote
  (highlighted passages and words). Your current font becomes the Default.
- **Advanced Appearance** on every Reading widget's settings screen: that widget's own fonts and text sizes. Highlight
  of the day, Word of the day, Reading stats and Current cover get a settings screen for it.
- **Advanced Appearance for Clock and App List** (in their options): a font and size for the time, the date and the app
  names. Clock sizes are a percentage of what fits the widget.
- **Advanced Appearance for the app drawer** (Settings, App Drawer): its own font and size for the app names.

### Changed
- Appearance settings show only Presets, Theme, Text and Background; colours, corners and shadow, fonts, Reading
  widget text size and animations are under Advanced settings, closed until opened.
- A new install starts with a Clock and an App List on the home screen, instead of the Clock alone.
- A Backup keeps the names of your fonts and where they are used (not the font files); after restoring, add the files
  again in Appearance.

### Fixed
- Settings no longer says the Reading widgets keep the system font.

## [1.1.4] - 2026-12-15

### Added
- **Work and Private Space widgets in the widget picker**: with a work profile (or Private Space) the picker has a tab per profile, like the app drawer, so the same app's personal and work widgets are told apart. Searching looks in every profile and marks work and Private Space widgets with the same icon as the app drawer.
- **Volume keys** (Settings, Gestures): turn Pages and scroll lists with the volume buttons, down for forward and up for
  back, with a Reverse switch. Off by default; while on, the keys no longer change the volume on KoLauncher's screens.
  A press turns one Page (or scrolls a screenful), stops at the first and last, and a held key does not repeat.
- **Stacks and Group by**: gather the Library into Stacks, drawn like KOReader's folders and series, by folder, author, series or collection, in
  the Library tab (a Group by row, Back to climb out) and in each Bookshelf widget (Group By in its settings). Tapping a
  Stack in a widget opens the Library tab inside it. A folder Stack holds its subfolders as Stacks of their own.
- **Folder filter**: a Bookshelf can be limited to one folder of the Books folder, including everything below it.
- **Covers in the Library tab**: each book row shows its cover.

### Changed
- Every cover has the same border, shadow, progress bar and tag sizes, whatever its size or widget.

### Fixed
- Long titles under a Bookshelf's covers end in an ellipsis instead of being cut off on both sides.

## [1.1.3] - 2026-12-15

### Added
- **Drop shadow controls**: with a Drop shadow set, choose how far it falls right and down, how blurred it is and its
  colour, for example a hard block shadow. Left alone it stays the soft shadow. Saved looks and Backups keep them.

## [1.1.2] - 2026-12-15

### Added
- **Bookshelf heading**: a Bookshelf can always show a title above its books, not only with a filter. It names the
  order, such as "Latest opened" or "Latest added", or the filter, and you can type your own text instead.
- **Custom font on widgets**: with a Custom font set, the Reading widgets draw their text in it.
- **Reading Activity range and metric**: each Reading Activity widget has a configure screen to show 1, 3, 6 or 12
  months, and to shade days by pages read or by time read.

### Changed
- The Reading Activity heatmap always draws square cells; a taller widget leaves room around the grid instead of
  stretching the cells.

### Fixed
- The KOReader folder you pick is now used whatever it is named or wherever it is, such as `KOReader` or a folder
  on an SD card. Before, files were only found in `/storage/emulated/0/koreader`, so any other folder left the
  Vocabulary, Stats, Library history and dictionaries empty.

## [1.1.1] - 2026-12-14

### Added
- **SD card Books folder**: grant a Books folder on an SD card and the Library reads it. KOReader's own folder
  must still be on internal storage.
- **Dictionaries** (Vocabulary tab): choose which installed dictionaries definitions come from, for the word list,
  review cards, the dictionary cycler and the Word of the day. At least one stays selected.

### Fixed
- Widget refreshes, including the first Library scan, no longer fail while no widget of some kind is placed. They
  retried forever, which left the Library tab empty.
- The Library tab no longer stays empty until a Bookshelf widget is added: opening it before the first scan starts one.
- A widget from another app that fails to load on a Page now shows "Widget unavailable" instead of taking the launcher down.
- The tags on the Current cover (page count, series number, progress bar) stop growing with a very large cover.

### Changed
- Dictionaries that store plain text or Pango markup (`sametypesequence` m or g) are now read, not only HTML ones.
- "No definition found" now lists the dictionary folders that were left out and why, for example a folder name
  that is not dict-xx-xx or wikdict-xx-xx.

## [1.1.0] - 2026-12-12

### Added
- **Drawer search covers every profile**: with a work profile or Private Space, typing in the drawer
  searches all of them at once, with a briefcase after work apps and a lock after Private Space apps.
- **Reading widget text size** (Settings > Appearance): Small, Medium, Large or Extra large text for all
  the Reading widgets, for larger screens.
- **Cover size** for Currently Reading (a new settings screen) and Bookshelf: Auto, Large or Extra large.
  On Bookshelf a larger size shows fewer, bigger covers.
- **Current cover**, a new widget that shows only the cover of the book you are reading, as large as the
  widget.
- **Show cover** switch for Currently Reading and Next in series, to show the text alone.

### Changed
- Currently Reading's cover now grows with a bigger widget instead of stopping at a small size, and its
  text is centred beside the cover.
- The Reading activity heatmap fills a bigger widget, with larger cells and labels.
- Text on Reading widgets no longer sits on a highlighted block, which looked odd on a Card.
- The page count and series tags on a large cover are drawn smaller so they are never bigger than the
  book name beside it.

## [1.0.1] - 2026-12-11

### Fixed
- Builds with any JDK 17 or newer, such as the JDK 21 on F-Droid's build server, instead of
  requiring a JDK 17 toolchain to be installed.

## [1.0.0] - 2026-12-11

First public release.

### Added
- **Appearance presets** (Settings > Appearance): E-ink, E-ink colour (a small blue accent) and Soft
  (warm tinted cards, no borders, for phones), each one tap with Undo. **Save current look** keeps
  your own under a name; saved looks are kept in a Backup.
- **Drop shadow** Design token (0 to 8 dp under cards, off by default).
- **Navigation Bar** settings: show the tab bar on Home, reorder and rename tabs, hide Library,
  Stats or Vocabulary individually.
- Gestures can open Library, Stats, Vocabulary or Settings, as well as an app or shortcut.
- **Page menu**: long-press a Page for Page options, Library and Settings.
- **Show as Card** for a widget, and **Carry** mode to pick a widget up and move it across Pages.
- **Receive a Book** over your local network: an address and QR code, several files at once, and a
  clear message with a shortcut when the Books folder is read-only or not chosen.
- **Bookshelf collections**: limit a Bookshelf to a KOReader collection such as Favorites.
- Bookshelf filters by reading status and a minimum star rating, and a Rating order.
- Time left follows your pace over the last 14 days when enough pages were read.
- Stats shows pages per minute and books finished.
- **Continue reading** shortcut and Quick Settings tile that open the current book in KOReader.
- **Minimal** Page preset: add a ready-made Clock and App List Page from Settings.
- **Highlight of the day** Reading widget: one passage you highlighted in KOReader, changing daily.
- **Receive into Books**: share a book file to KoLauncher to save it in the Books folder (never
  overwriting). Choose the Books folder again if it asks for write access.
- **Library tab**: search and sort the whole Library, a page at a time, open a book or Share it.
- **Colour picker** (wheel, brightness bar, hex field and swatches) for the Accent, with markers
  that move live and values that settle on release, for e-ink.
- **Paper and Ink** (Settings > Appearance): pick the background (Paper) and the text colour
  (Ink) per theme, Light and Dark. Grays are derived from the pair. A pair that is hard to read is
  warned about, never blocked, and Fix picks the nearest readable Ink.
- Reading widgets and Stats follow Paper and Ink; the Accent syncs to the widgets.
- **Design tokens** (Settings > Appearance): corner radius and border width, applied to every Ko
  component, dialog and menu.
- **Text size per role** in Design tokens (title, body, label and the other roles), each stepped
  on its own.
- **Card fill**: the fill of Sections, dialogs and menus, chosen apart from Paper.
- All of the above are kept in a Backup and restored by an import.
- App drawer settings: open the app when search leaves only one (off by default, only while
  typing forward), and align the list at the top, middle or bottom, beside the label alignment.
- **Slide between pages** (Settings > Appearance): a swipe between Pages slides, also when Reduce
  animations is on.
- **How to Use the Launcher** in Settings: a guide to Home, the app drawer and gestures, with or
  without KOReader.
- **Bookshelf** Reading widget: the four books of your Library (the Books folder) opened last in
  KOReader, with cover and title. Tapping a cover opens that book.
  Covers are marked as in KOReader: progress bar (a check mark once finished), page count and
  series number when known.
- Bookshelf settings, kept per widget: layout (1×4, 2×4, 2×2), latest opened or latest added, and
  hide finished books. They open when the widget is added.
- Bookshelf can be limited to one author or one series, picked from a searchable list with book
  counts, with series number order and an optional heading.
- **Configure** in a Hosted widget's options, for widgets with a configuration screen.
- **Next in series** Reading widget: the book to read now in the series you opened last, with its
  series name, author and number beside it when wide, and a note when the number before it is
  missing from your Library. Tapping it opens the book.
- Next in series settings, kept per widget: automatic, or pinned to one series, which says
  "Series finished" with its last cover once there is nothing left to read.
- A Next in series widget with nothing to show says why; tapping the message opens the missing
  folder access step or the widget's settings.
- Library details for EPUB, PDF, MOBI, AZW3, FB2, CBZ, CBR and DjVu books: title, authors, series,
  page count and cover, from KOReader's custom metadata and caches, else from the file.
- **Word of the day** Reading widget: one word from KOReader's vocabulary (following the
  Vocabulary filter) with its definition, changing daily; larger sizes add the sentence it came
  from and the book. Tapping opens the word in the app.
- The first Library scan fills the widget as it goes, recently opened books first; closing a book
  and returning home updates the shelf at once; **Rescan library** in the widget settings. A
  widget is redrawn only when what it shows changes.
- A Bookshelf with nothing to show says why; tapping the message opens the missing folder access
  step or the widget's settings. Filters with nothing to pick are greyed with the reason.
- A short message when a Bookshelf or Next in series book can't be opened; a deleted book drops
  out.
- Granting or removing Books or KOReader access refreshes the widgets at once.

### Removed
- **Date & Screen Time** Launcher widget, with screen time and its usage-access step. One already
  on a Page becomes a Clock with the date on, in the same place and size, and opens the calendar
  app you chose for it.

## [0.3.0] - 2026-09-29

### Added
- **Vocabulary** screen: Anki-style flashcards (SM-2 grading) for words KOReader's
  vocabulary-builder plugin has logged, with real definitions parsed from KOReader's on-device
  StarDict dictionaries, filterable by book and by inferred language.
- A browsable list of every filtered word on the Vocabulary page — sortable A–Z, most recently
  added, or most recently studied, with a reverse toggle — where tapping a word opens its
  definition and the sentence it came from, with Previous/Next to step through the list.
- Dictionary cycling on both the study and word-detail screens: page through every installed
  dictionary that has an entry for a word, mirroring KOReader's own dictionary popup.
- A "Refresh" action on the Vocabulary and Stats screens, matching the one Home already had.

### Fixed
- The Vocabulary page could take several minutes to load, and sometimes showed only the Study
  button with no word list — caused by resolving every logged word's dictionary definition twice
  per page load, plus opening and closing a new SQLite connection on every single word lookup
  instead of reusing one per dictionary. Both fixed, and a permanent in-memory cache now makes
  repeat visits near-instant instead of re-resolving from scratch every time.
- The Vocabulary word-context excerpt (the sentence a word was looked up in) never actually
  included the word itself, and StarDict entries with HTML entities (like `&nbsp;`) showed the
  raw entity instead of the decoded character.

## [0.2.0] - 2026-09-14

### Added
- Config screen: a one-tap "Allow background refresh" action that exempts
  the app from battery optimization, so scheduled widget refreshes actually
  run on time instead of being deferred by the OS.
- Tapping a widget's stats or reading-activity heatmap area now opens
  straight to the in-app Stats screen, on every widget that shows one
  (Reading Stats, Reading Activity, Combined, All Sources).

### Changed
- Book covers now show rounded corners everywhere they appear — in-app and
  across every widget.

### Fixed
- Widgets going stale (showing yesterday's data) on devices where the OS
  defers background jobs under Doze/App Standby — the periodic refresh
  itself was already correctly scheduled at Android's 15-minute floor; the
  real fix is letting the user exempt the app from battery optimization.

## [0.1.1] - 2026-09-07

### Fixed
- Currently Reading widget's cover now scales to the actual size the
  launcher grants it, instead of leaving dead whitespace on hosts that hand
  out more than the widget's declared minimum size.
- Status bar overlap on some devices/screen configurations.
- Lowered `minSdk` from 33 to 26 — fixes an install-parsing failure on an
  older Android device.
- Release APKs are now signed automatically when a local release keystore
  is present.

## [0.1.0] - 2026-08-20

Initial public release.
