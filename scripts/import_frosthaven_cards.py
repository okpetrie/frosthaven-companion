#!/usr/bin/env python3
"""
Imports and compresses Frosthaven Outpost Building cards, Item cards, Battle Goal cards,
Attack Modifier cards, Event Deck backs, and UI action/building icons into
app/src/main/assets/frosthaven/images/ as lightweight mobile WebP/PNG assets.
"""

import json
import re
import shutil
import subprocess
from pathlib import Path
from PIL import Image

WH = Path("/tmp/worldhaven-img/images")
GHS = Path("/tmp/ghs-img2/src/assets/images")
ASSETS = Path("/home/antigravity/frosthaven-companion/app/src/main/assets/frosthaven")
OUT = ASSETS / "images"

for sub in ["buildings", "items", "battle_goals", "attack_modifiers", "event_backs", "ui_icons"]:
    (OUT / sub).mkdir(parents=True, exist_ok=True)


def save_webp(src: Path, dst: Path, max_width: int = 320, quality: int = 76) -> bool:
    if not src.exists():
        return False
    with Image.open(src) as img:
        img = img.convert("RGBA")
        if img.width > max_width:
            ratio = max_width / float(img.width)
            new_h = max(1, int(img.height * ratio))
            img = img.resize((max_width, new_h), Image.Resampling.LANCZOS)
        img.save(dst, format="WEBP", quality=quality, method=6)
    return True


def slugify(s: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")


# 1. Frosthaven Outpost Building Cards (front Level 1 + wrecked back if available)
buildings = json.loads((ASSETS / "buildings.json").read_text(encoding="utf-8"))
b_dir = WH / "outpost-building-cards/frosthaven"
b_files = sorted(b_dir.glob("*.png")) if b_dir.exists() else []
b_matched = 0
for b in buildings:
    bid = str(b["id"]).zfill(2)
    slug = b["slug"]
    # Find level-1 front card matching fh-{bid}-...-level-1.png or slug
    front = None
    for f in b_files:
        fn = f.name.lower()
        if fn.endswith("-back.png"):
            continue
        if (fn.startswith(f"fh-{bid}-") or f"-{slug}-" in fn) and ("level-1" in fn or "level-0" in fn):
            front = f
            break
    if front is None:
        for f in b_files:
            fn = f.name.lower()
            if not fn.endswith("-back.png") and (fn.startswith(f"fh-{bid}-") or slug in fn):
                front = f
                break
    if front and save_webp(front, OUT / f"buildings/{slug}.webp", max_width=360, quality=78):
        b_matched += 1
# Fallback building card from GHS garden/unavailable
if (GHS / "fh/buildings/unavailable.webp").exists():
    shutil.copy2(GHS / "fh/buildings/unavailable.webp", OUT / "buildings/_fallback.webp")
print(f"Buildings: {b_matched}/{len(buildings)} cards imported")

# 2. All 264 Frosthaven Item Cards
items = json.loads((ASSETS / "items.json").read_text(encoding="utf-8"))
item_dir = WH / "items/frosthaven"
item_map = {}
if item_dir.exists():
    for f in item_dir.rglob("*.png"):
        fn = f.name.lower()
        if fn.endswith("-back.png") or "back" in fn:
            continue
        m = re.match(r"^fh-(\d+)-", fn)
        if m:
            item_map[int(m.group(1))] = f
it_matched = 0
for it in items:
    iid = int(it["id"])
    src = item_map.get(iid)
    if src and save_webp(src, OUT / f"items/{iid}.webp", max_width=280, quality=76):
        it_matched += 1
if (GHS / "fh/items/item-back-fh.webp").exists():
    shutil.copy2(GHS / "fh/items/item-back-fh.webp", OUT / "items/_back.webp")
print(f"Items: {it_matched}/{len(items)} cards imported")

# 3. All 60 Frosthaven Battle Goal Cards
goals = json.loads((ASSETS / "battle_goals.json").read_text(encoding="utf-8"))
bg_dir = WH / "battle-goals/frosthaven"
bg_files = {slugify(f.stem.removeprefix("fh-")): f for f in bg_dir.glob("*.png")} if bg_dir.exists() else {}
bg_matched = 0
for g in goals:
    gid = str(g["id"])
    key = slugify(g["name"])
    src = bg_files.get(key)
    if src and save_webp(src, OUT / f"battle_goals/{gid}.webp", max_width=300, quality=78):
        bg_matched += 1
if (bg_dir / "fh-battle-goals-back.png").exists():
    save_webp(bg_dir / "fh-battle-goals-back.png", OUT / "battle_goals/back.webp", max_width=300, quality=78)
elif (GHS / "fh/battlegoals/battle-goal-back-fh.webp").exists():
    shutil.copy2(GHS / "fh/battlegoals/battle-goal-back-fh.webp", OUT / "battle_goals/back.webp")
print(f"Battle Goals: {bg_matched}/{len(goals)} cards imported")

# 4. Attack Modifier Card Art (from GHS WebP cards)
am_src = GHS / "attackmodifier"
am_map = {
    "plus0": "plus0.webp",
    "plus1": "plus1.webp",
    "plus2": "plus2.webp",
    "plus3": "plus3.webp",
    "minus1": "minus1.webp",
    "minus2": "minus2.webp",
    "times2": "double.webp",
    "null": "null.webp",
    "bless": "bless.webp",
    "curse": "curse.webp",
    "back": "am-back.webp",
    "front": "am-front.webp",
}
am_count = 0
for key, fn in am_map.items():
    if (am_src / fn).exists():
        shutil.copy2(am_src / fn, OUT / f"attack_modifiers/{key}.webp")
        am_count += 1
print(f"Attack Modifiers: {am_count}/{len(am_map)} cards imported")

# 5. Spoiler-Safe Frosthaven Event Deck Backs
ev_src = GHS / "eventcards"
ev_map = {
    "summerRoad": "summer-road-back.webp",
    "winterRoad": "winter-road-back.webp",
    "summerOutpost": "summer-outpost-back.webp",
    "winterOutpost": "winter-outpost-back.webp",
    "boat": "boat-back.webp",
}
ev_count = 0
for key, fn in ev_map.items():
    if (ev_src / fn).exists():
        shutil.copy2(ev_src / fn, OUT / f"event_backs/{key}.webp")
        ev_count += 1
print(f"Event Deck Backs: {ev_count}/{len(ev_map)} imported")

# 6. Action & Building UI Icons (SVGs -> crisp 96px PNGs)
ui_svg_map = {
    "attack": GHS / "fh/action/attack.svg",
    "move": GHS / "fh/action/move.svg",
    "range": GHS / "fh/action/range.svg",
    "shield": GHS / "fh/action/shield.svg",
    "retaliate": GHS / "fh/action/retaliate.svg",
    "heal": GHS / "fh/action/heal.svg",
    "hp": GHS / "fh/action/hp.svg",
    "prosperity": GHS / "fh/buildings/prosperity.svg",
    "wrecked": GHS / "fh/buildings/wrecked.svg",
    "repair": GHS / "fh/buildings/repair.svg",
    "build": GHS / "fh/buildings/build.svg",
    "upgrade": GHS / "fh/buildings/upgrade.svg",
}
ui_count = 0
for name, svg_path in ui_svg_map.items():
    if svg_path.exists():
        subprocess.run(
            ["rsvg-convert", "-w", "96", "-h", "96", "--keep-aspect-ratio", "-o", str(OUT / f"ui_icons/{name}.png"), str(svg_path)],
            check=True,
        )
        ui_count += 1
print(f"UI Action & Building Icons: {ui_count}/{len(ui_svg_map)} rasterized")
