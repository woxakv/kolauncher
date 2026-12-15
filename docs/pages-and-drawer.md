# Pages and the app drawer

## Pages

A **Page** is one home screen with a grid. Items on it are Launcher widgets (Clock, App List)
and Hosted widgets (any Android widget, including [Reading widgets](widgets.md)).

```mermaid
flowchart TD
    PageList[PageList] --> Page1[Page]
    PageList --> Page2[Page]
    Page1 --> Grid[Grid: rows x columns, margin]
    Grid --> LW[Launcher widget<br/>Clock, App List]
    Grid --> HW[Hosted widget<br/>placed by AppWidgetHost]
```

- The grid geometry, fit, rescale, stacking and placement rules are pure domain code in
  `domain/page` (`GridGeometry`, `Placement`, `Rescale`, `Stacking`).
- **Carry mode** moves a widget to any Page: options > Move to Another Page picks it up, you swipe to
  the Page you want, and Place Here puts it at the free cell nearest where it was, keeping its
  settings (`PageViewModel.onStartCarry`, `MoveItemToPageUseCase`).
- Edits (add, move, resize, remove) go through `PageItemUseCases` and `PageListUseCases`.
- **Slide between pages** (`SlidingPages`) animates a swipe at full speed even with Reduce
  animations on.

## Page Options menu

Long-press an empty cell: Add Widget, Add Page, Page Settings, Library (with a Books folder) and
Settings. Long-press a widget to edit it: Options has Show as Card and Move to Another Page.

## Gestures

```mermaid
flowchart LR
    S{Swipe} -->|sideways, inside the Pages| Turn[Turn the Page]
    S -->|left on the last Page| L[App, shortcut or launcher screen]
    S -->|right on the first Page| R[App, shortcut or launcher screen]
    S -->|down| D[Notifications, Search or nothing]
    T[Double tap] --> Lock[Lock screen]
```

Locking uses the accessibility service on Android 9+ and device admin before; both need the
user to grant it in system settings.

### Volume keys

Off by default (Settings, Gestures). With **Volume keys** on, volume down turns to the next Page (up, the previous;
**Reverse** swaps them) and scrolls the app drawer, the Library tab (a page at a time), Vocabulary, Stats and Settings.
They stop at the first and last and never wrap; a held key does not repeat. The keys stop changing the volume on the
launcher's screens (never while the keyboard is open, and never in dialogs).

## App drawer

Lists launchable apps (no `QUERY_ALL_PACKAGES`; a `queries` intent covers launcher apps), with
work and Private Space profiles on Android 15+.

With more than one profile the drawer has a tab per profile. Typing in the search box searches every
profile at once and hides the tabs: results are one flat alphabetical list, with a briefcase after Work
apps and a lock after Private Space apps (a locked Private Space lists none). Clearing the box returns
to the open tab.

| Setting | Effect |
| --- | --- |
| Open the app on a single match | Off by default; fires only while typing forward |
| Label alignment | Left, Centre, Right |
| List alignment | Top, Middle, Bottom |
| Keyboard, icons, hidden apps, rename, background | See Settings > App Drawer |

Without a KOReader folder the drawer hides the Reading stats and Vocabulary entries.
