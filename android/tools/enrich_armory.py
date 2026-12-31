#!/usr/bin/env python3
"""Enrich armory.json with acquisition text, source tags and icon paths.

Sources:
  * er-guide items JSON (community Elden Ring guide data) for acquisition notes.
  * elden-ring-compass data JSON (open-source item database) for item icons.
Both are only needed when regenerating the committed android/tools/armory.json.

Usage:
  python3 android/tools/enrich_armory.py --erguide /path/to/er-guide-items.json --compass /path/to/compass-json-dir
"""
import argparse
import html
import json
import os
import re
import unicodedata

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ARMORY = os.path.join(ROOT, "android", "tools", "armory.json")
ICON_MAP = os.path.join(ROOT, "android", "tools", "armory_icon_sources.json")

COMPASS_KIND = {
    "weapons": "weapons", "shields": "weapons", "armors": "armor",
    "talismans": "talismans", "ashes": "ashes", "spells": "spells",
    "goods": "goods", "spirits": "spirits",
}

ALIASES = {
    "armors": {"chaingauntlets": "gauntlets"},
    "talismans": {"ancestralspiritshorne": "ancestralspiritshorn"},
    "spells": {"terramagicus": "terramagica"},
    "goods": {
        "phantomfesteringbloodyfinger": "festeringbloodyfinger",
        "notethepreceptorssecrets": "notethepreceptorssecret",
        "notewalkingmausoleum": "notewanderingmausoleum",
    },
}

LOC_RE = re.compile(
    r"(?i)\b(found|dropped|drops|drop from|sold by|sold at|purchased|bought|"
    r"obtained|loot|looted|chest|reward|given by|received from|inside|behind|"
    r"corpse|altar|site of grace|grace|catacombs|tunnel|ruins|castle|fort|"
    r"evergaol|church|tower|bridge|cave|cavern|swamp|shore|lake|forest|village|"
    r"manor|capital|haligtree|nokron|nokstella|mohgwyn|farum azula|stormveil|"
    r"raya lucaria|leyndell|caelid|limgrave|liurnia|altus|mountaintop|snowfield|"
    r"shadow keep|gravesite|scadu|rauh|belurat|environs|abyssal|cerulean|charo|"
    r"jagged|ancient ruins|room|hall|rooftop|balcony|stairs|staircase|island|"
    r"river|waterfall|road|encampment|settlement|keep|sanctum|temple|shrine|"
    r"mausoleum|tomb|graveyard|graves|burial|underground|subterranean|sewer|"
    r"sewers|aqueduct|academy|gelmir|volcano|mountain|hill|cliff|plateau|"
    r"highway|belfries|waygate|portal|gaol|jail|prison|fortress|rampart|wall|"
    r"field|woods|grove|woodland|marsh|wetland|pond|mine|quarry|pit|chasm|"
    r"realm|land|labyrinth|maze|door|gatehouse)\b"
)


def norm(value):
    value = unicodedata.normalize("NFKD", value or "").encode("ascii", "ignore").decode()
    value = value.lower().strip()
    value = re.sub(r"^\[error\]\s*", "", value)
    value = re.sub(r"^ash of war:\s*", "", value)
    value = value.replace("’", "'")
    value = re.sub(r"[^a-z0-9]+", "", value)
    return value


def clean_text(value):
    if not value:
        return ""
    value = re.sub(r"<[^>]+>", " ", value)
    value = html.unescape(value)
    value = value.replace("\u00a0", " ")
    value = re.sub(r"\s+", " ", value).strip()
    value = re.sub(r"\s+([.,;:!?])", r"\1", value)
    if len(value) > 520:
        cut = value[:520]
        space = cut.rfind(" ")
        value = (cut[:space] if space > 300 else cut).rstrip(".,;: ") + "…"
    return value


def build_erguide_index(items):
    index = {}
    for item in items:
        n = norm(item.get("name", ""))
        if not n:
            continue
        acq = clean_text(item.get("acquisition", ""))
        if not acq:
            continue
        if n not in index or len(acq) > len(index[n]):
            index[n] = acq
    return index


def reliable_location(acq, item):
    if not acq or len(acq) < 12:
        return False
    desc = clean_text(item.get("desc", ""))
    if desc:
        a, d = norm(acq)[:60], norm(desc)[:60]
        if a and d and (a == d or (len(a) > 30 and a in d) or (len(d) > 30 and d in a)):
            return False
    return bool(LOC_RE.search(acq))


def is_craftable(item):
    hay = " ".join(str(item.get(k, "")) for k in ("desc", "pass", "lore", "facts")).lower()
    return "craftable item" in hay or "crafted with" in hay


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--erguide", required=True)
    ap.add_argument("--compass", required=True)
    args = ap.parse_args()

    armory = json.load(open(ARMORY, encoding="utf-8"))
    erguide_items = json.load(open(args.erguide, encoding="utf-8"))
    er_index = build_erguide_index(erguide_items)

    # ---- Acquisition / source tags ----
    for kind, items in armory.items():
        if kind == "orders" or not isinstance(items, list):
            continue
        loc_filled = 0
        for item in items:
            if kind == "classes":
                if not item.get("loc"):
                    item["loc"] = "Chosen during character creation."
                item["src"] = "Starting class"
            elif kind == "runes":
                item["src"] = "Great Rune"
            elif kind == "goods" and is_craftable(item):
                item["src"] = "Craftable"
            elif kind == "goods" and "Cookbook" in item.get("name", ""):
                item["src"] = "Recipe book"
            if not (item.get("loc") or "").strip():
                acq = er_index.get(norm(item.get("name", "")))
                # Try dropping a parenthetical suffix (e.g. "(Altered)") if needed.
                if not acq:
                    base = re.sub(r"\s*\([^)]*\)\s*$", "", item.get("name", ""))
                    acq = er_index.get(norm(base))
                if reliable_location(acq, item):
                    item["loc"] = acq
                    loc_filled += 1
        print(f"locations added: {kind} +{loc_filled}")

    # ---- Icon matching ----
    compass_index = {}
    for kind, filename in COMPASS_KIND.items():
        if filename not in compass_index:
            data = json.load(open(os.path.join(args.compass, filename + ".json"), encoding="utf-8"))
            idx = {}
            for row in data:
                name = str(row.get("name", ""))
                icon = str(row.get("icon", "") or "")
                n = norm(name)
                if not n or not icon or icon == "0":
                    continue
                if n.startswith("dlcdummy") or "error" in n:
                    continue
                is_dlc = bool(row.get("isDlc"))
                if n not in idx or (idx[n][1] and not is_dlc):
                    idx[n] = (icon, is_dlc)
            compass_index[filename] = idx

    icon_sources = {}
    for kind, items in armory.items():
        if kind == "orders" or not isinstance(items, list):
            continue
        idx = compass_index.get(COMPASS_KIND.get(kind, ""), {})
        matched = 0
        for item in items:
            n = norm(item.get("name", ""))
            n = ALIASES.get(kind, {}).get(n, n)
            hit = idx.get(n)
            if hit:
                icon_id = hit[0]
                item["icon"] = f"items/{icon_id}.webp"
                icon_sources[icon_id] = icon_id
                matched += 1
            else:
                item["icon"] = f"items/fallback_{kind}.webp"
                icon_sources[f"fallback_{kind}"] = None
        print(f"icons matched: {kind} {matched}/{len(items)}")

    json.dump(armory, open(ARMORY, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    json.dump(icon_sources, open(ICON_MAP, "w", encoding="utf-8"), indent=1, sort_keys=True)
    print("wrote", ARMORY, "and", ICON_MAP)


if __name__ == "__main__":
    main()
