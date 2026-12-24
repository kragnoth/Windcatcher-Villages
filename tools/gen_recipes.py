#!/usr/bin/env python3
"""Recipes for the plain building blocks. Doors, machines, struts, pipes and clutter are finds and have none on purpose.
usage: gen_recipes.py 1.21.1|26.1.2     (ingredients are written differently from 1.21.2 on)"""
import collections, glob, json, os, pathlib, sys, zipfile
NEW = not sys.argv[1].startswith("1.21"); ID = "windcatcher_villages"; DATA = pathlib.Path(__file__).resolve().parent.parent / f"src/main/resources/data/{ID}"
def full(n): return ("#" + full(n[1:])) if n[0] == "#" else n if ":" in n else f"{ID}:{n}"
def ing(n):
    n = full(n); return n if NEW else {"tag": n[1:]} if n[0] == "#" else {"item": n}
made = {}
def write(name, needs, recipe):
    assert name not in made, name; made[name] = recipe
    for path, data in ((f"recipe/{name}.json", recipe), (f"advancement/recipes/{name}.json", {"parent": "minecraft:recipes/root",
        "criteria": {"has_it": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": full(needs)}]}}, "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": f"{ID}:{name}"}}},
        "requirements": [["has_the_recipe", "has_it"]], "rewards": {"recipes": [f"{ID}:{name}"]}})):
        f = DATA / path; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps(data, indent=1) + "\n")
def shaped(out, count, rows, **key): write(out, next(iter(key.values())), {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows, "key": {k: ing(v) for k, v in key.items()}, "result": {"id": full(out), "count": count}})
def mix(out, count, *parts): write(out, parts[0], {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": [ing(p) for p in parts], "result": {"id": full(out), "count": count}})
def cut(src, *outs, count=1):
    for o in outs: write(f"{o}_from_stonecutting", src, {"type": "minecraft:stonecutting", "ingredient": ing(src), "result": {"id": full(o), "count": count}})
def ring(out, block, middle): shaped(out, 8, ["###", "#o#", "###"], **{"#": block, "o": middle})

# Steel: one recipe, and the stonecutter for how old it looks.
shaped("riveted_steel_plating", 16, ["nin", "i#i", "nin"], i="minecraft:iron_ingot", n="minecraft:iron_nugget", **{"#": "minecraft:andesite"})
cut("riveted_steel_plating", "worn_plating", "rusted_plating", "deep_rusted_plating", "tread_plate", "steel_girder", "rusted_girder", "corrugated_metal", "rusted_corrugated_metal", "rusted_metal_grate", "metal_roofing", "rusted_metal_roofing")
ring("sooty_plating", "riveted_steel_plating", "#minecraft:coals")
# Paint: eight blocks around a dye.
for out, block, dye in (("red_oxide_plating", "riveted_steel_plating", "red"), ("white_painted_plating", "riveted_steel_plating", "white"), ("yellow_painted_plating", "riveted_steel_plating", "yellow"), ("industrial_blue_plating", "riveted_steel_plating", "blue"),
    ("orange_hull", "riveted_steel_plating", "orange"), ("hazard_plating", "yellow_painted_plating", "black"), ("green_deck_plate", "tread_plate", "green"), ("yellow_girder", "steel_girder", "yellow"), ("red_corrugated_metal", "corrugated_metal", "red"),
    ("blue_corrugated_metal", "corrugated_metal", "blue"), ("green_corrugated_metal", "corrugated_metal", "green"), ("faded_blue_plaster", "cream_plaster", "light_blue"), ("faded_green_plaster", "cream_plaster", "green")): ring(out, block, f"minecraft:{dye}_dye")
cut("white_painted_plating", "white_hull")
for h in ("orange_hull", "white_hull"):
    shaped(h + "_stairs", 4, ["#  ", "## ", "###"], **{"#": h}); shaped(h + "_slab", 6, ["###"], **{"#": h}); cut(h, h + "_stairs"); cut(h, h + "_slab", count=2)
# Concrete and plaster.
shaped("weathered_concrete", 8, ["gsg", "scs", "gsg"], g="minecraft:gravel", s="minecraft:sand", c="minecraft:clay_ball")
ring("rebar_concrete", "weathered_concrete", "minecraft:iron_bars"); cut("weathered_concrete", "breeze_block")
write("bleached_concrete", "weathered_concrete", {"type": "minecraft:smelting", "category": "blocks", "ingredient": ing("weathered_concrete"), "result": {"id": full("bleached_concrete")}, "experience": 0.1, "cookingtime": 200})
shaped("cream_plaster", 8, ["scs", "cbc", "scs"], s="minecraft:sand", c="minecraft:clay_ball", b="minecraft:bone_meal")
cut("minecraft:bricks", "plaster_brick", "clay_shingles"); mix("peeling_plaster", 2, "cream_plaster", "plaster_brick")

# Every block named must exist, and no two recipes may want the same things, ours or the game's.
lang = json.loads((DATA.parents[1] / f"assets/{ID}/lang/en_us.json").read_text())
def names(x): return [x["item"] if "item" in x else "#" + x["tag"]] if isinstance(x, dict) else [x] if isinstance(x, str) else [n for y in x for n in names(y)]
def key(r):
    t = r["type"].split(":")[-1]
    if t == "crafting_shaped": return "|".join("".join(f"<{names(r['key'][c])}>" if c != " " else "." for c in row) for row in r["pattern"])
    if t == "crafting_shapeless": return str(sorted(str(names(i)) for i in r["ingredients"]))
    if t == "smelting": return "smelt" + str(names(r["ingredient"]))
    if t == "stonecutting": return "cut" + str(names(r["ingredient"])) + str(r["result"])
for n, r in made.items():
    for i in [r["result"]["id"], *names([*r.get("key", {}).values(), *r.get("ingredients", []), *([r["ingredient"]] if "ingredient" in r else [])])]:
        assert not i.startswith(ID) or f"block.{i.replace(':', '.')}" in lang, f"{n}: no block {i}"
taken = collections.defaultdict(list)
for n, r in made.items(): taken[key(r)].append(n)
jar = os.path.expanduser(f"~/.gradle/caches/neoformruntime/artifacts/minecraft_{sys.argv[1]}_client.jar"); count = 0
if os.path.exists(jar):
    z = zipfile.ZipFile(jar)
    for f in z.namelist():
        if f.startswith("data/minecraft/recipe/") and f.endswith(".json"):
            r = json.loads(z.read(f)); k = key(r); count += 1
            if k in taken: taken[k].append(f)
clash = [v for v in taken.values() if len(v) > 1]; assert not clash, clash
print(len(made), "recipes for", len({r["result"]["id"] for r in made.values()}), "blocks, no clash among them or with", count, "of the game's own")
