# Translations

The launcher follows the system language; **Settings > Language** overrides it. English is the source
text, with French, Spanish and Chinese (Simplified) translations. A string with no translation shows in English and does not fail
the build (`MissingTranslation` is off in lint).

## Where the text lives

- `presentation/src/main/res/values/strings_*.xml`: the screens and widgets, one file per area.
- `app/src/main/res/values/strings.xml`: names Android shows (widget picker, tiles, shortcuts) and pop-up messages.
- `design-system/src/main/res/values/strings.xml`: the shared controls (edit bar, stepper, colour picker).

A translation is a file of the same name under `values-<language>/` (`values-b+zh+Hans/` for Simplified
Chinese, so that Traditional Chinese devices get English rather than Simplified).

## Adding a language

1. Copy each `strings_*.xml` and `strings.xml` into `values-<code>/` and translate it. Leave out
   strings marked `translatable="false"`.
2. Add the locale to `app/src/main/res/xml/locales_config.xml`.
3. Add it to `AppLanguage` (domain) and to the choices on the Language screen.
4. Set `date_day_month` and `date_clock` to how the language writes dates.
5. Open a pull request.

## Writing code

- No literal screen text: use `stringResource`, `pluralStringResource` for counts, or
  `context.getString` outside Compose.
- `domain` has no resources. Name its enums in the UI layer.
- Stored values (enum names, keys, Backup fields) never depend on the language.
- Format dates and numbers with `Locale.getDefault()`, which follows the chosen language.

## French

Address the reader as "vous", and follow Android's and KOReader's wording.

## Spanish and Chinese

Spanish addresses the reader as "tú". Chinese uses full-width punctuation and a space between Chinese
and Latin words. Neither has been checked by a native speaker: corrections are welcome.
