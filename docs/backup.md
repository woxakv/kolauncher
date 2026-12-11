# Backup

A Backup is one readable, versioned text file (JSON, kotlinx serialization) made by
Settings > Backup. `BackupManager` lives in `domain/backup`; the implementation and DTOs are in
`data/backup/BackupManagerImpl.kt`.

| In a Backup | Not in a Backup |
| --- | --- |
| Appearance: Accent, Paper and Ink, Design tokens, Card fill, motion, E-ink | Hosted widgets (left as they are on import) |
| Gesture settings | Folder access (grant again) |
| Pages with their Launcher widgets | The font file and background picture (choose again) |
| | Drawer settings (known gap) |

```mermaid
flowchart TD
    I[Import text] --> V{Valid Backup?}
    V -->|not a Backup| N[Rejected: nothing changed]
    V -->|newer version| T[Rejected: TooNew]
    V -->|valid| A[Apply: appearance, gestures, Pages]
    A -->|save fails| RB[Every setting put back]
    A -->|ok| R[Restored: grant folders, pick font again]
```

An older Backup without newer fields imports and leaves those settings at their defaults.
