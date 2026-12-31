#!/usr/bin/env python3
"""Build android/tools/armory.json from Maxroll.gg's static Elden Ring data.

Usage:
    python3 android/tools/extract_maxroll_armory.py [--source <er_data.mjs>]

Without --source the script downloads Maxroll's static `er-tools` chunk and
imports it through Node. Existing locations, armor-set labels and legacy
descriptions are preserved by item name.
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import tempfile
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TOOLS = os.path.join(ROOT, "android", "tools")
ARMORY_JSON = os.path.join(TOOLS, "armory.json")
COMPENDIUM_JSON = os.path.join(ROOT, "android", "app", "src", "main", "assets", "compendium.json")
MAXROLL_CHUNK = "https://assets-ng.maxroll.gg/er-tools/er-chunk-00-9c8dacb3.js"

WEAPON_TYPE_NAMES = {
    "65": "Small Shields", "67": "Medium Shields", "69": "Greatshields", "90": "Thrusting Shields",
}
SHIELD_TYPES = {"65", "67", "69", "90"}
ARROW_TYPES = {"81", "83", "85", "86"}
ARMOR_CATEGORIES = {"head": "Helm", "body": "Chest Armor", "arm": "Gauntlets", "leg": "Leg Armor"}
ATTR_KEYS = {
    "strength": "STR", "agility": "DEX", "dexterity": "DEX",
    "intelligence": "INT", "faith": "FAI", "arcane": "ARC",
}


def clean(text):
    if not isinstance(text, str):
        return ""
    text = text.replace("\r\n", "\n").replace("\r", "\n")
    text = re.sub(r"[ \t]+\n", "\n", text)
    text = re.sub(r"\n{3,}", "\n\n", text)
    text = text.strip()
    # Maxroll's payload uses a literal "%null%" placeholder for empty fields.
    return "" if text == "%null%" else text


def load_maxroll(source):
    if source:
        path = os.path.abspath(source)
    else:
        tmp = tempfile.mkdtemp(prefix="maxroll-")
        raw = os.path.join(tmp, "chunk.js")
        urllib.request.urlretrieve(MAXROLL_CHUNK, raw)
        path = os.path.join(tmp, "chunk.mjs")
        shutil.copyfile(raw, path)
    mjs = path if path.endswith(".mjs") else path + ".mjs"
    if mjs != path:
        shutil.copyfile(path, mjs)
    script = (
        "import d from %s; process.stdout.write(JSON.stringify(d));"
        % json.dumps("file://" + mjs)
    )
    out = subprocess.check_output(["node", "--input-type=module", "-e", script])
    return json.loads(out)


def name_key(name):
    key = re.sub(r"[^a-z0-9]+", "", str(name).lower())
    # Maxroll spells this legacy item name with a trailing "e".
    return {"ancestralspiritshorne": "ancestralspiritshorn"}.get(key, key)


def load_old():
    old_by_name = {}
    old_talismans = {}
    if os.path.exists(ARMORY_JSON):
        old = json.load(open(ARMORY_JSON, encoding="utf-8"))
        for kind in ("weapons", "shields", "armors"):
            for item in old.get(kind, []):
                old_by_name.setdefault(name_key(item["name"]), item)
    if os.path.exists(COMPENDIUM_JSON):
        try:
            comp = json.load(open(COMPENDIUM_JSON, encoding="utf-8"))
            for item in comp.get("armory", {}).get("talismans", []):
                old_talismans.setdefault(name_key(item["name"]), item)
        except Exception:
            pass
    return old_by_name, old_talismans


def num(value, default=0.0):
    try:
        if isinstance(value, str):
            value = value.strip()
        return float(value)
    except (TypeError, ValueError):
        return default


def dlc_flag(record):
    return 1 if record.get("dlc") == "shadow-of-the-erdtree" else 0


def scaling_grade(value):
    value = num(value)
    if value >= 175:
        return "S"
    if value >= 140:
        return "A"
    if value >= 90:
        return "B"
    if value >= 60:
        return "C"
    if value >= 25:
        return "D"
    if value >= 1:
        return "E"
    return ""


def scaling_list(corrections):
    out = []
    for key in ("strength", "agility", "intelligence", "faith", "arcane"):
        grade = scaling_grade((corrections or {}).get(key))
        if grade:
            out.append([ATTR_KEYS[key], grade])
    return out


def requirements_list(requirements):
    out = []
    if not requirements:
        return out
    for key in ("strength", "agility", "intelligence", "faith", "arcane"):
        value = requirements.get(key)
        if value is None:
            # Some records spell dexterity out in full.
            if key == "agility":
                value = requirements.get("dexterity")
        if value is not None:
            try:
                value = int(float(value))
            except (TypeError, ValueError):
                continue
            if value > 0:
                out.append([ATTR_KEYS[key], value])
    return out


def text_fields(record):
    """Split the game text into an intro description and the remaining lore/notes."""
    text = clean(record.get("description", ""))
    if not text:
        return "", ""
    if "\n\n" in text:
        first, rest = text.split("\n\n", 1)
        return first.strip(), rest.strip()
    return text, ""


def description_fields(record, old):
    desc, lore = text_fields(record)
    if desc:
        return desc, lore
    return clean((old or {}).get("desc", "")), ""


def old_location(old):
    return (old or {}).get("loc", "") or ""


def base_weapon(record):
    return bool(record.get("isBaseWeapon")) or record.get("type") in ARROW_TYPES


def build_armory(data, old_by_name, old_talismans):
    weapons, shields = [], []
    weapon_categories = []
    ash_by_art = {}
    for ash in data.get("ashesOfWar", {}).values():
        art = str(ash.get("swordArtId", ""))
        if art and art not in ash_by_art:
            ash_by_art[art] = ash.get("name", "")

    type_order = []
    for type_id, meta in data.get("weaponTypes", {}).items():
        name = meta.get("pluralName") or meta.get("name") or ""
        if name and name not in type_order:
            type_order.append(name)
    # Weapon types that exist in the payload but only in the category map.
    for meta in data.get("weaponCategories", {}).values():
        name = meta.get("pluralName") or ""
        if name and name not in type_order:
            type_order.append(name)
    weapon_categories = list(type_order)

    for key, rec in data.get("weapons", {}).items():
        if not base_weapon(rec):
            continue
        is_shield = rec.get("type") in SHIELD_TYPES
        type_meta = data.get("weaponTypes", {}).get(str(rec.get("type", "")), {})
        category = type_meta.get("pluralName") or type_meta.get("name") or ""
        if not category:
            cat_meta = data.get("weaponCategories", {}).get(str(rec.get("category", "")), {})
            category = cat_meta.get("pluralName") or cat_meta.get("name") or "Weapons"
        if is_shield and category not in weapon_categories:
            weapon_categories.append(category)
        old = old_by_name.get(name_key(rec.get("name", "")), {})
        desc, lore = description_fields(rec, old)
        damage = rec.get("damage") or {}
        guard = rec.get("guardAbsorption") or {}
        atk = [
            num(damage.get("physical")),
            num(damage.get("magic")),
            num(damage.get("fire")),
            num(damage.get("lightning")),
            num(damage.get("holy")),
            num(rec.get("critical")),
        ]
        defense = [
            num(guard.get("physical")),
            num(guard.get("magic")),
            num(guard.get("fire")),
            num(guard.get("lightning")),
            num(guard.get("holy")),
            num(guard.get("stability")),
        ]
        skill = ash_by_art.get(str(rec.get("swordArtId", "")), "")
        effects = [clean(e) if isinstance(e, str) else clean(e.get("name", "")) for e in (rec.get("effects") or [])]
        passive = clean(rec.get("info", "")) or " · ".join(e for e in effects if e)
        facts = []
        if rec.get("attackType"):
            facts.append(["Attack type", ", ".join(rec["attackType"]).title()])
        if rec.get("poiseDamage"):
            facts.append(["Poise damage", str(rec["poiseDamage"])])
        if rec.get("weight") not in (None, "", 0, "0"):
            facts.append(["Weight", str(rec["weight"])])
        if rec.get("canChangeAshOfWar"):
            facts.append(["Ash of War", "Changeable"])
        item = {
            "id": old.get("id") or (("s-" if is_shield else "w-") + key),
            "name": rec.get("name", "").strip(),
            "cat": category,
            "dlc": dlc_flag(rec),
            "w": num(rec.get("weight")),
            "atk": atk,
            "def": defense,
            "sc": scaling_list(rec.get("corrections")),
            "req": requirements_list(rec.get("requirements")),
            "skill": skill,
            "pass": passive,
            "loc": old_location(old),
            "desc": desc,
            "lore": lore,
            "facts": facts,
        }
        if is_shield:
            shields.append(item)
        else:
            weapons.append(item)

    armor_categories = ["Helm", "Chest Armor", "Gauntlets", "Leg Armor"]
    armors = []
    for key, rec in data.get("armor", {}).items():
        old = old_by_name.get(name_key(rec.get("name", "")), {})
        desc, lore = description_fields(rec, old)
        defense = rec.get("defense") or {}
        res = rec.get("resistances") or {}
        neg = [
            round(num(defense.get("physical")) * 100),
            round(num(defense.get("strike")) * 100),
            round(num(defense.get("slash")) * 100),
            round(num(defense.get("pierce")) * 100),
            round(num(defense.get("magic")) * 100),
            round(num(defense.get("fire")) * 100),
            round(num(defense.get("lightning")) * 100),
            round(num(defense.get("holy")) * 100),
        ]
        resistances = [
            num(res.get(k)) for k in ("disease", "bleed", "blight", "frost", "sleep", "madness")
        ]
        item = {
            "id": old.get("id") or "a-" + key,
            "name": rec.get("name", "").strip(),
            "cat": ARMOR_CATEGORIES.get(rec.get("type", ""), "Armor"),
            "dlc": dlc_flag(rec),
            "w": num(rec.get("weight")),
            "neg": neg,
            "res": resistances,
            "desc": desc,
            "lore": lore,
            "loc": old_location(old),
            "set": old.get("set", ""),
            "facts": [],
        }
        if rec.get("info"):
            item["pass"] = clean(rec["info"])
        armors.append(item)

    talismans = []
    for key, rec in data.get("accessories", {}).items():
        old = old_talismans.get(name_key(rec.get("name", "")), {})
        desc, lore = description_fields(rec, old)
        effects = []
        for effect in rec.get("effects") or []:
            name = clean(effect.get("name", ""))
            if name:
                effects.append(name)
        passive = clean(rec.get("info", "")) or (old or {}).get("pass", "") or " · ".join(effects)
        facts = [["Effect", passive]] if passive else []
        if num(rec.get("weight")) > 0:
            facts.append(["Weight", str(num(rec.get("weight")))])
        talismans.append({
            "id": old.get("id") or "t-" + key,
            "name": rec.get("name", "").strip(),
            "cat": "Talismans",
            "dlc": dlc_flag(rec),
            "w": num(rec.get("weight")),
            "pass": passive,
            "loc": old_location(old),
            "desc": desc,
            "lore": lore,
            "facts": facts,
        })

    ashes = []
    for key, rec in data.get("ashesOfWar", {}).items():
        desc, lore = text_fields(rec)
        fp = rec.get("fpCost") or {}
        fp_text = ", ".join(f"{k} {v}" for k, v in fp.items() if str(v) not in ("-1", "0"))
        affinity = data.get("weaponAffinities", {}).get(str(rec.get("defaultAffinity", "")), {})
        affinity_name = affinity.get("name", "") if isinstance(affinity, dict) else ""
        usable = [data.get("weaponTypes", {}).get(str(t), {}).get("pluralName", "") for t in rec.get("availableOnWeaponTypes", [])]
        usable = [u for u in usable if u]
        facts = []
        if affinity_name:
            facts.append(["Default affinity", affinity_name])
        if rec.get("isSpecial"):
            facts.append(["Special", "Unique skill"])
        if fp_text:
            facts.append(["FP cost", fp_text])
        if usable:
            facts.append(["Usable on", ", ".join(usable)])
        ashes.append({
            "id": "ash-" + key,
            "name": rec.get("name", "").strip(),
            "cat": "Ashes of War",
            "dlc": dlc_flag(rec),
            "w": 0,
            "pass": clean(rec.get("info", "")) or " · ".join(facts[0][1:]) if facts else "",
            "desc": desc,
            "lore": lore,
            "loc": "",
            "facts": facts,
        })

    spells = []
    for key, rec in data.get("magics", {}).items():
        desc, lore = text_fields(rec)
        fp = rec.get("fpCost") or []
        fp_text = " / ".join(str(v) for v in fp if num(v) > 0)
        facts = []
        if fp_text:
            facts.append(["FP cost", fp_text])
        if rec.get("staminaCost"):
            facts.append(["Stamina cost", str(rec["staminaCost"])])
        if rec.get("slots"):
            facts.append(["Memory slots", str(rec["slots"])])
        if rec.get("magicCategory"):
            facts.append(["School", ", ".join(str(c).replace("-", " ").title() for c in rec["magicCategory"])])
        school = "Sorceries" if rec.get("magicType") == "sorcery" else "Incantations"
        spells.append({
            "id": "sp-" + key,
            "name": rec.get("name", "").strip(),
            "cat": school,
            "dlc": dlc_flag(rec),
            "w": 0,
            "req": requirements_list(rec.get("requirements")),
            "pass": clean(rec.get("info", "")),
            "desc": desc,
            "lore": lore,
            "loc": "",
            "facts": facts,
        })

    goods_types = data.get("goodsTypes", {})
    goods = []
    goods_category_order = []
    for type_id, meta in goods_types.items():
        name = meta.get("pluralName") or meta.get("name") or ""
        if name:
            goods_category_order.append(name)
    goods_present = []
    for key, rec in data.get("goods", {}).items():
        type_id = str(rec.get("type", ""))
        meta = goods_types.get(type_id, {})
        category = meta.get("pluralName") or meta.get("name") or "Items"
        if category not in goods_present:
            goods_present.append(category)
        desc, lore = text_fields(rec)
        if len(desc) < 10:
            desc = (
                f"{rec.get('name', '').strip()} is a gesture the Tarnished can perform. "
                "A wordless expression of feeling offered without speech."
            )
        facts = [["Category", category]]
        goods.append({
            "id": "g-" + key,
            "name": rec.get("name", "").strip(),
            "cat": category,
            "dlc": dlc_flag(rec),
            "w": 0,
            "pass": clean(rec.get("info", "")),
            "desc": desc,
            "lore": lore,
            "loc": "",
            "facts": facts,
        })
    goods_orders = [n for n in goods_category_order if n in goods_present] + [
        n for n in goods_present if n not in goods_category_order
    ]

    spirits = []
    for key, rec in data.get("summons", {}).items():
        if re.search(r"-\d+$", key):
            continue
        desc, lore = text_fields(rec)
        facts = []
        if rec.get("fpCost") not in (None, -1, 0):
            facts.append(["FP cost", str(rec["fpCost"])])
        if rec.get("hpCost") not in (None, -1, 0):
            facts.append(["HP cost", str(rec["hpCost"])])
        facts.append(["Upgradeable", "Yes" if rec.get("upgradeMaterialId") or any(
            k.startswith(key + "-") for k in data.get("summons", {})
        ) else "No"])
        spirits.append({
            "id": "spi-" + key,
            "name": rec.get("name", "").strip(),
            "cat": "Spirit Ashes",
            "dlc": dlc_flag(rec),
            "w": 0,
            "pass": clean(rec.get("info", "")),
            "desc": desc,
            "lore": lore,
            "loc": "",
            "facts": facts,
        })

    runes = []
    for key, rec in data.get("greatRunes", {}).items():
        desc, lore = text_fields(rec)
        runes.append({
            "id": "r-" + key,
            "name": rec.get("name", "").strip(),
            "cat": "Great Runes",
            "dlc": dlc_flag(rec),
            "w": 0,
            "pass": clean(rec.get("info", "")),
            "desc": desc,
            "lore": lore,
            "loc": "",
            "facts": [["Effect", clean(rec.get("info", ""))]] if rec.get("info") else [],
        })

    classes = []
    for key, rec in data.get("classes", {}).items():
        stats = rec.get("stats") or {}
        facts = [["Level", str(rec.get("level", ""))]]
        for stat_key, label in (
            ("vigor", "Vigor"), ("mind", "Mind"), ("endurance", "Endurance"),
            ("strength", "Strength"), ("dexterity", "Dexterity"),
            ("intelligence", "Intelligence"), ("faith", "Faith"), ("arcane", "Arcane"),
        ):
            if stat_key in stats:
                facts.append([label, str(stats[stat_key])])
        desc = (
            f"Starting class. Begins at level {rec.get('level', '?')} with "
            + ", ".join(f"{label} {stats[stat_key]}" for stat_key, label in (
                ("vigor", "Vigor"), ("mind", "Mind"), ("endurance", "Endurance"),
                ("strength", "Strength"), ("dexterity", "Dexterity"),
                ("intelligence", "Intelligence"), ("faith", "Faith"), ("arcane", "Arcane"),
            ) if stat_key in stats)
            + "."
        )
        classes.append({
            "id": "c-" + key,
            "name": rec.get("name", "").strip(),
            "cat": "Starting Classes",
            "dlc": 0,
            "w": 0,
            "pass": "",
            "desc": desc,
            "lore": "",
            "loc": "",
            "facts": facts,
        })

    def sorted_by_category(items, order):
        index = {name: i for i, name in enumerate(order)}
        return sorted(items, key=lambda item: (index.get(item["cat"], 999), item["name"].lower()))

    weapons = sorted_by_category(weapons, weapon_categories)
    shields = sorted_by_category(shields, weapon_categories)
    weapon_categories = [n for n in weapon_categories if any(i["cat"] == n for i in weapons)]
    shield_categories = [n for n in weapon_categories + ["Small Shields", "Medium Shields", "Greatshields", "Thrusting Shields"] if any(i["cat"] == n for i in shields)]
    # preserve canonical shield order
    shield_order = ["Small Shields", "Medium Shields", "Greatshields", "Thrusting Shields"]
    shield_categories = [n for n in shield_order if any(i["cat"] == n for i in shields)]
    armors = sorted_by_category(armors, armor_categories)
    spells = sorted_by_category(spells, ["Sorceries", "Incantations"])
    goods = sorted_by_category(goods, goods_orders)
    ashes = sorted(ashes, key=lambda i: i["name"].lower())
    spirits = sorted(spirits, key=lambda i: i["name"].lower())
    runes = sorted(runes, key=lambda i: i["name"].lower())
    classes = sorted(classes, key=lambda i: i["name"].lower())

    return {
        "weapons": weapons,
        "shields": shields,
        "armors": armors,
        "talismans": sorted(talismans, key=lambda i: i["name"].lower()),
        "ashes": ashes,
        "spells": spells,
        "goods": goods,
        "spirits": spirits,
        "runes": runes,
        "classes": classes,
        "orders": {
            "weapons": weapon_categories,
            "shields": shield_categories,
            "armors": [n for n in armor_categories if any(i["cat"] == n for i in armors)],
            "talismans": ["Talismans"],
            "ashes": ["Ashes of War"],
            "spells": ["Sorceries", "Incantations"],
            "goods": goods_orders,
            "spirits": ["Spirit Ashes"],
            "runes": ["Great Runes"],
            "classes": ["Starting Classes"],
        },
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", help="path to Maxroll data module (.js/.mjs)")
    args = parser.parse_args()
    data = load_maxroll(args.source)
    old_by_name, old_talismans = load_old()
    armory = build_armory(data, old_by_name, old_talismans)
    with open(ARMORY_JSON, "w", encoding="utf-8") as f:
        json.dump(armory, f, ensure_ascii=False, separators=(",", ":"))
    counts = {kind: len(items) for kind, items in armory.items() if isinstance(items, list)}
    print("armory:", counts, "total", sum(counts.values()))
    for kind, items in armory.items():
        if not isinstance(items, list):
            continue
        missing = [i["name"] for i in items if not i.get("desc", "").strip()]
        if missing:
            print(f"WARN {kind}: {len(missing)} missing descriptions, e.g. {missing[:5]}")
        ids = [i["id"] for i in items]
        assert len(ids) == len(set(ids)), f"duplicate ids in {kind}"
    assert sum(counts.values()) == 2917, counts
    all_ids = [item["id"] for kind, items in armory.items() if isinstance(items, list) for item in items]
    assert len(all_ids) == len(set(all_ids)), "duplicate ids across armory kinds"


if __name__ == "__main__":
    main()
