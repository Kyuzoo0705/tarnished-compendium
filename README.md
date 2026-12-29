# Tarnished Compendium

**Live site:** <https://kyuzoo0705.github.io/the-tarnished-ledger/>

Tarnished Compendium is an offline, fan-made Elden Ring boss checklist and atlas for all 358 bosses of *Elden Ring* and *Shadow of the Erdtree* (268 base game, 90 DLC). No build step, no accounts, no tracking — open the page and start hunting.

## Features

- **Ledger of Foes** — search, filter and sort all 358 bosses by area, difficulty, type or story order; mark bosses slain with a themed kill flourish; everything is saved in your browser's local storage.
- **Death tracker** — log deaths per boss (with a stepper in each dossier) plus a separate count for non-boss deaths such as falls and traps.
- **Boss dossiers** — local artwork, lore and description, step-by-step **How to get there** directions, a Tactics note, **Preparation** and **How to kill** advice, damage types, weaknesses, resistances and tags for every encounter.
- **The Atlas** — 15 hand-cropped area maps plus three **Whole Map** plates (Lands Between, The Underground, Realm of Shadow) with every boss of that realm as a clickable marker. Pan, pinch and scroll to zoom; select a marker for a pin card, or jump to a boss from its dossier with *Show on map*.
- **Excel export and import** — export a themed `.xlsx` workbook with two sheets: a Summary and the Boss Ledger (columns A–Q, including How to get there, Preparation and How to kill). Import it back, or import an older JSON save, to restore slain marks and death counts.

## Run locally

Either open `index.html` directly in a browser, or serve the folder:

```sh
python3 -m http.server 8765
```

Then visit <http://127.0.0.1:8765>. A static server or `file://` both work; the site makes no external requests.

## Excel notes

- `Boss Ledger` combines slain marks, death counts, tactics, route directions and both guide columns for all 358 bosses, with working filters and a footer row for non-boss deaths.
- Import is header-driven: it looks for the `ID`, `Boss`, `Status` and `Deaths` columns, so files exported before the guide or route columns were added still import cleanly. Guide and route text is informational and is not read back.

## Project layout

```
index.html            App shell, inline SVG icons, credits
styles.css            Theme, layout and responsive rules
app.js                State, ledger, atlas, modal, death tracker, import/export glue
js/data.js            Boss roster, tabs, regions and realm metadata
js/guides.js          Preparation / How to kill entries (230 unique boss names)
js/routes.js          How to get there directions for all 358 bosses (keyed by boss id)
js/lore/              Lore and flavour text for each boss
js/images.js          Map of boss id → local artwork path
js/export.js          Excel export builder (ExcelJS) and readState helper
js/export-cover.js    Cover art data for the exported workbook
js/vendor/            Bundled ExcelJS and its MIT licence
assets/bosses/        358 local boss artworks (WebP)
assets/maps/          15 area plates and 3 whole-realm maps (WebP)
assets/fonts/         Self-hosted Cinzel, Cormorant Garamond and Jost
```

## Credits and disclaimer

This is an unofficial, fan-made project, not affiliated with or endorsed by FromSoftware or Bandai Namco Entertainment.

- *Elden Ring* and *Shadow of the Erdtree* © FromSoftware, Inc. / Bandai Namco Entertainment. Boss names, locations, lore and game imagery belong to their respective owners; this is a non-commercial fan project.
- The 358-boss roster order follows [Rock Paper Shotgun's Elden Ring boss locations guide](https://www.rockpapershotgun.com/elden-ring-boss-locations).
- Map tiles, markers and world coordinates are derived from [EthanShoeDev / elden-ring-compass](https://github.com/EthanShoeDev/elden-ring-compass).
- Cinzel, Cormorant Garamond and Jost are self-hosted under the SIL Open Font License.
- Excel export uses [ExcelJS](https://github.com/exceljs/exceljs) (MIT); see `js/vendor/EXCELJS-LICENSE.txt`.
