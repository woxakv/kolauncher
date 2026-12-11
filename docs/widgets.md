# Reading widgets

Reading widgets are Android widgets published by this app (Glance), so a Page hosts them like
any other widget and other launchers can show them too (ADR 0003).

| Widget | Shows |
| --- | --- |
| Currently Reading | Cover, title, author, progress, time remaining |
| Reading Stats | Daily stats row, streak |
| Reading Activity | Calendar heatmap |
| Bookshelf | Covers from the Library by latest opened, latest added or series number; optional author or series filter; set arrow bar |
| Next in series | The book to read now in a series |
| Word of the day | One vocabulary word and definition, changing daily |
| Highlight of the day | One passage you highlighted in KOReader (from the sidecar annotations), changing daily |

Bookshelf and Next in series need both the KOReader and Books folders and keep settings per
widget. A widget with nothing to show says why, and a tap opens the missing step.

Bookshelf can also be limited to a KOReader collection, a reading status or a minimum rating.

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
Reading widgets have a transparent background; Show as Card gives one with the card tokens. Word of the day plates stay black and white. Any widget's options have **Show as Card**, off by default (transparent): it draws the widget with the Design tokens' corner radius and border width, and the Card fill if one is set.
