#!/usr/bin/env python3
"""
Extracts official Frosthaven terrain token icons, per-scenario map tiles,
terrain/overlay pieces with counts, and compressed WebP board placement maps
from the Frosthaven Scenario Books (Campaign #0-#137 + Solo S20-S36) and
Gloomhaven Secretariat room metadata, enriching scenarios.json.
"""

import concurrent.futures
import glob
import json
import os
import re
import subprocess
import tempfile
from pathlib import Path
from PIL import Image

REPO_ROOT = Path("/home/antigravity/frosthaven-companion")
ASSETS_DIR = REPO_ROOT / "app/src/main/assets/frosthaven"
SCENARIOS_JSON = ASSETS_DIR / "scenarios.json"
TERRAIN_OUT_DIR = ASSETS_DIR / "images/terrain"
MAPS_OUT_DIR = ASSETS_DIR / "images/scenario_maps"

WORLDHAVEN_DIR = Path("/tmp/worldhaven-maps")
BOOKS_DIR = WORLDHAVEN_DIR / "images/books/frosthaven"
TOKENS_DIR = WORLDHAVEN_DIR / "images/tokens/frosthaven/terrain"
GHS_SCENARIOS_DIR = Path("/tmp/ghs-rooms/data/fh/scenarios")

# Canonical terrain piece dictionary:
# (pdf_match_label_lower -> (display_name, icon_key))
# Matched longest-first against the end of Scenario Key label blocks.
TERRAIN_CATALOG = {
    "large dungeon corridor": ("Large Dungeon Corridor", "dungeon-corridor-large"),
    "large metal corridor": ("Large Metal Corridor", "metal-corridor-large"),
    "large snow corridor": ("Large Snow Corridor", "snow-corridor-large"),
    "large cave corridor": ("Large Cave Corridor", "cave-corridor-large"),
    "large water corridor": ("Large Water Corridor", "water-large"),
    "large ice corridor": ("Large Ice Corridor", "ice-corridor-large"),
    "large ice crystal": ("Large Ice Crystal", "ice-crystal"),
    "large snow rock": ("Large Snow Rock", "snow-rock-large"),
    "large cave rock": ("Large Cave Rock", "cave-rock"),
    "large debris": ("Large Debris", "debris-large"),
    "large water": ("Large Water", "water-large"),
    "large ice": ("Large Ice", "ice-corridor-large"),
    "huge water": ("Huge Water", "water-huge"),
    "dungeon corridor": ("Dungeon Corridor", "dungeon-corridor-small"),
    "metal corridor": ("Metal Corridor", "metal-corridor-small"),
    "snow corridor": ("Snow Corridor", "snow-corridor-small"),
    "cave corridor": ("Cave Corridor", "cave-corridor-small"),
    "water corridor": ("Water Corridor", "water-small"),
    "ice corridor": ("Ice Corridor", "ice-corridor-small"),
    "dungeon door": ("Dungeon Door", "dungeon-door-closed"),
    "metal door": ("Metal Door", "metal-door-closed"),
    "snow door": ("Snow Door", "snow-door"),
    "cave door": ("Cave Door", "cave-door"),
    "control console": ("Control Console", "control-console"),
    "pressure plate": ("Pressure Plate", "pressure-plate"),
    "power conduit": ("Power Conduit", "power-conduit"),
    "metal cabinet": ("Metal Cabinet", "metal-cabinet"),
    "supply shelf": ("Supply Shelf", "supply-shelf"),
    "glowing orb": ("Glowing Orb", "glowing-orb"),
    "ice crystal": ("Ice Crystal", "ice-crystal"),
    "ice pillar": ("Ice Pillar", "ice-pillar"),
    "ice spikes": ("Ice Spikes", "ice-spikes"),
    "ice block": ("Ice Block", "ice-pillar"),
    "ice core": ("Ice Core", "ice-crystal"),
    "snow rock": ("Snow Rock", "snow-rock-small"),
    "cave rock": ("Cave Rock", "cave-rock"),
    "small tree": ("Small Tree", "tree"),
    "snow drift": ("Snowdrift", "snowdrift"),
    "snowdrift": ("Snowdrift", "snowdrift"),
    "sarcophagus": ("Sarcophagus", "sarcophagus-closed"),
    "stalagmites": ("Stalagmites", "stalagmites"),
    "bookshelf": ("Bookshelf", "bookshelf"),
    "barricade": ("Barricade", "barricade"),
    "treasure": ("Treasure Chest", "treasure-chest"),
    "spike pit trap": ("Spike Pit Trap", "spike-pit-trap"),
    "poison trap": ("Poison Trap", "poison-trap"),
    "damage trap": ("Damage Trap", "spike-pit-trap"),
    "bear trap": ("Bear Trap", "bear-trap"),
    "and trap": ("Status Trap", "poison-trap"),
    "trap": ("Trap", "bear-trap"),
    "dark pit": ("Dark Pit", "rubble"),
    "dark fog": ("Dark Fog", "snowdrift"),
    "cave wall": ("Cave Wall", "cave-rock"),
    "shadow wall": ("Shadow Wall", "barricade"),
    "portal": ("Portal", "glowing-orb"),
    "rubble": ("Rubble", "rubble"),
    "debris": ("Debris", "debris-small"),
    "barrel": ("Barrel", "barrels"),
    "barrels": ("Barrel", "barrels"),
    "stairs": ("Stairs", "stairs"),
    "altar": ("Altar", "altar"),
    "alter": ("Altar", "altar"),
    "crate": ("Crate", "crate"),
    "water": ("Water", "water-small"),
    "tree": ("Tree", "tree"),
    "lava": ("Lava", "lava"),
    "mast": ("Mast", "mast"),
    "nest": ("Nest", "nest"),
    "log": ("Log", "log"),
    "ice": ("Ice", "ice-corridor-small"),
}

SORTED_TERRAIN_KEYS = sorted(TERRAIN_CATALOG.keys(), key=len, reverse=True)


def export_terrain_icons():
    """Convert all official terrain token PNGs to compact 96px WebPs."""
    TERRAIN_OUT_DIR.mkdir(parents=True, exist_ok=True)
    pngs = sorted(TOKENS_DIR.glob("fh-*.png"))
    count = 0
    for png in pngs:
        key = png.stem.removeprefix("fh-")
        out_path = TERRAIN_OUT_DIR / f"{key}.webp"
        with Image.open(png) as img:
            img = img.convert("RGBA")
            bbox = img.getbbox()
            if bbox:
                img = img.crop(bbox)
            img.thumbnail((96, 96), Image.Resampling.LANCZOS)
            img.save(out_path, "WEBP", quality=85, method=6)
            count += 1
    total_kb = sum(p.stat().st_size for p in TERRAIN_OUT_DIR.glob("*.webp")) / 1024
    print(f"Exported {count} terrain token icons ({total_kb:.1f} KB total)")
    return count


def load_ghs_room_tiles():
    """Load map tile refs from Gloomhaven Secretariat scenario JSONs."""
    tiles_by_index = {}
    for path in sorted(GHS_SCENARIOS_DIR.glob("*.json")):
        with open(path) as f:
            d = json.load(f)
        refs = []
        for r in d.get("rooms", []):
            if isinstance(r, dict) and r.get("ref"):
                m = re.fullmatch(r"(\d{1,2})-([A-Za-z])", r["ref"].strip())
                if m:
                    refs.append(f"{int(m.group(1)):02d}-{m.group(2).upper()}")
        if not refs:
            continue
        idx = str(d.get("index", "")).strip()
        if path.name.startswith("solo"):
            m = re.match(r"solo(\d+)", path.name)
            if m:
                idx = f"S{m.group(1)}"
        if idx:
            tiles_by_index[idx] = refs
    return tiles_by_index


def normalize_tile_code(code: str) -> str:
    m = re.fullmatch(r"(\d{1,2})-([A-Za-z])", code.strip())
    if not m:
        return code.strip().upper()
    return f"{int(m.group(1)):02d}-{m.group(2).upper()}"


def extract_tiles_from_text(text: str) -> list[str]:
    """Extract Frosthaven map tile codes like 09-A, 13-C, 4-A -> 04-A."""
    # Map tiles in Frosthaven are 01..17 followed by -A..-L
    found = []
    seen = set()
    for m in re.finditer(r"\b(0?[1-9]|1[0-7])-([A-L])\b", text):
        code = f"{int(m.group(1)):02d}-{m.group(2)}"
        if code not in seen:
            seen.add(code)
            found.append(code)
    return found


def parse_terrain_from_key_text(text: str) -> list[dict]:
    """Parse terrain/overlay pieces and counts from all Scenario Key sections."""
    pieces_order = []
    pieces_map = {}  # display_name -> (count, icon_key)

    if "Scenario Key" not in text:
        return []

    for part in text.split("Scenario Key")[1:]:
        part = re.split(r"(?m)2023 CEPHALOFAIR|^\d+\s*•", part)[0]
        blocks = [re.sub(r"\s+", " ", b.strip()) for b in re.split(r"\n\s*\n", part) if b.strip()]
        for k in range(len(blocks) - 1):
            if not re.fullmatch(r"\d{1,2}", blocks[k + 1]):
                continue
            count = int(blocks[k + 1])
            if count <= 0 or count > 30:
                continue
            raw_label = blocks[k].strip()
            # Filter out long story paragraphs
            if len(raw_label) > 85:
                continue
            low = raw_label.lower()
            matched_key = None
            for tkey in SORTED_TERRAIN_KEYS:
                # Match exact or as clean word-boundary suffix (handles preceding monster names on same block)
                if low == tkey or re.search(rf"(?:^|\s){re.escape(tkey)}$", low):
                    matched_key = tkey
                    break
            if matched_key:
                disp_name, icon_key = TERRAIN_CATALOG[matched_key]
                if disp_name not in pieces_map:
                    pieces_order.append(disp_name)
                    pieces_map[disp_name] = [count, icon_key]
                else:
                    # Take max if repeated across split pages, don't double count identical key
                    pieces_map[disp_name][0] = max(pieces_map[disp_name][0], count)

    return [
        {"name": name, "count": pieces_map[name][0], "iconKey": pieces_map[name][1]}
        for name in pieces_order
    ]


def index_campaign_books():
    """Index all campaign scenario book pages by scenario number."""
    def sort_key(p):
        m = re.search(r"book-(\d+)-", str(p))
        return int(m.group(1)) if m else 999

    pdfs = sorted(BOOKS_DIR.glob("fh-scenario-book-*.pdf"), key=sort_key)
    by_num = {}  # "1" -> list of dicts {pdf, pno, is_cont, has_ml, has_sk, text, tiles}

    for pdf in pdfs:
        out = subprocess.check_output(["pdftotext", str(pdf), "-"], text=True, stderr=subprocess.DEVNULL)
        for pno, page_text in enumerate(out.split("\f"), 1):
            if not page_text.strip():
                continue
            headers = list(re.finditer(r"(?m)^(\d+)(?:\s+CONT\.)?\s*•\s*(.+)$", page_text))
            for idx_h, m in enumerate(headers):
                num = m.group(1)
                is_cont = "CONT." in m.group(0)
                end = headers[idx_h + 1].start() if idx_h + 1 < len(headers) else len(page_text)
                sl = page_text[m.start():end]
                tiles = extract_tiles_from_text(sl)
                by_num.setdefault(num, []).append({
                    "pdf": pdf,
                    "pno": pno,
                    "is_cont": is_cont,
                    "has_ml": "Map Layout" in sl,
                    "has_sk": "Scenario Key" in sl,
                    "text": sl,
                    "tiles": tiles,
                })
    return by_num


def index_solo_book(solo_scenarios):
    """Index solo scenario book pages by scenario index (S20..S36)."""
    solo_pdf = BOOKS_DIR / "fh-solo-scenario-book.pdf"
    out = subprocess.check_output(["pdftotext", str(solo_pdf), "-"], text=True, stderr=subprocess.DEVNULL)
    pages = [(pno, t) for pno, t in enumerate(out.split("\f"), 1) if t.strip()]

    by_idx = {}
    for s in solo_scenarios:
        idx = s["index"]
        name = s["name"]
        entries = []
        for pno, text in pages:
            # Check if scenario title appears as main heading (not only in TOC p.1)
            if pno == 1:
                continue
            if name.lower() in text.lower():
                is_cont = bool(re.search(rf"CONT\.\s*•\s*{re.escape(name)}", text, re.IGNORECASE))
                # For shared pages (e.g. p.21 has CONT. Boiler Room AND Wet Work), slice appropriately
                sl = text
                if not is_cont:
                    pos = text.lower().find(name.lower())
                    if pos > 0:
                        sl = text[pos:]
                else:
                    # Stop if another solo scenario title starts below
                    pos = text.lower().find(name.lower())
                    sl = text[max(0, pos - 10):]
                entries.append({
                    "pdf": solo_pdf,
                    "pno": pno,
                    "is_cont": is_cont,
                    "has_ml": "Map Layout" in sl,
                    "has_sk": "Scenario Key" in sl,
                    "text": sl,
                    "tiles": extract_tiles_from_text(sl),
                })
        by_idx[idx] = entries
    return by_idx


def render_page_to_webp(args):
    """Render a single (pdf_path, page_num) to compressed 720px WebP."""
    pdf_path, pno, out_path = args
    with tempfile.TemporaryDirectory() as td:
        prefix = os.path.join(td, "page")
        subprocess.run(
            ["pdftoppm", "-png", "-r", "110", "-f", str(pno), "-l", str(pno), str(pdf_path), prefix],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        pngs = glob.glob(f"{prefix}*.png")
        if not pngs:
            raise RuntimeError(f"Failed to render {pdf_path} p.{pno}")
        with Image.open(pngs[0]) as img:
            img = img.convert("RGB")
            target_w = 720
            if img.width > target_w:
                target_h = int(img.height * (target_w / img.width))
                img = img.resize((target_w, target_h), Image.Resampling.LANCZOS)
            img.save(out_path, "WEBP", quality=64, method=6)
    return out_path.name, out_path.stat().st_size


def main():
    export_terrain_icons()
    MAPS_OUT_DIR.mkdir(parents=True, exist_ok=True)
    # Clean any stale webps
    for old in MAPS_OUT_DIR.glob("*.webp"):
        old.unlink()

    with open(SCENARIOS_JSON) as f:
        scenarios = json.load(f)

    ghs_tiles = load_ghs_room_tiles()
    campaign_index = index_campaign_books()
    solo_scenarios = [s for s in scenarios if s["index"].startswith("S")]
    solo_index = index_solo_book(solo_scenarios)

    render_jobs = {}  # map_key -> (pdf, pno, out_path)
    matched_count = 0
    with_tiles_count = 0
    with_terrain_count = 0

    for s in scenarios:
        idx = s["index"]
        if idx == "RND":
            s["mapTiles"] = []
            s["terrainPieces"] = []
            s["hasMapImage"] = False
            s["mapImageKey"] = ""
            continue

        if idx.startswith("S"):
            entries = solo_index.get(idx, [])
            map_key = idx
        else:
            base_num = re.sub(r"[AB]$", "", idx)
            entries = campaign_index.get(base_num, [])
            map_key = base_num  # Share single rendered map WebP for 4A/4B, 74A/74B, 93A/93B!

        if not entries:
            print(f"WARNING: No PDF page found for scenario {idx} ({s['name']})")
            s["mapTiles"] = ghs_tiles.get(idx, [])
            s["terrainPieces"] = []
            s["hasMapImage"] = False
            s["mapImageKey"] = ""
            continue

        # Select the best page for the Map Placement Diagram
        # For campaign: prefer Map Layout page -> Scenario Key page -> most tiles -> non-CONT
        # For solo: prefer non-CONT page with Scenario Key -> any Scenario Key page
        if idx.startswith("S"):
            best = max(entries, key=lambda e: (e["has_sk"] and not e["is_cont"], e["has_sk"], not e["is_cont"], len(e["tiles"])))
        else:
            best = max(entries, key=lambda e: (e["has_ml"], e["has_sk"], len(e["tiles"]), not e["is_cont"]))

        out_path = MAPS_OUT_DIR / f"{map_key}.webp"
        if map_key not in render_jobs:
            render_jobs[map_key] = (best["pdf"], best["pno"], out_path)

        # Combine tiles from ALL pages of this scenario + GHS refs
        tiles = []
        seen_t = set()
        for e in entries:
            for t in e["tiles"]:
                if t not in seen_t:
                    seen_t.add(t)
                    tiles.append(t)
        for t in ghs_tiles.get(idx, []):
            if t not in seen_t:
                seen_t.add(t)
                tiles.append(t)
        # Sort tiles nicely by tile number then letter
        tiles.sort(key=lambda c: (int(c.split("-")[0]), c.split("-")[1]))

        # Parse terrain pieces from ALL pages of this scenario
        combined_text = "\n\n".join(e["text"] for e in entries)
        terrain = parse_terrain_from_key_text(combined_text)

        s["mapTiles"] = tiles
        s["terrainPieces"] = terrain
        s["hasMapImage"] = True
        s["mapImageKey"] = map_key

        matched_count += 1
        if tiles:
            with_tiles_count += 1
        if terrain:
            with_terrain_count += 1

    print(f"Rendering {len(render_jobs)} unique scenario map pages in parallel...")
    total_bytes = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as ex:
        for fname, size in ex.map(render_page_to_webp, render_jobs.values()):
            total_bytes += size

    with open(SCENARIOS_JSON, "w") as f:
        json.dump(scenarios, f, indent=2, ensure_ascii=False)
        f.write("\n")

    print(f"Done!")
    print(f"  Scenarios matched with map image: {matched_count}/158")
    print(f"  Scenarios with mapTiles:          {with_tiles_count}/158")
    print(f"  Scenarios with terrainPieces:     {with_terrain_count}/158")
    print(f"  Unique map WebPs rendered:        {len(render_jobs)} ({total_bytes / (1024*1024):.2f} MB)")

    # Print sample scenarios for verification
    by_idx = {s["index"]: s for s in scenarios}
    for check_idx in ["0", "1", "4A", "4B", "74A", "93A", "98", "135", "S20", "S21"]:
        sc = by_idx[check_idx]
        print(f"\n  [{check_idx}] {sc['name']} (img={sc['mapImageKey']})")
        print(f"    Tiles:   {sc['mapTiles']}")
        print(f"    Terrain: {[(p['name'], p['count'], p['iconKey']) for p in sc['terrainPieces']]}")


if __name__ == "__main__":
    main()
