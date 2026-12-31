#!/usr/bin/env python3
"""Download the bundled armory item thumbnails and draw fallback glyphs.

Source of the thumbnails: elden-ring-compass (MIT), path
packages/data/images/icons/items-thumb/{iconId}.webp.

Usage: python3 android/tools/fetch_armory_icons.py
"""
import concurrent.futures
import json
import os
import sys
import urllib.request

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TOOLS = os.path.join(ROOT, "android", "tools")
OUT = os.path.join(ROOT, "android", "app", "src", "main", "assets", "items")
MAP = os.path.join(TOOLS, "armory_icon_sources.json")
BASE = "https://raw.githubusercontent.com/EthanShoeDev/elden-ring-compass/main/packages/data/images/icons/items-thumb/"

FALLBACK_KINDS = [
    "weapons", "shields", "armors", "talismans", "ashes",
    "spells", "goods", "spirits", "runes", "classes",
]


def draw_fallback(kind, path):
    img = Image.new("RGBA", (80, 80), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    gold, hi, dim = (201, 164, 92, 255), (243, 220, 155, 255), (124, 94, 44, 255)
    d.ellipse((6, 6, 74, 74), outline=dim, width=1)
    d.ellipse((12, 12, 68, 68), outline=(58, 47, 29, 255), width=1)
    if kind in ("weapons", "ashes"):
        # crossed blades / skill burst
        d.line((40, 54, 40, 18), fill=hi, width=4)
        d.line((33, 25, 40, 15), fill=hi, width=3)
        d.line((47, 25, 40, 15), fill=hi, width=3)
        d.line((30, 56, 50, 56), fill=gold, width=4)
        if kind == "ashes":
            for dx, dy in ((-14, -8), (14, -8), (-10, 12), (10, 12)):
                d.ellipse((40 + dx - 2, 40 + dy - 2, 40 + dx + 2, 40 + dy + 2), fill=hi)
    elif kind == "shields":
        d.polygon([(40, 14), (60, 22), (57, 48), (40, 66), (23, 48), (20, 22)], outline=hi, width=3)
        d.line((40, 22, 40, 58), fill=gold, width=2)
    elif kind in ("armors", "classes"):
        d.arc((24, 20, 56, 50), 180, 360, fill=hi, width=4)
        d.line((24, 35, 24, 56), fill=hi, width=4)
        d.line((56, 35, 56, 56), fill=hi, width=4)
        d.line((24, 56, 56, 56), fill=gold, width=3)
        if kind == "classes":
            d.polygon([(40, 12), (46, 22), (34, 22)], fill=hi)
    elif kind == "talismans":
        d.ellipse((22, 22, 58, 58), outline=hi, width=4)
        d.ellipse((35, 35, 45, 45), outline=gold, width=2)
    elif kind == "spells":
        d.ellipse((24, 24, 56, 56), outline=hi, width=3)
        d.arc((28, 28, 52, 52), 40, 300, fill=gold, width=3)
        d.ellipse((37, 37, 43, 43), fill=hi)
    elif kind == "goods":
        d.rounded_rectangle((28, 24, 52, 62), radius=8, outline=hi, width=3)
        d.line((34, 24, 36, 15), fill=gold, width=3)
        d.line((46, 24, 44, 15), fill=gold, width=3)
        d.line((80 - 44, 15, 80 - 36, 15), fill=gold, width=3)
    elif kind == "spirits":
        d.arc((20, 20, 60, 60), 200, 520, fill=hi, width=3)
        d.ellipse((34, 32, 46, 46), outline=gold, width=2)
        d.line((26, 58, 54, 58), fill=gold, width=2)
    else:
        d.ellipse((22, 22, 58, 58), outline=hi, width=3)
        d.line((40, 16, 40, 64), fill=gold, width=2)
        d.line((18, 40, 62, 40), fill=gold, width=2)
    img.save(path, "WEBP", quality=88, method=6)


def fetch_one(icon_id):
    dest = os.path.join(OUT, f"{icon_id}.webp")
    if os.path.exists(dest) and os.path.getsize(dest) > 0:
        return 0, 0
    last = None
    for _ in range(3):
        try:
            with urllib.request.urlopen(BASE + f"{icon_id}.webp", timeout=30) as resp:
                data = resp.read()
            if not data or not data.startswith(b"RIFF"):
                raise ValueError("not webp")
            with open(dest, "wb") as f:
                f.write(data)
            return 1, len(data)
        except Exception as e:  # noqa: BLE001
            last = e
    raise RuntimeError(f"{icon_id}: {last}")


def main():
    os.makedirs(OUT, exist_ok=True)
    mapping = json.load(open(MAP, encoding="utf-8"))
    ids = sorted(k for k, v in mapping.items() if v is not None)
    done, total = 0, 0
    failed = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:
        futures = {pool.submit(fetch_one, i): i for i in ids}
        for n, fut in enumerate(concurrent.futures.as_completed(futures), 1):
            try:
                c, b = fut.result()
                done += c
                total += b
            except Exception as e:  # noqa: BLE001
                failed.append(str(e))
            if n % 300 == 0:
                print(f"{n}/{len(ids)}")
    for kind in FALLBACK_KINDS:
        draw_fallback(kind, os.path.join(OUT, f"fallback_{kind}.webp"))
    files = os.listdir(OUT)
    size = sum(os.path.getsize(os.path.join(OUT, f)) for f in files)
    print(f"downloaded {done} new, {total/1024/1024:.2f} MB this run; {len(files)} files, {size/1024/1024:.2f} MB total")
    if failed:
        print("FAILED:", len(failed), failed[:10])
        sys.exit(1)


if __name__ == "__main__":
    main()
