#!/usr/bin/env python3
"""
Extracts per-scenario party-size (2P/3P/4P) monster spawns for Stage 1 and all
revealed Next Stages (from Gloomhaven Secretariat scenarios + sections), AND
renders spoiler-free cropped official Frosthaven Section Book placement diagrams
for every next stage into assets/frosthaven/images/section_maps/.
"""

import concurrent.futures
import glob
import json
import os
import re
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image

REPO_ROOT = Path("/home/antigravity/frosthaven-companion")
ASSETS_DIR = REPO_ROOT / "app/src/main/assets/frosthaven"
SCENARIOS_JSON = ASSETS_DIR / "scenarios.json"
MONSTERS_JSON = ASSETS_DIR / "monsters.json"
SECTION_MAPS_DIR = ASSETS_DIR / "images/section_maps"

GHS_SCENARIOS_DIR = Path("/tmp/ghs-full/data/fh/scenarios")
GHS_SECTIONS_DIR = Path("/tmp/ghs-full/data/fh/sections")
SECTION_BOOKS_DIR = Path("/tmp/worldhaven-sections/images/books/frosthaven")


def load_valid_monster_ids() -> set[str]:
    with open(MONSTERS_JSON) as f:
        return {m["id"] for m in json.load(f)}


def convert_room_monsters(monster_list: list[dict], valid_ids: set[str], allies_set: set[str]) -> list[dict]:
    """Convert GHS room.monster entries into RoomMonsterSpawnDef dicts."""
    spawns = []
    for m in monster_list:
        mid = str(m.get("name", "")).strip()
        if not mid or mid not in valid_ids:
            continue
        base_type = str(m.get("type", "")).strip().lower()
        p2 = str(m.get("player2", base_type)).strip().lower()
        p3 = str(m.get("player3", base_type)).strip().lower()
        p4 = str(m.get("player4", base_type)).strip().lower()
        # Normalize valid tier names
        valid_tiers = {"normal", "elite", "boss"}
        p2 = p2 if p2 in valid_tiers else ""
        p3 = p3 if p3 in valid_tiers else ""
        p4 = p4 if p4 in valid_tiers else ""
        if not (p2 or p3 or p4):
            continue
        spawns.append({
            "monsterId": mid,
            "p2": p2,
            "p3": p3,
            "p4": p4,
            "isAlly": mid in allies_set,
        })
    return spawns


def load_ghs_scenarios() -> dict[str, dict]:
    by_idx = {}
    for p in sorted(GHS_SCENARIOS_DIR.glob("*.json")):
        d = json.load(open(p))
        idx = str(d.get("index", "")).strip()
        if p.name.startswith("solo"):
            m = re.match(r"solo(\d+)", p.name)
            if m:
                idx = f"S{m.group(1)}"
        if idx:
            by_idx[idx] = d
    return by_idx


def load_ghs_sections_by_parent() -> dict[str, list[dict]]:
    by_parent = {}
    for p in sorted(GHS_SECTIONS_DIR.glob("*.json")):
        d = json.load(open(p))
        parent = str(d.get("parent", "")).strip()
        if not parent:
            continue
        # Only include sections that reveal rooms or spawn monsters
        rooms = d.get("rooms", [])
        if not rooms:
            continue
        by_parent.setdefault(parent, []).append(d)
    return by_parent


def stage_sort_key(sec: dict):
    marker = str(sec.get("marker") or "").strip().lower()
    idx = str(sec.get("index") or "")
    m_num = re.match(r"^(\d+)\.(\d+)", idx)
    sec_tuple = (int(m_num.group(1)), int(m_num.group(2))) if m_num else (999, 999)
    if marker.isdigit():
        return (0, int(marker), "", sec_tuple)
    if marker:
        return (1, 0, marker, sec_tuple)
    return (2, 0, "", sec_tuple)


def build_section_pdf_index() -> dict[str, tuple[Path, int, tuple[float, float, float, float], float, float]]:
    """
    Scan all Frosthaven Section Book PDFs using pdftotext -bbox and locate the exact
    spoiler-free bounding rectangle (x0, y0, x1, y1) for every section header (e.g. '5.3').
    """
    pdfs = sorted(SECTION_BOOKS_DIR.glob("fh-section-book-*.pdf"))
    sec_boxes = {}  # "5.3" -> (pdf_path, page_num_1idx, (x0, y0, x1, y1), pw, ph)
    page_fallback = {}  # page_int -> (pdf_path, page_num_1idx)

    for pdf in pdfs:
        m = re.search(r"book-(\d+)-(\d+)\.pdf$", pdf.name)
        if not m:
            continue
        xml_out = subprocess.check_output(
            ["pdftotext", "-bbox", str(pdf), "-"],
            text=True,
            stderr=subprocess.DEVNULL,
        )
        root = ET.fromstring(xml_out)
        ns = {"x": "http://www.w3.org/1999/xhtml"}
        pages = root.findall(".//x:page", ns)
        for pno, page in enumerate(pages, 1):
            pw = float(page.attrib["width"])
            ph = float(page.attrib["height"])
            words = page.findall(".//x:word", ns)
            headers = []
            for i, w in enumerate(words):
                t = (w.text or "").strip()
                if re.fullmatch(r"\d{1,3}\.\d", t):
                    # Verify this is an actual blue section banner header: next word is '•'
                    if i + 1 < len(words) and (words[i + 1].text or "").strip() == "•":
                        headers.append({
                            "sec": t,
                            "xMin": float(w.attrib["xMin"]),
                            "yMin": float(w.attrib["yMin"]),
                        })
            if not headers:
                continue

            # Track page fallback using first section's book page number
            first_pg = int(headers[0]["sec"].split(".")[0])
            page_fallback[first_pg] = (pdf, pno)

            for h in headers:
                x0 = max(0.0, h["xMin"] - 28.0)
                y0 = max(0.0, h["yMin"] - 10.0)

                # Nearest header to the right at roughly the same vertical band
                right_cands = [
                    o["xMin"] - 24.0
                    for o in headers
                    if o["xMin"] > h["xMin"] + 50.0 and abs(o["yMin"] - h["yMin"]) < 45.0
                ]
                x1 = min(right_cands) if right_cands else pw - 14.0

                # Nearest header below within our horizontal span
                bot_cands = [
                    o["yMin"] - 10.0
                    for o in headers
                    if o["yMin"] > h["yMin"] + 40.0
                    and o["xMin"] >= x0 - 18.0
                    and o["xMin"] < x1 - 12.0
                ]
                y1 = min(bot_cands) if bot_cands else ph - 46.0

                # Also check if a header starts below us to the right inside our span and tighten right edge only if needed
                # Sanity check: ensure crop isn't too narrow or tiny; if so, expand gracefully
                if (x1 - x0) < 150.0:
                    x1 = pw - 14.0
                if (y1 - y0) < 120.0:
                    y1 = min(ph - 46.0, y0 + 360.0)

                sec_boxes[h["sec"]] = (pdf, pno, (x0, y0, x1, y1), pw, ph)

    return sec_boxes, page_fallback


def render_page_sections_job(job):
    """Render one PDF page once, then crop & save all needed sections on that page."""
    pdf, pno, crops = job  # crops: list of (sec_key, box_or_none, pw, ph, out_path)
    results = []
    with tempfile.TemporaryDirectory() as td:
        prefix = os.path.join(td, "p")
        subprocess.run(
            ["pdftoppm", "-png", "-r", "125", "-f", str(pno), "-l", str(pno), str(pdf), prefix],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        pngs = glob.glob(f"{prefix}*.png")
        if not pngs:
            return results
        with Image.open(pngs[0]) as img:
            W, H = img.size
            for sec_key, box, pw, ph, out_path in crops:
                if box is not None:
                    x0, y0, x1, y1 = box
                    crop_px = (
                        max(0, int(x0 / pw * W)),
                        max(0, int(y0 / ph * H)),
                        min(W, int(x1 / pw * W)),
                        min(H, int(y1 / ph * H)),
                    )
                    sub = img.crop(crop_px).convert("RGB")
                else:
                    sub = img.convert("RGB")

                target_w = 640
                if sub.width > target_w:
                    target_h = int(sub.height * (target_w / sub.width))
                    sub = sub.resize((target_w, target_h), Image.Resampling.LANCZOS)
                sub.save(out_path, "WEBP", quality=60, method=6)
                results.append((sec_key, out_path.stat().st_size))
    return results


def format_stage_label(marker: str, section_ref: str, stage_num: int) -> str:
    m = marker.strip()
    if m:
        prefix = f"Door {m}" if m.isdigit() else f"Marker {m.upper()}"
        return f"{prefix} • §{section_ref}" if section_ref else prefix
    if section_ref:
        return f"Stage {stage_num} • §{section_ref}"
    return f"Room {stage_num}"


def main():
    valid_monsters = load_valid_monster_ids()
    ghs_scenarios = load_ghs_scenarios()
    ghs_sections = load_ghs_sections_by_parent()

    print("Indexing Frosthaven Section Book bounding boxes...")
    sec_boxes, page_fallback = build_section_pdf_index()
    print(f"Indexed {len(sec_boxes)} section headers across Section Books.")

    SECTION_MAPS_DIR.mkdir(parents=True, exist_ok=True)
    for old in SECTION_MAPS_DIR.glob("*.webp"):
        old.unlink()

    with open(SCENARIOS_JSON) as f:
        scenarios = json.load(f)

    # Track unique section images to render grouped by (pdf, pno)
    render_by_page = {}  # (pdf, pno) -> dict[sec_key -> (sec_key, box, pw, ph, out_path)]
    scenarios_with_auto_spawns = 0
    scenarios_with_next_stages = 0
    total_next_stages = 0
    stages_with_section_map = 0

    for sc in scenarios:
        idx = sc["index"]
        if idx == "RND":
            sc["stages"] = []
            continue

        ghs = ghs_scenarios.get(idx, {})
        allies_set = set(sc.get("allies", [])) | set(ghs.get("allies", []))
        rooms = ghs.get("rooms", [])

        stages = []
        base_map_key = sc.get("mapImageKey") or idx
        base_map_path = f"scenario_maps/{base_map_key}.webp" if sc.get("hasMapImage") else ""

        # Stage 1 (Start room(s) marked initial or first room in scenario JSON)
        initial_rooms = [r for r in rooms if r.get("initial")] or (rooms[:1] if rooms else [])
        start_spawns = []
        start_tiles = []
        for r in initial_rooms:
            if r.get("ref"):
                start_tiles.append(str(r["ref"]))
            start_spawns.extend(convert_room_monsters(r.get("monster", []), valid_monsters, allies_set))

        stages.append({
            "id": "start",
            "label": "Stage 1 (Start)",
            "sectionRef": "",
            "marker": "",
            "tileRef": ", ".join(dict.fromkeys(start_tiles)),
            "mapImagePath": base_map_path,
            "spawns": start_spawns,
        })
        if start_spawns:
            scenarios_with_auto_spawns += 1

        # Any additional non-initial rooms directly in scenario JSON (e.g. Scen 13, 15, 53, 115, Solo 20)
        extra_rooms = [r for r in rooms if r not in initial_rooms]
        for r_i, r in enumerate(extra_rooms, start=2):
            r_spawns = convert_room_monsters(r.get("monster", []), valid_monsters, allies_set)
            r_ref = str(r.get("ref") or "")
            stages.append({
                "id": f"room-{r_i}",
                "label": f"Room {r_i}" + (f" ({r_ref})" if r_ref else ""),
                "sectionRef": "",
                "marker": "",
                "tileRef": r_ref,
                "mapImagePath": base_map_path,
                "spawns": r_spawns,
            })

        # Section-book Next Stages linked to this scenario
        linked_secs = sorted(ghs_sections.get(idx, []), key=stage_sort_key)
        for sec in linked_secs:
            raw_sec_idx = str(sec.get("index", "")).strip()
            # Normalize e.g. "75.1A" -> book section "75.1"
            clean_sec = re.sub(r"[A-Za-z]+$", "", raw_sec_idx)
            sec_key = clean_sec.replace(".", "_")
            marker = str(sec.get("marker") or "").strip()

            sec_rooms = sec.get("rooms", [])
            sec_spawns = []
            sec_tiles = []
            for r in sec_rooms:
                if r.get("ref"):
                    sec_tiles.append(str(r["ref"]))
                sec_spawns.extend(convert_room_monsters(r.get("monster", []), valid_monsters, allies_set))

            # Locate section diagram in Section Books
            sec_map_rel = ""
            out_path = SECTION_MAPS_DIR / f"{sec_key}.webp"
            if clean_sec in sec_boxes:
                pdf, pno, box, pw, ph = sec_boxes[clean_sec]
                render_by_page.setdefault((pdf, pno), {})[sec_key] = (sec_key, box, pw, ph, out_path)
                sec_map_rel = f"section_maps/{sec_key}.webp"
                stages_with_section_map += 1
            else:
                # Fallback by integer page number if header wasn't matched
                m_pg = re.match(r"^(\d+)\.", clean_sec)
                if m_pg and int(m_pg.group(1)) in page_fallback:
                    pdf, pno = page_fallback[int(m_pg.group(1))]
                    render_by_page.setdefault((pdf, pno), {})[sec_key] = (sec_key, None, 1.0, 1.0, out_path)
                    sec_map_rel = f"section_maps/{sec_key}.webp"
                    stages_with_section_map += 1

            stages.append({
                "id": f"sec-{raw_sec_idx}",
                "label": format_stage_label(marker, clean_sec, len(stages) + 1),
                "sectionRef": clean_sec,
                "marker": marker,
                "tileRef": ", ".join(dict.fromkeys(sec_tiles)),
                "mapImagePath": sec_map_rel or base_map_path,
                "spawns": sec_spawns,
            })

        sc["stages"] = stages
        if len(stages) > 1:
            scenarios_with_next_stages += 1
            total_next_stages += len(stages) - 1

    # Render all cropped section diagrams in parallel
    jobs = [(pdf, pno, list(crops_dict.values())) for (pdf, pno), crops_dict in render_by_page.items()]
    print(f"Rendering cropped diagrams across {len(jobs)} Section Book pages in parallel...")
    total_bytes = 0
    rendered_files = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as ex:
        for res_list in ex.map(render_page_sections_job, jobs):
            for _, sz in res_list:
                total_bytes += sz
                rendered_files += 1

    with open(SCENARIOS_JSON, "w") as f:
        json.dump(scenarios, f, indent=2, ensure_ascii=False)
        f.write("\n")

    print("Done!")
    print(f"  Scenarios with Stage 1 auto-spawns: {scenarios_with_auto_spawns}/158")
    print(f"  Scenarios with Next Stages:         {scenarios_with_next_stages}/158")
    print(f"  Total Next Stages added:            {total_next_stages} ({stages_with_section_map} with Section Book diagrams)")
    print(f"  Unique cropped section WebPs:       {rendered_files} ({total_bytes / (1024*1024):.2f} MB)")

    by_idx = {s["index"]: s for s in scenarios}
    for chk in ["0", "1", "2", "4A", "135", "S20"]:
        s = by_idx[chk]
        print(f"\n  [{chk}] {s['name']} -> {len(s['stages'])} stages:")
        for st in s["stages"]:
            p2 = sum(1 for sp in st["spawns"] if sp["p2"])
            p3 = sum(1 for sp in st["spawns"] if sp["p3"])
            p4 = sum(1 for sp in st["spawns"] if sp["p4"])
            print(f"    - {st['label']:<22} tile={st['tileRef'] or '-':<6} img={st['mapImagePath']:<28} spawns(2P/3P/4P)={p2}/{p3}/{p4}")


if __name__ == "__main__":
    main()
