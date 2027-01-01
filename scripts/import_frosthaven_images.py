#!/usr/bin/env python3
"""
Copies Frosthaven-specific Creator Pack / Worldhaven SVG & WebP visuals
into app/src/main/assets/frosthaven/images/ with normalized filenames.
"""

import json
import os
import re
import shutil
from pathlib import Path

SRC = Path("/tmp/ghs-img/src/assets/images")
ASSETS_DATA = Path("/home/antigravity/frosthaven-companion/app/src/main/assets/frosthaven")
OUT = ASSETS_DATA / "images"

for sub in ["classes", "class_portraits", "monsters", "conditions", "elements", "loot_icons", "loot_cards", "actions", "slots"]:
    (OUT / sub).mkdir(parents=True, exist_ok=True)

def copy_if(src: Path, dst: Path) -> bool:
    if src.exists():
        shutil.copy2(src, dst)
        return True
    return False

# 1. Official Frosthaven Logo
copy_if(SRC / "logos/fh.webp", OUT / "logo_fh.webp")

# 2. All 17 Frosthaven Character Class Symbols & Portraits
characters = json.loads((ASSETS_DATA / "characters.json").read_text(encoding="utf-8"))
cls_icons = 0
cls_portraits = 0
for c in characters:
    cid = c["id"]
    if copy_if(SRC / f"character/icons/fh-{cid}.svg", OUT / f"classes/{cid}.svg"):
        cls_icons += 1
    if copy_if(SRC / f"character/thumbnail/fh-{cid}.webp", OUT / f"class_portraits/{cid}.webp"):
        cls_portraits += 1
print(f"Classes: {cls_icons} icons, {cls_portraits} portraits")

# 3. Frosthaven Monster Portraits
monsters = json.loads((ASSETS_DATA / "monsters.json").read_text(encoding="utf-8"))
mthumb_dir = SRC / "monster/thumbnail"
mthumbs = {f.name: f for f in mthumb_dir.iterdir() if f.is_file()}
mon_matched = 0
for m in monsters:
    mid = m["id"]
    did = m["deckId"]
    base_mid = re.sub(r"-scenario-\d+.*$", "", mid)
    candidates = [
        f"fh-{mid}.webp",
        f"gh-{mid}.webp",
        f"fh-{base_mid}.webp",
        f"gh-{base_mid}.webp",
        f"fh-{did}.webp",
        f"gh-{did}.webp",
        f"{mid}.webp",
    ]
    found = next((mthumbs[c] for c in candidates if c in mthumbs), None)
    if found:
        shutil.copy2(found, OUT / f"monsters/{mid}.webp")
        mon_matched += 1
copy_if(SRC / "monster/enemy.webp", OUT / "monsters/_fallback.webp")
print(f"Monsters: {mon_matched}/{len(monsters)} portraits matched")

# 4. All 15 Frosthaven Conditions
conditions = [
    "stun", "immobilize", "disarm", "wound", "muddle", "poison", "invisible",
    "strengthen", "regenerate", "ward", "brittle", "bane", "impair", "curse", "bless",
]
cond_count = 0
for cond in conditions:
    if copy_if(SRC / f"fh/condition/{cond}.svg", OUT / f"conditions/{cond}.svg") or \
       copy_if(SRC / f"condition/{cond}.svg", OUT / f"conditions/{cond}.svg"):
        cond_count += 1
print(f"Conditions: {cond_count}/15 icons")

# 5. All 6 Frosthaven Elements
el_count = 0
for el in ["fire", "ice", "air", "earth", "light", "dark"]:
    if copy_if(SRC / f"fh/element/{el}.svg", OUT / f"elements/{el}.svg") or \
       copy_if(SRC / f"element/{el}.svg", OUT / f"elements/{el}.svg"):
        el_count += 1
print(f"Elements: {el_count}/6 icons")

# 6. Loot & Outpost Resource Icons + Loot Card Artwork
loot_kinds = [
    "money", "lumber", "metal", "hide", "arrowvine", "axenut",
    "corpsecap", "flamefruit", "rockroot", "snowthistle", "random_item",
]
li_count = 0
lc_count = 0
for kind in loot_kinds:
    if copy_if(SRC / f"fh/loot/{kind}.svg", OUT / f"loot_icons/{kind}.svg"):
        li_count += 1
    card_src = SRC / f"fh/loot/loot-{'money1' if kind == 'money' else kind}.webp"
    if copy_if(card_src, OUT / f"loot_cards/{kind}.webp"):
        lc_count += 1
copy_if(SRC / "fh/loot/loot-back.webp", OUT / "loot_cards/back.webp")
print(f"Loot: {li_count} icons, {lc_count} card artworks")

# 7. Core Action Icons
act_count = 0
for act in ["attack", "move", "range", "shield", "retaliate", "heal", "pierce", "loot", "fly", "jump", "teleport"]:
    if copy_if(SRC / f"fh/action/{act}.svg", OUT / f"actions/{act}.svg") or \
       copy_if(SRC / f"action/{act}.svg", OUT / f"actions/{act}.svg"):
        act_count += 1
print(f"Actions: {act_count} icons")

# 8. Item Slot Icons
slot_count = 0
for sl in ["head", "body", "legs", "onehand", "twohand", "small"]:
    if copy_if(SRC / f"items/slots/{sl}.svg", OUT / f"slots/{sl}.svg"):
        slot_count += 1
print(f"Item slots: {slot_count} icons")
