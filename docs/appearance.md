# Appearance and theming

The look is the *hairline* design language (ADR 0005),
made personal by ADR 0006. Settings live in
`AppearanceSettings` (domain), stored in DataStore, and reach Compose through `KoTheme`.

```mermaid
flowchart LR
    Repo[(AppearanceSettingsRepository)] --> VM[AppearanceSettingsViewModel]
    VM --> Theme[KoTheme]
    Theme --> C[Ko components]
    Repo --> Sync[WidgetAccentSync / WidgetPaperInk]
    Sync --> Widgets[Reading widgets]
    Repo --> Backup
```

## Pieces

| Setting | Meaning |
| --- | --- |
| Theme | Light, Dark or system |
| **Accent** | Optional highlight colour, chosen with the colour picker (wheel, brightness bar, hex, swatches) or the system colour |
| **Paper and Ink** | Background and text colour, set separately for Light and Dark. Grays are derived from the pair (`KoColors.derive`) |
| **Design tokens** | Corner radius, border width, text size per role |
| **Reading text size** | Small, Medium, Large or Extra large text for the Reading widgets, separate from the launcher's Text size (see [Reading widgets](widgets.md)) |
| **Card fill** | Fill of Sections, dialogs and menus, apart from Paper |
| **Fonts** | Any number of named Custom fonts, a Default font and one per Type role (see [Fonts](#fonts)) |
| **Background pictures** | Add as many as you like (Settings > Appearance > Background). Tap one to make it the current picture, remove one, or Remove all to go back to a solid background. The first picture added to a solid background becomes current and makes it see-through; later ones wait in the list. Removing the current picture moves to the next. The home screen and the app drawer share the current picture, each with its own opacity. An install from before keeps its picture as the first. With two or more pictures, **Rotate pictures** moves the current one on after a set number of hours (type a number, decimals allowed, 0.1 to 720: 0.5 is 30 minutes), In order or Random (every picture once before any repeats). It is checked when the launcher comes to the front, so there is no timer or background work: a launcher left closed for days moves one picture on. Turning it off keeps the typed hours |
| Reduce animations, Slide between pages | Motion |
| **E-ink preset** | One tap to e-ink friendly values; leaves custom colours alone |
| **Appearance presets** | E-ink and E-ink colour (small blue accent, 12dp corners) and Soft (warm tinted cards, 16dp corners, no borders, a 4dp shadow, system accent). One tap writes Paper, Ink, Card fill, corners, borders, shadow and Accent; Undo restores the previous look. "Save current look" keeps your own under a name (kept in a Backup). The preset in use shows as current until any of those values is edited |
| **Drop shadow** | A Design token, 0 to 8 dp under cards; 0 (the default, and in the E-ink presets) draws none. With a size set, **Shadow right**, **Shadow down** (0 to 12 dp), **Shadow blur** (Auto follows the size, or 0 to 12 dp) and **Shadow colour** appear. Left alone they keep the soft shadow; changing any draws a plain offset shadow, so 4 right, 4 down, blur 0 and a dark colour gives a hard block shadow. Presets, saved looks, Backups and "Back to the default look" include them (`ShadowStyle`) |

The Appearance screen shows Presets, the E-ink preset, Theme, Text and Background. Everything else is under
**Advanced settings**, closed until opened.

## Contrast: warn, never block

`PaperInk` measures contrast. A hard-to-read pair shows a warning and still saves; **Fix** picks the
nearest readable Ink (black or white always reaches 4.5:1 against any Paper). With a Card fill,
Fix uses an Ink readable on both; when none exists, Paper wins.

```mermaid
flowchart LR
    Pick[Pick Paper / Ink / Card fill] --> Check{Contrast ok?}
    Check -->|yes| Save
    Check -->|no| Warn[Warning] --> Save
    Warn --> Fix[Fix: nearest readable Ink] --> Save
```

## Fonts

`FontSettings` lists the added fonts (files in `CustomFontStore`), the Default font and the roles given
their own. A role resolves as: the widget's own choice, else the role's, else the Default, else the
system font; a font without a file is passed over. A widget's choices (`WidgetTextOverrides`) live in
its Glance state. A Backup keeps names and assignments only.

Settings > App Drawer ends with a closed **Advanced Appearance** section: a font and a size for the app
names in the drawer (not the app pickers). Unset follows the Section header font and size. A Backup
keeps it, naming the font.

## Where it lives

- Domain: `domain/appearance` (`AppearanceSettings`, `AccentResolver`, `PaperInk`, `TextSizes`,
  `WidgetAccent`, `ApplyEinkPresetUseCase`).
- Theme: `design-system/theme` (`KoTheme`, `KoTokens`, `KoColour`, `KoTypography`), with
  `LocalKoDarkTheme`, `LocalKoShape`, `LocalKoCardFill`.
- UI: `presentation/settings` (`AppearanceSettingsSection`, `PaperInkSection`,
  `DesignTokensSection`, `AccentSection`) and the Ko components, including `KoColourPicker`.
- A new component takes colours, radius, border and text size from the tokens, never literals;
  an architecture test enforces this.
