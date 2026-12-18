# Features

Domain terms (Page, Hosted widget, Reading widget...) are defined in the glossary.

```mermaid
flowchart LR
    Home[Home: Pages] -->|swipe up / drawer gesture| Drawer[App drawer]
    Home -->|swipe down| Shade[Notifications or search]
    Home -->|swipe past the edge| Apps[Gesture apps]
    Home --> Tabs{KOReader folder set?}
    Tabs -->|yes| Hub[Settings, Vocabulary, Stats tabs]
    Tabs -->|no| Settings[Settings only]
```

## Launcher

- **Pages**: home screens holding a grid of widgets you place, move, resize and drag to the
  neighbouring Page. See [Pages and the app drawer](pages-and-drawer.md).
- **Launcher widgets**: Clock and App List, drawn by the launcher itself.
- **Hosted widgets**: any Android widget, plus this app's [Reading widgets](widgets.md).
- **App drawer**: search, hide apps, rename, uninstall, Private Space, optional open-on-single-match,
  top / middle / bottom list alignment. With a work profile or Private Space it has a tab each; typing
  searches every profile at once, with a briefcase or lock after work and Private Space apps.
- **Gestures**: swipe left on the last Page and right on the first open an app, a shortcut or one of the
  launcher's own screens (Library, Stats, Vocabulary, Settings); swipe
  down opens the notification shade or search; double tap locks the screen.
- **Slide between pages**: animates a Page swipe, even when Reduce animations is on.
- **How to Use the Launcher**: an in-app guide in Settings.

## With KOReader

- **Stats**: daily row with streak tile, Week / Month / Year / All-time table, heatmap and
  Day / Month / Year graphs.
- **Vocabulary**: flashcards and a word list from KOReader's vocabulary builder, with definitions
  from installed dictionaries. The Dictionaries sheet selects which ones are used (at least one stays
  selected) and says why a dictionary folder was left out.
- **Reading widgets**: Currently Reading, Current cover, Reading Stats, Reading Activity,
  Bookshelf, Next in series, Word of the day, Highlight of the day. For larger screens, Currently Reading
  and Bookshelf have a Cover size, Currently Reading and Next in series can hide the cover, and Reading
  text size scales the text of all of them. See [Reading widgets](widgets.md).

Without a KOReader folder the launcher is a Minimal launcher: Vocabulary, Stats
and the tab bar are hidden and Settings stays reachable.
The tab bar (Home, Library, Stats, Vocabulary, Settings by default) can also show on Home, and its
tabs can be reordered and renamed in Settings > Navigation Bar (`NavBarSettings`); Library, Stats and Vocabulary can each be hidden.

## Library

- **Library tab**: search and sort the whole Library from one bottom bar (filter button, search, `‹ 2/4 ›` paging that wraps; the filter button opens a dialog with Sort, Group by and Receive; the Sort and Group by are kept when the launcher closes, the search only while it runs), 25 compact rows a page, open a book in KOReader or
  Share it from its ⋮ menu. Shown once the Books folder is granted.
- **Receive into Books**: share a book file to KoLauncher and it is saved in the Books folder,
  never overwriting (ADR 0007). The Library tab's
  **Receive** button also shows an address and QR code: another device on the same network opens it
  in a browser and picks a file, the same rules apply, and it listens only while that dialog is open.
- **Continue reading**: a launcher shortcut and a Quick Settings tile for the current book.
- **Page presets**: add a Minimal Page (Clock and App List) from Settings.

## Look and feel

Accent, Paper and Ink per theme, corner radius, border width, text size per role, Card fill,
custom font and background picture, Reading widget text size, drop shadow, three presets (E-ink, E-ink colour, Soft) and saved looks, plus the E-ink preset. See [Appearance and theming](appearance.md).

## Settings pages

Reading Sources, Appearance, Pages & Widgets, Navigation Bar, Gestures, App Drawer, Backup, How to Use
the Launcher, About.

## Screenshots

On a Boox Palma (e-ink) and on a phone (dark).

![KoLauncher on an e-ink Palma and on a phone](screenshots/hero.png)

![Current book, bookshelf, stats and vocabulary on the home screen](screenshots/reading.png)

![Presets, saved looks, gestures and the Navigation Bar](screenshots/looks.png)

![An App List widget on the home screen and the App drawer](screenshots/apps.png)
