# Reading widgets

Reading widgets are Android widgets published by this app (Glance), so a Page hosts them like
any other widget and other launchers can show them too (ADR 0003).

| Widget | Shows |
| --- | --- |
| Currently Reading | Cover, title, author, progress, time remaining |
| Current cover | Only the current book's cover, as large as the widget; tap opens the book |
| Reading Stats | Daily stats row, streak |
| Reading Activity | Calendar heatmap |
| Bookshelf | Covers from the Library by latest opened, latest added or series number; optional author or series filter; set arrow bar |
| Next in series | The book to read now in a series |
| Word of the day | One vocabulary word and definition, changing daily |
| Highlight of the day | One passage you highlighted in KOReader (from the sidecar annotations), changing daily |

Bookshelf and Next in series need both the KOReader and Books folders and keep settings per
widget. A widget with nothing to show says why, and a tap opens the missing step.

Bookshelf can also be limited to a KOReader collection, a folder (with everything below it), a reading status or a minimum rating.

## Stacks

A Bookshelf can show **Stacks** instead of books (Group By in its configure screen: None, Folder, Author, Series or Collection),
and the Library tab has the same Group by row. A Stack is drawn as KOReader's CoverBrowser draws a folder or series (`stackTileBitmap`): its first book's cover, a grey tab plate along the bottom
holding its name (two lines at most) and a "×N" badge top right. Stacks are sorted A to Z; the covers on top are the first books in the widget's Order (the tab's Sort).
A book with several authors or collections is in each of their Stacks, and books with no group share a last Stack ("No series",
"Books folder"). A Folder Stack holds everything below that folder; opened, it shows its own books and its subfolders as Stacks.
Tapping a Stack in a widget opens the Library tab inside it (`MainActivity.libraryStackIntent`, `LibraryViewModel.onOpenStackFrom`), where Back climbs one level.
The filter and reading status still decide which books are stacked. Folders are named from the Books folder down (`LibraryBook.folder`).
Its heading (a title above the books, off by default) names the filter, or the order such as "Latest added" when there
is none, and can be replaced by text typed in its settings.

## Refresh

```mermaid
flowchart TD
    P[Periodic job, every 15 min] --> W[WidgetRefreshWorker]
    H[Return Home / app open] --> W
    M[Tap to refresh, Rescan library] --> W
    G[Grant or remove folder] --> W
    W -->|RefreshMode| R{ALL, LIBRARY_RESCAN,<br/>LIBRARY_READING, WORD_OF_THE_DAY}
    R --> U[Redraw only widgets whose content changed]
```

15 minutes is Android's floor for periodic work. "Allow background refresh" in Settings exempts
the app from battery optimisation so the schedule holds. Library scans fill the widget as they go.

## Look

Widgets follow the Accent and Paper and Ink (`WidgetAccentSync`, `WidgetPaperInk`). Known gaps:
Reading widgets have a transparent background; Show as Card gives one with the card tokens. Text is drawn straight on the Page or the Card, with no plate behind it. Any widget's options have **Show as Card**, off by default (transparent): it draws the widget with the Design tokens' corner radius and border width, and the Card fill if one is set.

## Reading text size

Settings > Appearance > Advanced settings > Reading Widget Text Size (Small, Medium, Large, Extra large) scales the text of
every Reading widget. Medium is the design sizes. Widgets read it with the theme, so a change redraws
the live ones. It is separate from the launcher's Text size and is included in a Backup.

## Cover size

Currently Reading has a configuration screen (on add, and Configure in its options) with **Cover size**:
Auto, Large, Extra large. The cover is 2:3, at least the old 56x84dp, and grows with the widget's height
(Auto 60% of the height inside the padding, Large 80%, Extra large 100%), never wider than 55% of the
widget so the text keeps its room. The old 1.6x cap and `maxResizeWidth` are gone. Existing widgets
are Auto. See `CurrentlyReadingCover`.

Bookshelf has the same choice: Large draws covers 1.5x and Extra large 2x as big, so the shelf shows
about 1/1.5 or 1/2 as many rows and columns (never fewer than one each) and the sets are cut to that
many books. Next in series has no Cover size: its cover already fills the widget's height.

## Reading activity heatmap size

The heatmap is drawn for the box the widget really has, so a bigger widget gets bigger cells and labels
(`HeatmapGeometry.fitted`). Cells are always square: the box's width or its height sets their size,
whichever gives the smaller, and the grid is centred in what is left. Reading text size scales the labels and the
room they take. The bitmap is held to the widget memory budget by drawing smaller. `maxResizeWidth` and
`maxResizeHeight` are gone from its widget info. The Stats screen's own heatmap is unchanged.

Each Reading Activity widget has a configure screen (`CalendarGridGraphConfigureActivity`, reconfigurable): the
**Activity range** (1, 3, 6 or 12 months, kept as whole weeks, 6 months by default) and the **Activity metric**
(Pages read, the default, or Time read). Days are shaded relative to the busiest day in the range. Both are kept in
the widget's own Glance state (`ActivityHeatmapSettingsState`).

## Custom font on widgets

With a Custom font set in Appearance, the Reading widgets draw their text in it. Glance and RemoteViews cannot
load a font file, so the text is drawn into images (`WidgetText`, `LocalWidgetTypeface`) that carry the text as
their content description; the heatmap's labels use the font directly. With no Custom font the widgets draw their
text as before. Reading text size and Paper and Ink still apply. The font's name is part of the widgets' redraw
signature (`WidgetPaperInk.signature`), so setting, changing or clearing it redraws them. Widgets hosted from other
apps are not changed.

## Covers and their text

Every cover (Bookshelf, Next in series, Currently Reading, Current cover, a Stack, the Library tab's rows) has the same border, shadow, progress bar
and tag sizes: they are drawn as if the cover were at most about 100dp wide (`CoverSize.markUnit`), so a bigger cover keeps them and a smaller one scales them down.

The tags on a cover (page count, series number, progress bar, check mark) are a fixed share of its width, so
on a large cover they would outgrow the book name beside it. They are drawn smaller instead, so that they are
never bigger than that name: 16sp on Currently Reading, 12sp under a Bookshelf or Next in series cover, 14sp
beside a Next in series cover, each times Reading text size and the system font size (`tagScaleFor`,
`CoverSize.tagScale`). Covers whose tags already fit are unchanged, and the Current cover (no text) is held to a 16sp label.

Currently Reading and Next in series have **Show cover** in their configure screens; off draws only
the text, across the whole widget.

## Advanced Appearance

Every Reading widget's settings screen ends with a closed **Advanced Appearance** section: a font and a
size for each Type role the widget shows (`ReadingWidgetKind`). Unset values follow the global fonts and
the widget's built-in sizes; a size set there is still scaled by the Reading text size.

The **Clock** and **App List** Launcher widgets have the same section in their options. The Clock takes a
font and a size percentage (50 to 100% of what fits the widget) for the time and for the date; the App
List takes a font and a size in sp for the app names. These are saved with the Page, so a Backup keeps
them, naming fonts rather than holding their files.
