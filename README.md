<div align="center">

# <img src="assets/readme/icons/sigil.svg" width="38" height="38" alt=""> Tarnished Compendium

**An offline, fan-made Elden Ring boss checklist, dossier and interactive atlas for all 358 bosses of the Lands Between and the Realm of Shadow.**

[![Live Site](https://img.shields.io/badge/Live_Site-kyuzoo0705.github.io%2Ftarnished--compendium-c9a227?style=for-the-badge)](https://kyuzoo0705.github.io/tarnished-compendium/)
[![Bosses](https://img.shields.io/badge/Bosses-358-8b0000?style=for-the-badge)](#whats-inside)
[![Base + DLC](https://img.shields.io/badge/Base_268_%2B_DLC_90-c9a227?style=for-the-badge)](#whats-inside)
[![Offline](https://img.shields.io/badge/Offline-100%25-2e7d32?style=for-the-badge)](#run-locally)

[![Tarnished Compendium homepage](assets/readme/hero.webp)](https://kyuzoo0705.github.io/tarnished-compendium/)

*Every foe worth a health bar — from the windswept cliffs of Limgrave to the gilded ruins of the Realm of Shadow.*

</div>

## <img src="assets/readme/icons/sword.svg" width="22" height="22" alt=""> The Hunt

Tarnished Compendium is a dark, gold-leafed war table for hunters of the Lands Between. Track every boss in story order, log your deaths, read their lore, plan the kill, then mark them slain — all in one page that runs entirely in your browser. No accounts, no tracking, no network calls, no build step.

## <img src="assets/readme/icons/book.svg" width="22" height="22" alt=""> What's Inside

| Feature | What it does |
| :--- | :--- |
| <img src="assets/readme/icons/search.svg" width="18" height="18" alt=""> **Ledger of Foes** | Search, filter and sort all 358 bosses by area, difficulty, type or story order; mark bosses slain with a themed kill flourish. Everything is saved in your browser's local storage. |
| <img src="assets/readme/icons/skull.svg" width="18" height="18" alt=""> **Death Tracker** | Log deaths per boss with a stepper in each dossier, plus a separate count for non-boss deaths such as falls, traps and ambushes. |
| <img src="assets/readme/icons/map.svg" width="18" height="18" alt=""> **The Atlas** | 15 hand-cropped area maps plus three **Whole Map** plates — Lands Between, The Underground and Realm of Shadow — with every boss of that realm as a clickable marker. Pan, pinch and scroll to zoom, select a marker for a pin card, or jump to a boss from its dossier with *Show on map*. |
| <img src="assets/readme/icons/document.svg" width="18" height="18" alt=""> **Boss Dossiers** | Local artwork, lore and description, step-by-step **How to get there** directions, a Tactics note, **Preparation** and **How to kill** advice, damage types, weaknesses, resistances and tags for every encounter. |
| <img src="assets/readme/icons/grid.svg" width="18" height="18" alt=""> **Excel & JSON Export / Import** | Export a themed `.xlsx` workbook with two sheets: a Summary and the Boss Ledger (columns A–Q, including How to get there, Preparation and How to kill), or a portable `.json` backup compatible with the Android app. Import either format to restore slain marks and death counts. |

## <img src="assets/readme/icons/fit.svg" width="22" height="22" alt=""> A Look Inside

| Boss Dossier | Directions, Tactics & Guides |
| :---: | :---: |
| [![Malenia's boss dossier](assets/readme/dossier.webp)](https://kyuzoo0705.github.io/tarnished-compendium/) | [![How to get there, tactics, preparation and how to kill](assets/readme/guides.webp)](https://kyuzoo0705.github.io/tarnished-compendium/) |
| *Artwork, lore and stats for all 358 foes.* | *Step-by-step directions and advice for the fight.* |

[![The Atlas and boss ledger side by side](assets/readme/atlas.webp)](https://kyuzoo0705.github.io/tarnished-compendium/)

*The hand-cropped Atlas on the left, the full searchable ledger on the right.*

## <img src="assets/readme/icons/terminal.svg" width="22" height="22" alt=""> Run Locally

Either open `index.html` directly in a browser, or serve the folder:

```sh
python3 -m http.server 8765
```

Then visit <http://127.0.0.1:8765>. A static server or `file://` both work — the site makes no external requests.

## <img src="assets/readme/icons/download.svg" width="22" height="22" alt=""> Excel Notes

- `Boss Ledger` combines slain marks, death counts, tactics, route directions and both guide columns for all 358 bosses, with working filters and a footer row for non-boss deaths.
- Import is header-driven: it looks for the `ID`, `Boss`, `Status` and `Deaths` columns, so files exported before the guide or route columns were added still import cleanly. Guide and route text is informational and is not read back.

## <img src="assets/readme/icons/folder.svg" width="22" height="22" alt=""> Project Layout

```
index.html              App shell, inline SVG icons, credits
styles.css              Theme, layout and responsive rules
app.js                  State, ledger, atlas, modal, death tracker, import/export glue
js/data.js              Boss roster, tabs, regions and realm metadata
js/guides.js            Preparation / How to kill entries (230 unique boss names)
js/routes.js            How to get there directions for all 358 bosses (keyed by boss id)
js/lore/                Lore and flavour text for each boss
js/images.js            Map of boss id → local artwork path
js/export.js            Excel export builder (ExcelJS) and readState helper
js/export-cover.js      Cover art data for the exported workbook
js/vendor/              Bundled ExcelJS and its MIT licence
assets/bosses/          358 local boss artworks (WebP)
assets/maps/            15 area plates and 3 whole-realm maps (WebP)
assets/fonts/           Self-hosted Cinzel, Cormorant Garamond and Jost
assets/readme/          Screenshots used in this README
```

## <img src="assets/readme/icons/shield.svg" width="22" height="22" alt=""> Built With

- Pure HTML, CSS and vanilla JavaScript — no framework, no bundler, no build step.
- Browser `localStorage` for slain marks and death counts.
- [ExcelJS](https://github.com/exceljs/exceljs) bundled locally for the workbook export.
- Self-hosted Cinzel, Cormorant Garamond and Jost fonts.

## <img src="assets/readme/icons/heart.svg" width="22" height="22" alt=""> Credits & Disclaimer

This is an unofficial, fan-made project, not affiliated with or endorsed by FromSoftware or Bandai Namco Entertainment.

- *Elden Ring* and *Shadow of the Erdtree* © FromSoftware, Inc. / Bandai Namco Entertainment. Boss names, locations, lore and game imagery belong to their respective owners; this is a non-commercial fan project.
- The 358-boss roster order follows [Rock Paper Shotgun's Elden Ring boss locations guide](https://www.rockpapershotgun.com/elden-ring-boss-locations).
- Map tiles, markers and world coordinates are derived from [EthanShoeDev / elden-ring-compass](https://github.com/EthanShoeDev/elden-ring-compass).
- Cinzel, Cormorant Garamond and Jost are self-hosted under the SIL Open Font License.
- Excel export uses [ExcelJS](https://github.com/exceljs/exceljs) (MIT); see `js/vendor/EXCELJS-LICENSE.txt`.
