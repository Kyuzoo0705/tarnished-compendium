#!/usr/bin/env python3
"""Generate Android offline data, images, fonts and vector icons from the web app.

Run from the repository root:  python3 android/tools/generate_android_assets.py
Requires Pillow and fontTools (only needed when regenerating, not for Gradle builds).
"""
import json
import os
import re
import shutil
import subprocess
import sys
import xml.sax.saxutils as saxutils

from PIL import Image
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TOOLS = os.path.join(ROOT, "android", "tools")
APP = os.path.join(ROOT, "android", "app", "src", "main")
ASSETS = os.path.join(APP, "assets")
RES = os.path.join(APP, "res")


def decode_js_object(text, marker):
    """Return the JSON object literal that follows `marker` in a JS file (tolerates trailing commas)."""
    idx = text.index(marker) + len(marker)
    while text[idx] in " \t\r\n=":
        idx += 1
    chunk = text[idx:]
    # Remove trailing commas between JSON tokens (the hand-authored JS files allow them).
    out, in_str, esc, i = [], False, False, 0
    while i < len(chunk):
        c = chunk[i]
        if in_str:
            out.append(c)
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
            i += 1
            continue
        if c == '"':
            in_str = True
            out.append(c)
        elif c == ",":
            j = i + 1
            while j < len(chunk) and chunk[j] in " \t\r\n":
                j += 1
            if j < len(chunk) and chunk[j] in "}]":
                i += 1
                continue
            out.append(c)
        else:
            out.append(c)
        i += 1
    obj, _ = json.JSONDecoder().raw_decode("".join(out))
    return obj


def load_web_data():
    """Evaluate the web data files with Node and return their merged JSON payload."""
    script = r"""
const fs = require('fs');
global.window = {};
eval(fs.readFileSync('js/data.js', 'utf8'));
eval(fs.readFileSync('js/guides.js', 'utf8'));
eval(fs.readFileSync('js/routes.js', 'utf8'));
for (let i = 1; i <= 9; i++) {
  const f = `js/lore/part-0${i}.js`;
  if (fs.existsSync(f)) eval(fs.readFileSync(f, 'utf8'));
}
process.stdout.write(JSON.stringify({data: window.ER_DATA, guides: window.ER_GUIDES, routes: window.ER_ROUTES, lore: window.ER_LORE}));
"""
    raw = subprocess.check_output(["node", "-e", script], cwd=ROOT)
    payload = json.loads(raw)
    return payload["data"], payload["guides"], payload["routes"], payload["lore"]



def build_compendium():
    data, guides, routes, lore = load_web_data()
    armory = json.load(open(os.path.join(TOOLS, "armory.json"), encoding="utf-8"))

    regions = {r["id"]: r["name"] for r in data["regions"]}
    bosses = []
    for b in data["bosses"]:
        g = guides.get(b["name"], {})
        l = lore.get(b["name"], {})
        prep = g.get("prep", "")
        kill = g.get("kill", "")
        account = (
            f"\n\nA fuller account places {b['name']} in {regions.get(b['region'], b['region'])}, "
            f"at {b['location']}. {routes.get(b['id'], '')} Those who intend to win prepare first: "
            f"{prep[:1].lower() + prep[1:]} In the clash itself, {kill[:1].lower() + kill[1:]}"
        )
        bosses.append({
            "id": b["id"],
            "n": b["n"],
            "name": b["name"],
            "type": b["type"],
            "rank": b["rank"],
            "location": b["location"],
            "region": b["region"],
            "tab": b["tab"],
            "master": b["master"],
            "x": b["x"],
            "y": b["y"],
            "diff": b["diff"],
            "runes": b.get("runes"),
            "tags": b.get("tags") or [],
            "tip": b.get("tip") or {"deals": [], "weak": [], "resist": [], "note": ""},
            "order": b["order"],
            "route": routes.get(b["id"], ""),
            "guide": {"prep": g.get("prep", ""), "kill": g.get("kill", "")},
            "loreDesc": l.get("desc", ""),
            "lore": l.get("lore", "") + account,
        })

    out = {
        "meta": data["meta"],
        "masters": data["masters"],
        "tabs": data["tabs"],
        "regions": data["regions"],
        "bosses": bosses,
        "armory": armory,
    }
    assert len(bosses) == 358, len(bosses)
    known_runes = sum(1 for b in bosses if b["runes"])
    print(f"compendium: {len(bosses)} bosses, {known_runes} with runes, {len(data['tabs'])} tabs")
    json.dump(out, open(os.path.join(ASSETS, "compendium.json"), "w", encoding="utf-8"),
              ensure_ascii=False, separators=(",", ":"))


def build_images():
    boss_out = os.path.join(ASSETS, "bosses")
    map_out = os.path.join(ASSETS, "maps")
    os.makedirs(boss_out, exist_ok=True)
    os.makedirs(map_out, exist_ok=True)
    boss_src = os.path.join(ROOT, "assets", "bosses")
    n = 0
    for fn in sorted(os.listdir(boss_src)):
        if not fn.endswith(".webp"):
            continue
        im = Image.open(os.path.join(boss_src, fn)).convert("RGB")
        im = im.resize((480, 270), Image.LANCZOS)
        im.save(os.path.join(boss_out, fn), "WEBP", quality=66, method=6)
        n += 1
    total_boss = sum(os.path.getsize(os.path.join(boss_out, f)) for f in os.listdir(boss_out))
    print(f"boss images: {n} files, {total_boss/1024/1024:.1f} MB")
    m = 0
    for i in range(1, 16):
        src = os.path.join(ROOT, "assets", "maps", "tabs", f"tab-{i:02d}.webp")
        im = Image.open(src).convert("RGB").resize((1280, 960), Image.LANCZOS)
        im.save(os.path.join(map_out, f"tab-{i:02d}.webp"), "WEBP", quality=74, method=6)
        m += 1
    masters = [
        ("M00", "lands-between.webp"),
        ("M01", "the-underground.webp"),
        ("M10", "realm-of-shadow.webp"),
    ]
    for master_id, src_name in masters:
        src = os.path.join(ROOT, "assets", "maps", src_name)
        im = Image.open(src).convert("RGB")
        im.thumbnail((2400, 2400), Image.LANCZOS)
        im.save(os.path.join(map_out, f"master-{master_id}.webp"), "WEBP", quality=78, method=6)
        m += 1
    total_map = sum(os.path.getsize(os.path.join(map_out, f)) for f in os.listdir(map_out))
    print(f"map images: {m} files, {total_map/1024/1024:.1f} MB")


def build_fonts():
    font_src = os.path.join(TOOLS, "fonts")
    font_out = os.path.join(RES, "font")
    os.makedirs(font_out, exist_ok=True)
    specs = [
        ("Cinzel[wght].ttf", [(400, "cinzel_regular.ttf"), (600, "cinzel_semibold.ttf"), (700, "cinzel_bold.ttf")]),
        ("Jost[wght].ttf", [(400, "jost_regular.ttf"), (500, "jost_medium.ttf"), (600, "jost_semibold.ttf")]),
        ("EBGaramond[wght].ttf", [(400, "ebgaramond_regular.ttf"), (500, "ebgaramond_medium.ttf"), (600, "ebgaramond_semibold.ttf")]),
        ("EBGaramond-Italic[wght].ttf", [(400, "ebgaramond_italic.ttf"), (600, "ebgaramond_italic_semibold.ttf")]),
    ]
    for src_name, instances in specs:
        src = os.path.join(font_src, src_name)
        if not os.path.exists(src):
            print("font source missing, skipping:", src_name)
            continue
        for weight, out_name in instances:
            font = TTFont(src)
            inst = instantiateVariableFont(font, {"wght": weight}, inplace=False)
            inst.save(os.path.join(font_out, out_name))
    for src_name, out_name in [
        ("IMFellEnglish-Regular.ttf", "imfell_regular.ttf"),
        ("IMFellEnglish-Italic.ttf", "imfell_italic.ttf"),
    ]:
        src = os.path.join(font_src, src_name)
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(font_out, out_name))
    print("fonts:", sorted(os.listdir(font_out)))


EXTRA_SPRITE = {
    "i-armory": '<path d="M5 3.6l8.8 8.8M19 3.6l-8.8 8.8M15.4 14L20 18.6M8.6 14L4 18.6M13 14.9l3.6-3.6M11 14.9l-3.6-3.6" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-hunt": '<path d="M12 3.1c1.5 2.3 3.9 3.9 3.9 6.9a3.9 3.9 0 0 1-7.8 0c0-1.2.5-2.2 1.2-3.1.3 1.1.8 1.8 1.5 2.4-.1-2.2.3-4.3 1.2-6.2zM12 13.6V20M8.2 20.2h7.6M12 16.8l-3-2.1M12 16.8l3-2.1" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-hammer": '<path d="M10.1 6.2l3.1-3.1L21 10.8l-3.1 3.1zM13.4 10.6L5 19M14.6 11.8L6.2 20.2M18 7.8l2.6 2.6" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-bow": '<path d="M6.5 3c5.5 3 5.5 15 0 18M6.5 3v18M6.5 12h13M16 8.2l4.5 3.8-4.5 3.8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-staff": '<circle cx="16.2" cy="7.4" r="3.1" fill="none" stroke="currentColor" stroke-width="1.7"/><path d="M13.9 9.7L5.5 19M16.2 2.5v1.2M20.2 4.2l-.9.9M12.2 4.2l.9.9M5.5 19l-1.8.6" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-halberd": '<path d="M12 21V7.7M12 2.6l2.1 2.8-2.1 2.3-2.1-2.3zM14 7.2c2.6-.5 4.3.4 5.1 2-1.5 1.2-3.3 2-5.8 2.2M10 8.3l-2.3 1.7 2.5.8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-flask": '<path d="M9.4 3h5.2M10.6 3v5.3l-3.7 7.5a2.9 2.9 0 0 0 2.6 4.4h5a2.9 2.9 0 0 0 2.6-4.4l-3.7-7.5V3M8.3 14.8h7.4" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-helm": '<path d="M5 14.2a7 7 0 0 1 14 0v3.1c0 1.5-1.1 2.7-2.6 2.7H7.6C6.1 20 5 18.8 5 17.3v-3.1zM5 13.6l7 1.9 7-1.9M12 15.5V20" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-chest": '<path d="M8.4 4L4 7l1.8 4.2 2.2-1V20h8v-9.8l2.2 1L20 7l-4.4-3c-.5 1.7-1.9 2.7-3.6 2.7S8.9 5.7 8.4 4zM12 6.9V20" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-gauntlet": '<path d="M7.5 21v-6.5L6 11.4l1.7-.8 2.1 2V5.2a1.6 1.6 0 0 1 3.2 0v4.2M13 9.4V4.4a1.6 1.6 0 0 1 3.2 0v5M16.2 9.4V5.8a1.6 1.6 0 0 1 3.2 0V14c0 2.2-.9 3.8-2.3 4.9V21zM7.5 16.8h8.9" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
    "i-greaves": '<path d="M7.8 3.5h5.4v7.8l4.2 3.9c1 .9.4 2.6-1 2.6H7.8c-.9 0-1.5-.7-1.5-1.5V9.8l1.5-3.2zM6.3 14.8h10.6M9.8 4.2v6.8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/>',
}


def circle_path(cx, cy, r):
    return (f"M{cx-r:g},{cy:g} a{r:g},{r:g} 0 1,0 {2*r:g},0 "
            f"a{r:g},{r:g} 0 1,0 {-2*r:g},0 Z")


def svg_body_to_paths(body):
    paths = []
    for m in re.finditer(r"<(path|circle)\b([^>]*)/>", body):
        tag, attrs = m.group(1), m.group(2)
        a = dict(re.findall(r'([\w-]+)="([^"]*)"', attrs))
        if tag == "path":
            d = a.get("d", "")
            if not d:
                continue
        else:
            d = circle_path(float(a["cx"]), float(a["cy"]), float(a["r"]))
        fill = a.get("fill", "none" if a.get("stroke") else "currentColor")
        stroke = a.get("stroke")
        out = [f'android:pathData="{saxutils.escape(d)}"']
        if fill == "none":
            out.append('android:fillColor="#00000000"')
        elif fill == "currentColor":
            out.append('android:fillColor="#FFFFFFFF"')
        else:
            out.append(f'android:fillColor="{fill}"')
        if stroke:
            out.append('android:strokeColor="#FFFFFFFF"')
            out.append(f'android:strokeWidth="{a.get("stroke-width", "1.7")}"')
            if a.get("stroke-linecap"):
                out.append(f'android:strokeLineCap="{a["stroke-linecap"]}"')
            if a.get("stroke-linejoin"):
                out.append(f'android:strokeLineJoin="{a["stroke-linejoin"]}"')
        paths.append("    <path\n        " + "\n        ".join(out) + " />")
    return paths


def build_icons():
    html = open(os.path.join(ROOT, "index.html"), encoding="utf-8").read()
    symbols = dict(re.findall(r'<symbol id="(i-[\w-]+)" viewBox="0 0 24 24">(.*?)</symbol>', html, re.S))
    symbols.update(EXTRA_SPRITE)
    out_dir = os.path.join(RES, "drawable")
    os.makedirs(out_dir, exist_ok=True)
    count = 0
    for sid, body in symbols.items():
        paths = svg_body_to_paths(body)
        if not paths:
            continue
        name = "ic_" + re.sub(r"[^a-z0-9]+", "_", sid[2:].lower())
        xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
               '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
               '    android:width="24dp"\n    android:height="24dp"\n'
               '    android:viewportWidth="24"\n    android:viewportHeight="24">\n'
               + "\n".join(paths) + "\n</vector>\n")
        open(os.path.join(out_dir, name + ".xml"), "w", encoding="utf-8").write(xml)
        count += 1
    print("icons:", count)

    write_brand_assets(out_dir)


def write_brand_assets(out_dir):
    """Rune-crown crest and adaptive launcher icon (dark field, gold crown)."""
    ring = "M12,3.4 A9,9 0 1,1 12,21.4 A9,9 0 1,1 12,3.4"
    body = ("M6.9,14.6 L5.2,8.0 L8.8,10.8 L12,4.4 L15.2,10.8 L18.8,8.0 "
            "L17.1,14.6 Z M12,10.0 L13.1,11.9 L12,13.8 L10.9,11.9 Z")
    bar = "M7.4,16.6 L16.6,16.6"
    dot = "M12,18.1 L13.15,19.2 L12,20.3 L10.85,19.2 Z"

    def vector(width, height, viewport, content, extra_ns=""):
        return (
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    {extra_ns}android:width="{width}" android:height="{height}"\n'
            f'    android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">\n'
            + content + '\n</vector>\n'
        )

    def white_crown(indent="    "):
        return (
            f'{indent}<path\n'
            f'{indent}    android:pathData="{ring}"\n'
            f'{indent}    android:fillColor="#00000000"\n'
            f'{indent}    android:strokeColor="#FFFFFFFF"\n'
            f'{indent}    android:strokeWidth="1.15"\n'
            f'{indent}    android:strokeLineCap="round" />\n'
            f'{indent}<path\n'
            f'{indent}    android:pathData="{body}"\n'
            f'{indent}    android:fillColor="#FFFFFFFF"\n'
            f'{indent}    android:fillType="evenOdd"\n'
            f'{indent}    android:strokeColor="#FFFFFFFF"\n'
            f'{indent}    android:strokeWidth="0.9"\n'
            f'{indent}    android:strokeLineJoin="round" />\n'
            f'{indent}<path\n'
            f'{indent}    android:pathData="{bar}"\n'
            f'{indent}    android:fillColor="#00000000"\n'
            f'{indent}    android:strokeColor="#FFFFFFFF"\n'
            f'{indent}    android:strokeWidth="1.5"\n'
            f'{indent}    android:strokeLineCap="round" />\n'
            f'{indent}<path\n'
            f'{indent}    android:pathData="{dot}"\n'
            f'{indent}    android:fillColor="#FFFFFFFF" />'
        )

    open(os.path.join(out_dir, "ic_brand.xml"), "w", encoding="utf-8").write(
        vector("24dp", "24dp", "24", white_crown("    "))
    )

    fg_group = (
        '    <group android:translateX="23.4" android:translateY="23.4" '
        'android:scaleX="2.55" android:scaleY="2.55">\n'
        '        <path\n'
        f'            android:pathData="{ring}"\n'
        '            android:fillColor="#00000000"\n'
        '            android:strokeColor="#FFC9A45C"\n'
        '            android:strokeWidth="1.15"\n'
        '            android:strokeLineCap="round" />\n'
        '        <path\n'
        f'            android:pathData="{body}"\n'
        '            android:fillType="evenOdd"\n'
        '            android:strokeColor="#FFE8CC8A"\n'
        '            android:strokeWidth="0.9"\n'
        '            android:strokeLineJoin="round">\n'
        '            <aapt:attr name="android:fillColor">\n'
        '                <gradient\n'
        '                    android:startX="12"\n'
        '                    android:startY="4.4"\n'
        '                    android:endX="12"\n'
        '                    android:endY="14.6"\n'
        '                    android:type="linear">\n'
        '                    <item android:offset="0" android:color="#FFF8E7BD" />\n'
        '                    <item android:offset="0.55" android:color="#FFE2C27A" />\n'
        '                    <item android:offset="1" android:color="#FFC9A45C" />\n'
        '                </gradient>\n'
        '            </aapt:attr>\n'
        '        </path>\n'
        '        <path\n'
        f'            android:pathData="{bar}"\n'
        '            android:fillColor="#00000000"\n'
        '            android:strokeColor="#FFD8B46B"\n'
        '            android:strokeWidth="1.5"\n'
        '            android:strokeLineCap="round" />\n'
        '        <path\n'
        f'            android:pathData="{dot}"\n'
        '            android:fillColor="#FFF3DC9B" />\n'
        '    </group>'
    )
    open(os.path.join(out_dir, "ic_launcher_foreground.xml"), "w", encoding="utf-8").write(
        vector(
            "108dp", "108dp", "108", fg_group,
            extra_ns='xmlns:aapt="http://schemas.android.com/aapt"\n    '
        )
    )
    mono_group = (
        '    <group android:translateX="23.4" android:translateY="23.4" '
        'android:scaleX="2.55" android:scaleY="2.55">\n'
        + white_crown("        ") + '\n    </group>'
    )
    open(os.path.join(out_dir, "ic_launcher_monochrome.xml"), "w", encoding="utf-8").write(
        vector("108dp", "108dp", "108", mono_group)
    )
    bg = (
        '    <path android:pathData="M0,0 H108 V108 H0 Z" android:fillColor="#15110D" />\n'
        '    <path android:pathData="M54,10 A44,44 0 1,1 54,98 A44,44 0 1,1 54,10"\n'
        '        android:fillColor="#00000000" android:strokeColor="#1AC9A45C" android:strokeWidth="1" />\n'
        '    <path android:pathData="M54,20 A34,34 0 1,1 54,88 A34,34 0 1,1 54,20"\n'
        '        android:fillColor="#00000000" android:strokeColor="#12C9A45C" android:strokeWidth="1" />\n'
        '    <path android:pathData="M54,30 A24,24 0 1,1 54,78 A24,24 0 1,1 54,30"\n'
        '        android:fillColor="#00000000" android:strokeColor="#0DC9A45C" android:strokeWidth="1" />'
    )
    open(os.path.join(out_dir, "ic_launcher_background.xml"), "w", encoding="utf-8").write(
        vector("108dp", "108dp", "108", bg)
    )
    mipmap_dir = os.path.join(RES, "mipmap-anydpi-v26")
    os.makedirs(mipmap_dir, exist_ok=True)
    adaptive = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        '</adaptive-icon>\n'
    )
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        open(os.path.join(mipmap_dir, name), "w", encoding="utf-8").write(adaptive)

if __name__ == "__main__":
    build_compendium()
    build_images()
    build_fonts()
    build_icons()
    size = os.path.getsize(os.path.join(ASSETS, "compendium.json"))
    print(f"compendium.json: {size/1024:.0f} KB")
