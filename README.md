# KoLauncher

A minimal Android home-screen launcher for e-ink and standard devices. Pages of widgets, an app
drawer and gestures, and, if you use [KOReader](https://github.com/koreader/koreader), your
current book, reading stats and vocabulary on the home screen. It reads KOReader's own data and
never modifies it. No analytics, no All Files Access, and no outgoing connections (the only network use is the optional receive-a-book page, open on your local network while you choose).

> **Unofficial.** KoLauncher is an independent project, not affiliated with or endorsed by the
> KOReader project.

![KoLauncher on an e-ink Palma and on a phone](docs/screenshots/hero.png)

![Current book, bookshelf, stats and vocabulary on the home screen](docs/screenshots/reading.png)

![Presets, saved looks, gestures and the Navigation Bar](docs/screenshots/looks.png)

![An App List widget on the home screen and the App drawer](docs/screenshots/apps.png)

## Quick start

1. Get an Android 8.0+ device (built with the Boox Palma 2 in mind, works on any phone).
2. Install the signed APK from the
   [latest release](https://github.com/woxakv/kolauncher/releases/latest) (an F-Droid listing is
   pending), or build it: `./gradlew assembleDebug` (needs JDK 17 and the
   Android SDK; see [Building and testing](docs/building-and-testing.md)).
3. Open KoLauncher and set it as your default home app.
4. Optional, for reading features: pick your device's root "Internal Storage" folder when asked
   so KoLauncher can read KOReader's data and your Books folder.
5. Long-press a Page to add widgets. **Settings > How to Use the Launcher** explains the rest.

Without KOReader it works as a minimal launcher: Pages, Clock and App List widgets, the app
drawer and gestures.

## Documentation

- [Features](docs/features.md): what it does, screen by screen
- [Architecture](docs/architecture.md): modules and dependency rules
- [Reading sources and storage](docs/reading-sources.md): how KOReader data is read
- [Pages and the app drawer](docs/pages-and-drawer.md): Pages, widgets, drawer, gestures
- [Reading widgets](docs/widgets.md): the eight widgets and their refresh
- [Appearance and theming](docs/appearance.md): Accent, Paper and Ink, Design tokens, Card fill
- [Backup](docs/backup.md): what is saved and how import is checked
- [Building and testing](docs/building-and-testing.md)
- [Contributing](docs/contributing.md)
- [Changelog](CHANGELOG.md)

## Known limitations

- Time remaining is an estimate, so it can differ slightly from KOReader's own figure.
- Covers are fail-closed: a title mismatch shows the book without a cover.
- The Books folder can be on an SD card (grant it from the card in the folder picker). Books on a card are
  matched to KOReader's history by the path it records, `/storage/<card id>/...`. The KOReader folder is whichever
  folder you pick, under any name or on any volume.

## Credits and licence

Launcher features derive from [Olauncher](https://github.com/tanujnotes/Olauncher) by
tanujnotes. GNU General Public License v3.0, see [LICENSE](LICENSE).
