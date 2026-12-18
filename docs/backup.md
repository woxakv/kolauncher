# Backup

A Backup is one readable, versioned text file (JSON, kotlinx serialization) made by
Settings > Backup. `BackupManager` lives in `domain/backup`; the implementation and DTOs are in
`data/backup/BackupManagerImpl.kt`.

| In a Backup | Not in a Backup |
| --- | --- |
| Appearance, including Custom font names and the Rotation of the Background pictures (switch, hours, order) | Font files and the Background pictures (choose again; what was showing and when it last changed stay with this device) |
| Gestures, app drawer, grid and margin, navigation bar, status bar | Folder access (grant again) |
| Hidden and renamed apps | Other apps' own widget settings |
| Vocabulary filter, dictionary choices and review progress | |
| Pages with Launcher widgets and Hosted widgets; Reading widgets with their settings | |

## Import

```mermaid
flowchart TD
    I[Import text] --> V{Valid Backup?}
    V -->|not a Backup or damaged| N[Rejected: nothing changed]
    V -->|newer version| T[Rejected: TooNew]
    V -->|valid| C[Confirm: says widgets will be replaced]
    C --> A[Apply settings, apps, Pages, then merge reviews]
    A -->|save fails| RB[Everything put back]
    A -->|ok| R[Free this device's widget ids]
    R --> W[WidgetRestorer: one widget at a time]
    W -->|needs permission| P[Android's dialog]
    P --> W
    W --> D[Report missing fonts and widgets]
```

- Settings, apps and vocabulary choices are replaced. Review progress is merged: the newest review of
  each card stays.
- A widget id can't be carried over, so `WidgetRestorer` allocates and binds a new one. A widget whose
  app isn't installed, or that needs a permission the user refuses, is left out and named. No widget
  setup screen is opened.
- Profiles are matched by kind (personal, work, Private Space), since their serial numbers differ
  between devices.
- Leaving the screen while widgets are still going back stops the restore; import the file again.

## Versions

A version 1 file (before widgets were included) still imports: what it doesn't hold is left alone,
this device's Hosted widgets included. Version 3 adds External and Gap spacing, global and each widget's own (a file without them keeps its side margin and nothing above or below, and its widgets follow the global spacing), the Library tab's Sort and Group by, the Icon pack (by package name) and the Arrangement of the app drawer (the App Lists keep theirs in the Pages). A version 2 file still imports,
with the drawer as a List and its icon setting. Older KoLauncher versions reject a version 2 or 3 file as newer.
