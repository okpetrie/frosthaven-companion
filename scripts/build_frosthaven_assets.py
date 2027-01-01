#!/usr/bin/env python3
"""
Builds compact, spoiler-aware Frosthaven JSON assets for the Frosthaven Companion Android app
from open community data (Gloomhaven Secretariat / Worldhaven / Cephalofair Creator Pack).
"""

import glob
import json
import os
import re
from pathlib import Path

SRC_FH = Path("/tmp/ghs-ref/data/fh")
SRC_GH_DECKS = Path("/tmp/ghs-ref/data/gh/monster/deck")
SRC_BAS_DECKS = Path("/tmp/ghs-ref/data/bas/monster/deck")
OUT_DIR = Path("/home/antigravity/frosthaven-companion/app/src/main/assets/frosthaven")
OUT_DIR.mkdir(parents=True, exist_ok=True)

STARTING_CLASSES = {
    "banner-spear",
    "blinkblade",
    "boneshaper",
    "deathwalker",
    "drifter",
    "geminate",
}

CLASS_SYMBOLS = {
    "banner-spear": "Banner Spear",
    "blinkblade": "Blinkblade",
    "boneshaper": "Boneshaper",
    "deathwalker": "Deathwalker",
    "drifter": "Drifter",
    "geminate": "Geminate",
    "snowflake": "Snowflake",
    "fist": "Fist",
    "coral": "Coral",
    "kelp": "Kelp",
    "meteor": "Meteor",
    "trap": "Trap",
    "shards": "Shards",
    "prism": "Prism",
    "drill": "Drill",
    "astral": "Astral",
    "shackles": "Shackles",
}

STARTING_BUILDINGS = {
    "alchemist",
    "barracks",
    "craftsman",
    "workshop",
    "walls",
    "logging-camp",
    "mining-camp",
    "hunting-lodge",
}

en_labels = json.loads((SRC_FH / "label/en.json").read_text(encoding="utf-8"))
spoiler_en = {}
spoiler_path = SRC_FH / "label/spoiler/en.json"
if spoiler_path.exists():
    spoiler_en = json.loads(spoiler_path.read_text(encoding="utf-8"))


def lookup_label(path_str: str) -> str:
    """Resolve %data.xxx.yyy% placeholders against en.json / spoiler/en.json."""
    if not isinstance(path_str, str):
        return str(path_str)

    def repl(match):
        token = match.group(1)
        if token.startswith("game.action."):
            parts = token.split(":")
            act = parts[0].split(".")[-1]
            val = parts[1] if len(parts) > 1 else ""
            act_map = {
                "valueSign": "",
                "attack": "Attack",
                "move": "Move",
                "heal": "Heal",
                "shield": "Shield",
                "retaliate": "Retaliate",
                "pierce": "Pierce",
                "range": "Range",
                "push": "Push",
                "pull": "Pull",
                "target": "Target",
                "loot": "Loot",
                "jump": "Jump",
                "flying": "Flying",
                "teleport": "Teleport",
                "advantage": "Advantage",
                "disadvantage": "Disadvantage",
            }
            label = act_map.get(act, act.capitalize())
            if val:
                return f"{label} {val}".strip()
            return label
        if token.startswith("game.condition."):
            return token.split(".")[-1].capitalize()
        if token.startswith("game.element."):
            el = token.split(".")[-1]
            return f"[{el.capitalize()}]"
        if token.startswith("game.damage"):
            parts = token.split(":")
            return f"Damage {parts[1]}" if len(parts) > 1 else "Damage"
        if token.startswith("data."):
            keys = token.split(".")[1:]
            for root in (en_labels, spoiler_en):
                cur = root
                ok = True
                for k in keys:
                    if isinstance(cur, dict) and k in cur:
                        cur = cur[k]
                    else:
                        ok = False
                        break
                if ok:
                    if isinstance(cur, dict) and "" in cur:
                        return clean_text(cur[""])
                    if isinstance(cur, str):
                        return clean_text(cur)
        return token.split(".")[-1].replace("-", " ").capitalize()

    text = re.sub(r"%([^%]+)%", repl, path_str)
    return clean_text(text)


def clean_text(s: str) -> str:
    s = re.sub(r"<br\s*/?>", "\n", s)
    s = re.sub(r"<[^>]+>", "", s)
    s = re.sub(r"\s+\n", "\n", s)
    return s.strip()


def titleize(slug: str) -> str:
    return " ".join(w.capitalize() for w in slug.replace("_", "-").split("-"))


def build_characters():
    chars = []
    char_labels = en_labels.get("character", {}).get("fh", {})
    spoiler_char_labels = spoiler_en.get("character", {}).get("fh", {})
    for p in sorted(glob.glob(str(SRC_FH / "character/*.json"))):
        raw = json.loads(Path(p).read_text(encoding="utf-8"))
        cid = raw["name"]
        starting = cid in STARTING_CLASSES
        symbol_name = CLASS_SYMBOLS.get(cid, titleize(cid))
        lbl = char_labels.get(cid) or spoiler_char_labels.get(cid)
        if isinstance(lbl, dict):
            true_name = lbl.get("", symbol_name)
        elif isinstance(lbl, str):
            true_name = lbl
        else:
            true_name = symbol_name

        hp_by_level = {}
        for st in raw.get("stats", []):
            lvl = int(st.get("level", 1))
            hp_by_level[str(lvl)] = int(st.get("health", 8))

        perks = []
        for idx, pk in enumerate(raw.get("perks", [])):
            count = int(pk.get("count", 1))
            ptype = pk.get("type", "custom")
            if ptype == "custom":
                desc = lookup_label(pk.get("text", "Special perk"))
            elif ptype == "remove":
                cards = [format_am_card(c) for c in pk.get("cards", [])]
                desc = f"Remove {', '.join(cards)}"
            elif ptype == "add":
                cards = [format_am_card(c) for c in pk.get("cards", [])]
                desc = f"Add {', '.join(cards)}"
            elif ptype == "replace":
                cs = pk.get("cards", [])
                if len(cs) >= 2:
                    desc = f"Replace {format_am_card(cs[0])} with {', '.join(format_am_card(c) for c in cs[1:])}"
                else:
                    desc = "Replace modifier cards"
            else:
                desc = f"{ptype.capitalize()} modifier perk"
            perks.append({"id": f"{cid}_p{idx}", "count": count, "description": desc})

        raw_hand = str(raw.get("handSize", 10))
        hand_int = sum(int(x) for x in re.findall(r"\d+", raw_hand)) or 10

        chars.append(
            {
                "id": cid,
                "symbolName": symbol_name,
                "trueName": true_name,
                "starting": starting,
                "handSize": hand_int,
                "handSizeLabel": raw_hand,
                "colorHex": raw.get("color", "#56CCF2"),
                "traits": [t.capitalize() for t in raw.get("traits", [])],
                "hpByLevel": hp_by_level,
                "perks": perks,
            }
        )
    chars.sort(key=lambda c: (not c["starting"], c["symbolName"]))
    (OUT_DIR / "characters.json").write_text(json.dumps(chars, indent=2), encoding="utf-8")
    print(f"Wrote {len(chars)} characters")


def format_am_card(card_entry: dict) -> str:
    cnt = int(card_entry.get("count", 1))
    am = card_entry.get("attackModifier", {})
    t = am.get("type", "plus0")
    t_map = {
        "plus0": "+0",
        "plus1": "+1",
        "plus2": "+2",
        "plus3": "+3",
        "minus1": "-1",
        "minus2": "-2",
        "times2": "2x",
        "null": "Null",
    }
    base = t_map.get(t, t)
    if am.get("rolling"):
        base = f"Rolling {base}"
    effects = []
    for eff in am.get("effects", []):
        et = eff.get("type", "")
        ev = eff.get("value", "")
        if et == "custom":
            effects.append(lookup_label(str(ev)))
        elif et == "condition":
            effects.append(str(ev).capitalize())
        elif et == "element":
            effects.append(f"[{str(ev).capitalize()}]")
        elif ev != "":
            effects.append(f"{et.capitalize()} {ev}")
        elif et:
            effects.append(et.capitalize())
    suffix = f" ({', '.join(effects)})" if effects else ""
    prefix = f"{cnt}x " if cnt > 1 else "one "
    return f"{prefix}{base}{suffix}"


def extract_stat_extras(actions_list):
    extras = {
        "range": 0,
        "shield": 0,
        "retaliate": 0,
        "retaliateRange": 1,
        "pierce": 0,
        "target": 1,
        "flying": False,
        "traits": [],
    }
    for act in actions_list or []:
        t = act.get("type", "")
        v = act.get("value")
        if t == "range" and isinstance(v, (int, float)):
            extras["range"] = int(v)
        elif t == "shield" and isinstance(v, (int, float)):
            extras["shield"] = int(v)
        elif t == "retaliate" and isinstance(v, (int, float)):
            extras["retaliate"] = int(v)
            for sub in act.get("subActions", []):
                if sub.get("type") == "range" and isinstance(sub.get("value"), (int, float)):
                    extras["retaliateRange"] = int(sub["value"])
        elif t == "pierce" and isinstance(v, (int, float)):
            extras["pierce"] = int(v)
        elif t == "target" and isinstance(v, (int, float)):
            extras["target"] = int(v)
        elif t == "flying":
            extras["flying"] = True
        elif t == "condition" and v:
            extras["traits"].append(str(v).capitalize())
        elif t == "advantage":
            extras["traits"].append("Advantage")
        elif t == "disadvantage":
            extras["traits"].append("Attacker Disadvantage")
        elif t == "custom" and v:
            txt = lookup_label(str(v))
            if txt and len(txt) < 60:
                extras["traits"].append(txt)
    return extras


def parse_hp(val):
    if isinstance(val, int):
        return str(val)
    if isinstance(val, str):
        return val
    return "5"


def parse_int_or_zero(val):
    if isinstance(val, int):
        return val
    if isinstance(val, str):
        m = re.match(r"^-?\d+", val)
        if m:
            return int(m.group(0))
    return 0


def build_monsters_and_decks():
    monster_labels = en_labels.get("monster", {})
    spoiler_monster_labels = spoiler_en.get("monster", {})
    monsters = []
    referenced_decks = set()

    for p in sorted(glob.glob(str(SRC_FH / "monster/*.json"))):
        raw = json.loads(Path(p).read_text(encoding="utf-8"))
        mid = raw["name"]
        mname = monster_labels.get(mid) or spoiler_monster_labels.get(mid) or titleize(mid)
        if isinstance(mname, dict):
            mname = mname.get("", titleize(mid))
        deck_id = raw.get("deck", mid)
        base_type = raw.get("baseStat", {}).get("type", "normal")
        is_boss = base_type == "boss"
        raw_count = raw.get("count", 6 if not is_boss else 1)
        count = raw_count if isinstance(raw_count, int) else (parse_int_or_zero(raw_count) or (1 if is_boss else 6))

        normal_stats = {}
        elite_stats = {}
        boss_stats = {}

        for st in raw.get("stats", []):
            stype = st.get("type", base_type)
            lvl = str(int(st.get("level", 0)))
            extras = extract_stat_extras(st.get("actions", []))
            entry = {
                "hp": parse_hp(st.get("health", 5)),
                "move": parse_int_or_zero(st.get("movement", 0)),
                "attack": parse_int_or_zero(st.get("attack", 0)),
                "attackExpr": str(st.get("attack", 0)),
                "range": extras["range"],
                "shield": extras["shield"],
                "retaliate": extras["retaliate"],
                "retaliateRange": extras["retaliateRange"],
                "pierce": extras["pierce"],
                "target": extras["target"],
                "flying": extras["flying"],
                "traits": extras["traits"],
                "immunities": [str(im).capitalize() for im in st.get("immunities", [])],
            }
            if stype == "elite":
                elite_stats[lvl] = entry
            elif stype == "boss":
                boss_stats[lvl] = entry
            else:
                normal_stats[lvl] = entry

        referenced_decks.add(deck_id)
        monsters.append(
            {
                "id": mid,
                "name": mname,
                "deckId": deck_id,
                "count": count,
                "isBoss": is_boss,
                "normalStats": normal_stats,
                "eliteStats": elite_stats,
                "bossStats": boss_stats,
            }
        )

    monsters.sort(key=lambda m: m["name"])
    (OUT_DIR / "monsters.json").write_text(json.dumps(monsters, indent=2), encoding="utf-8")
    print(f"Wrote {len(monsters)} monsters")

    # Build monster decks
    decks = {}
    for did in sorted(referenced_decks):
        candidates = [
            SRC_FH / "monster/deck" / f"{did}.json",
            SRC_GH_DECKS / f"{did}.json",
            SRC_BAS_DECKS / f"{did}.json",
        ]
        deck_path = next((c for c in candidates if c.exists()), None)
        if not deck_path:
            continue
        raw = json.loads(deck_path.read_text(encoding="utf-8"))
        cards = []
        for idx, ab in enumerate(raw.get("abilities", [])):
            lines = []
            for act in ab.get("actions", []):
                parsed = parse_monster_action(act)
                if parsed:
                    lines.append(parsed)
            cards.append(
                {
                    "id": str(ab.get("cardId", f"{did}_{idx}")),
                    "name": ab.get("name", f"Card {idx+1}"),
                    "initiative": int(ab.get("initiative", 50)),
                    "shuffle": bool(ab.get("shuffle", False)),
                    "lines": lines,
                }
            )
        decks[did] = cards

    (OUT_DIR / "monster_decks.json").write_text(json.dumps(decks, indent=2), encoding="utf-8")
    print(f"Wrote {len(decks)} monster ability decks")


def parse_monster_action(act: dict):
    t = act.get("type", "")
    v = act.get("value")
    vt = act.get("valueType", "")
    subs = act.get("subActions", [])

    def fmt_sub(sa):
        st = sa.get("type", "")
        sv = sa.get("value", "")
        if st == "condition":
            return str(sv).capitalize()
        if st == "range":
            return f"Range {sv}"
        if st == "target":
            return f"Target {sv}"
        if st == "pierce":
            return f"Pierce {sv}"
        if st == "push":
            return f"Push {sv}"
        if st == "pull":
            return f"Pull {sv}"
        if st == "jump":
            return "Jump"
        if st == "flying":
            return "Flying"
        if st == "element":
            c = "Consume " if sa.get("consume") else "Infuse "
            return f"{c}{str(sv).capitalize()}"
        if st == "custom":
            return lookup_label(str(sv))
        if sv != "" and sv is not None:
            return f"{st.capitalize()} {sv}"
        return st.capitalize()

    sub_strs = [fmt_sub(s) for s in subs if fmt_sub(s)]

    def sign_mod():
        if not isinstance(v, (int, float)):
            return 0
        iv = int(v)
        return -iv if vt == "minus" else iv

    if t == "move":
        mod = sign_mod()
        is_rel = vt in ("plus", "minus")
        return {
            "kind": "move",
            "mod": mod,
            "isRelative": is_rel,
            "text": f"Move {('+' if mod >= 0 else '')}{mod}" if is_rel else f"Move {v}",
            "subLines": sub_strs,
        }
    if t == "attack":
        mod = sign_mod()
        is_rel = vt in ("plus", "minus")
        return {
            "kind": "attack",
            "mod": mod,
            "isRelative": is_rel,
            "text": f"Attack {('+' if mod >= 0 else '')}{mod}" if is_rel else f"Attack {v}",
            "subLines": sub_strs,
        }
    if t == "heal":
        target = "Self" if act.get("self") else "Ally"
        return {"kind": "heal", "mod": 0, "isRelative": False, "text": f"Heal {v} ({target})", "subLines": sub_strs}
    if t == "shield":
        return {"kind": "shield", "mod": 0, "isRelative": False, "text": f"Shield {v}", "subLines": sub_strs}
    if t == "retaliate":
        return {"kind": "retaliate", "mod": 0, "isRelative": False, "text": f"Retaliate {v}", "subLines": sub_strs}
    if t == "loot":
        return {"kind": "loot", "mod": 0, "isRelative": False, "text": f"Loot {v}", "subLines": sub_strs}
    if t == "element":
        c = "Consume " if act.get("consume") else "Infuse "
        return {"kind": "element", "mod": 0, "isRelative": False, "text": f"{c}{str(v).capitalize()}", "subLines": sub_strs}
    if t == "condition":
        return {"kind": "condition", "mod": 0, "isRelative": False, "text": f"{str(v).capitalize()}", "subLines": sub_strs}
    if t == "special":
        return {"kind": "special", "mod": 0, "isRelative": False, "text": f"Special {v}", "subLines": sub_strs}
    if t == "custom":
        txt = lookup_label(str(v))
        if not txt:
            return None
        return {"kind": "custom", "mod": 0, "isRelative": False, "text": txt, "subLines": sub_strs}
    if t in ("push", "pull", "teleport", "sufferDamage", "summon"):
        label = "Suffer Damage" if t == "sufferDamage" else t.capitalize()
        txt = f"{label} {v}" if v not in (None, "") else label
        return {"kind": t, "mod": 0, "isRelative": False, "text": txt, "subLines": sub_strs}
    if sub_strs:
        return {"kind": "other", "mod": 0, "isRelative": False, "text": ", ".join(sub_strs), "subLines": []}
    return None


def build_scenarios():
    scenarios = []
    seen_indices = set()
    for p in sorted(glob.glob(str(SRC_FH / "scenarios/*.json"))):
        stem = Path(p).stem
        raw = json.loads(Path(p).read_text(encoding="utf-8"))
        raw_idx = str(raw.get("index", stem))
        name = raw.get("name", f"Scenario {raw_idx}")
        loot_cfg = raw.get("lootDeckConfig", {})
        clean_loot = {k: int(v) for k, v in loot_cfg.items() if isinstance(v, (int, float)) and int(v) > 0}
        monsters = [m for m in raw.get("monsters", []) if isinstance(m, str)]
        allies = [a for a in raw.get("allies", []) if isinstance(a, str)]
        unlocks = [str(u) for u in raw.get("unlocks", [])]

        solo_match = re.match(r"^solo(\d+)_(.+)$", stem, re.IGNORECASE)
        if solo_match:
            solo_num = solo_match.group(1)
            solo_cls = solo_match.group(2)
            idx = f"S{solo_num}"
            category = "solo"
            solo_class_id = solo_cls
        elif stem.lower() == "rnd" or raw_idx.lower() == "rnd":
            idx = "RND"
            category = "random"
            solo_class_id = None
        else:
            idx = raw_idx
            category = "campaign"
            solo_class_id = None

        if idx in seen_indices:
            idx = f"{idx}_{stem}"
        seen_indices.add(idx)

        raw_group = str(raw.get("flowChartGroup") or "")
        if category == "solo":
            fc_group = "solo"
        elif category == "random":
            fc_group = "random"
        elif raw_group:
            fc_group = raw_group
        else:
            fc_group = "other"

        grid_loc = ""
        coords = raw.get("coordinates")
        if isinstance(coords, dict) and coords.get("gridLocation"):
            grid_loc = str(coords["gridLocation"])

        scenarios.append(
            {
                "index": idx,
                "name": name,
                "category": category,
                "flowChartGroup": fc_group,
                "gridLocation": grid_loc,
                "soloClassId": solo_class_id,
                "initial": bool(raw.get("initial", idx in ("0", "1"))),
                "complexity": int(raw.get("complexity", 1)),
                "monsters": monsters,
                "allies": allies,
                "unlocks": unlocks,
                "lootDeck": clean_loot,
            }
        )

    def sort_key(sc):
        if sc["category"] == "campaign":
            m = re.match(r"^(\d+)(.*)$", sc["index"])
            if m:
                return (0, int(m.group(1)), m.group(2))
            return (0, 999, sc["index"])
        if sc["category"] == "solo":
            m = re.match(r"^S(\d+)", sc["index"])
            return (1, int(m.group(1)) if m else 999, sc["index"])
        return (2, 0, sc["index"])

    scenarios.sort(key=sort_key)
    assert len(scenarios) == len({s["index"] for s in scenarios}), "Duplicate scenario index detected!"
    (OUT_DIR / "scenarios.json").write_text(json.dumps(scenarios, indent=2), encoding="utf-8")
    print(f"Wrote {len(scenarios)} unique scenarios")


def build_buildings():
    b_labels = en_labels.get("buildings", {})
    sb_labels = spoiler_en.get("buildings", {})
    raw_list = json.loads((SRC_FH / "buildings.json").read_text(encoding="utf-8"))
    buildings = []
    for raw in raw_list:
        bid = str(raw.get("id", raw.get("name", "")))
        slug = raw.get("name", bid)
        lbl = b_labels.get(slug) or sb_labels.get(slug)
        if isinstance(lbl, dict):
            name = lbl.get("", titleize(slug))
        elif isinstance(lbl, str):
            name = lbl
        else:
            name = titleize(slug)
        starting = slug in STARTING_BUILDINGS or bid in ("01", "02", "03", "04", "05", "12", "17", "21", "24", "34", "35", "37", "39", "42", "44")
        # Actual Frosthaven starting built buildings: Craftsman (44), Alchemist (37), Workshop (39), Barracks (98/walls)
        actually_built_lvl1 = slug in ("craftsman", "alchemist", "workshop", "barracks")
        upgrades = raw.get("upgrades", [])
        max_level = 1 + len(upgrades)
        if slug == "walls":
            max_level = 5
        cost_levels = []
        if raw.get("costs"):
            cost_levels.append(format_cost(raw["costs"]))
        for up in upgrades:
            cost_levels.append(format_cost(up))
        buildings.append(
            {
                "id": bid,
                "slug": slug,
                "name": name,
                "startingBuilt": actually_built_lvl1,
                "startingAvailable": slug in STARTING_BUILDINGS,
                "maxLevel": max_level,
                "levelCosts": cost_levels,
            }
        )
    buildings.sort(key=lambda b: (not b["startingBuilt"], not b["startingAvailable"], b["id"]))
    (OUT_DIR / "buildings.json").write_text(json.dumps(buildings, indent=2), encoding="utf-8")
    print(f"Wrote {len(buildings)} buildings")


def format_cost(c: dict) -> str:
    parts = []
    for k in ("prosperity", "lumber", "metal", "hide", "gold", "herbs", "morale"):
        if k in c and c[k]:
            parts.append(f"{c[k]} {k.capitalize()}")
    return ", ".join(parts) if parts else "Special"


def build_battle_goals():
    bg_labels = en_labels.get("battleGoals", {})
    raw_list = json.loads((SRC_FH / "battle-goals.json").read_text(encoding="utf-8"))
    goals = []
    for raw in raw_list:
        cid = str(raw.get("cardId", ""))
        lbl = bg_labels.get(cid, {})
        name = lbl.get("", raw.get("name", f"Goal {cid}")) if isinstance(lbl, dict) else raw.get("name", "")
        text = clean_text(lbl.get("text", "")) if isinstance(lbl, dict) else ""
        goals.append(
            {
                "id": cid,
                "name": name,
                "checks": int(raw.get("checks", 1)),
                "description": text,
            }
        )
    (OUT_DIR / "battle_goals.json").write_text(json.dumps(goals, indent=2), encoding="utf-8")
    print(f"Wrote {len(goals)} battle goals")


def build_items():
    raw_list = json.loads((SRC_FH / "items.json").read_text(encoding="utf-8"))
    items = []
    for raw in raw_list:
        iid = int(raw.get("id", 0))
        name = raw.get("name", f"Item #{iid}")
        slot = str(raw.get("slot", "small")).capitalize()
        usage = "Consumed" if raw.get("consumed") else ("Spent" if raw.get("spent") else "Passive")
        cost_parts = []
        if raw.get("cost"):
            cost_parts.append(f"{raw['cost']}g")
        for rk, rv in (raw.get("resources") or {}).items():
            cost_parts.append(f"{rv} {rk.capitalize()}")
        cost_str = ", ".join(cost_parts) if cost_parts else "Blueprint / Loot"
        req_b = raw.get("requiredBuilding", "")
        req_lvl = int(raw.get("requiredBuildingLevel", 0))
        descs = []
        for act in raw.get("actions", []):
            if act.get("type") == "custom" and act.get("value"):
                t = lookup_label(str(act["value"]))
                if t:
                    descs.append(t)
        is_starting = (req_b == "craftsman" and req_lvl <= 1) or (iid <= 10)
        items.append(
            {
                "id": iid,
                "name": name,
                "slot": slot,
                "usage": usage,
                "cost": cost_str,
                "requiredBuilding": titleize(req_b) if req_b else "Craft / Find",
                "requiredBuildingLevel": req_lvl,
                "starting": is_starting,
                "description": " ".join(descs) if descs else "See Frosthaven item card.",
            }
        )
    items.sort(key=lambda x: x["id"])
    (OUT_DIR / "items.json").write_text(json.dumps(items, indent=2), encoding="utf-8")
    print(f"Wrote {len(items)} items")


def build_events():
    camp = json.loads((SRC_FH / "campaign.json").read_text(encoding="utf-8"))
    ev = camp.get("events", {})
    out = {
        "summerRoad": ev.get("summer-road", [f"SR-{i:02d}" for i in range(1, 21)]),
        "winterRoad": ev.get("winter-road", [f"WR-{i:02d}" for i in range(1, 21)]),
        "summerOutpost": ev.get("summer-outpost", [f"SO-{i:02d}" for i in range(1, 21)]),
        "winterOutpost": ev.get("winter-outpost", [f"WO-{i:02d}" for i in range(1, 21)]),
        "boat": ev.get("boat", [f"B-{i:02d}" for i in range(1, 20)]),
    }
    (OUT_DIR / "events.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    print("Wrote spoiler-safe event decks:", {k: len(v) for k, v in out.items()})


if __name__ == "__main__":
    build_characters()
    build_monsters_and_decks()
    build_scenarios()
    build_buildings()
    build_battle_goals()
    build_items()
    build_events()
    print("Done generating Frosthaven assets!")
