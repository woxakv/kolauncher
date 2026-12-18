# Pages and the app drawer

## Pages

A **Page** is one home screen with a grid. Items on it are Launcher widgets (Clock, App List)
and Hosted widgets (any Android widget, including [Reading widgets](widgets.md)).

The grid is a **Fitted grid**: columns and rows are counted from the cell size (Settings > Pages & Widgets), then the
width and height left over after whole cells are shared across them, so cells are a little wider or taller than the
chosen size and no blank band is left at the sides or bottom (`FittedGrid`).

**External spacing** (the padding between a widget's content and the edge of its box, 16 dp by default) and **Gap
spacing** (the space between the items inside a widget, 0 dp by default) are set in Settings > Pages & Widgets, 0 to 48
dp in steps of 4. External replaces the old Side margins; an install that had them keeps nothing above or below until
External is first changed. A widget's box is always exactly its grid cells: spacing never changes its size or position,
only what is drawn inside it (`PageSpacing.resolvedFor`).

Every widget (Launcher, Reading and Hosted) can set its own External and Gap in its Options; a value it leaves unset
follows the global one (`WidgetSpacing`). The Launcher widgets draw it themselves, this app's own Reading widgets read
it from their settings (`look_external_dp`, `look_gap_dp`, written when it is set, so a Backup carries them) and the
global values from the launcher settings, and another app's widget is padded by External from outside.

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

The drawer's **Arrangement** (and each App List's, in its options) is a **List**, with icons off, left or right of
the name, or **Icons only**; or a **Grid** with the **label under the icon** or icons alone, in 2 to 6 **Columns**.
An **icon size** (Small to Extra large) is set per list; the default is Large for a Grid or Icons only, Medium
otherwise. In a Grid, Work and Private Space apps show Android's badge on the corner of the icon, not a mark after
the name. An App List Grid fills row by row, so it has no Direction.

Settings > Appearance > Advanced settings > Icons picks an installed **Icon pack**; the drawer and App Lists then draw
its icons, and an app the pack lacks keeps its own. **Grayscale icons**, beside it, draws every icon in grays.

| Setting | Effect |
| --- | --- |
| Open the app on a single match | Off by default; fires only while typing forward |
| Label alignment | Left, Centre, Right |
| List alignment | Top, Middle, Bottom |
| Keyboard, Arrangement, hidden apps, rename, background | See Settings > App Drawer |

The drawer lists every tab as an entry of its own, next to the installed apps: Library (once the Books folder is chosen), Vocabulary, Reading stats and Settings.
