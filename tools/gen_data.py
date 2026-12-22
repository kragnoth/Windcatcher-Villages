#!/usr/bin/env python3
"""Writes the village mod's JSON. Edit palettes and distances here, then run: python3 tools/gen_data.py"""
import json, pathlib
ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"

def write(path, data):
    f = ROOT / path
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(json.dumps(data, indent=2) + "\n")

def st(name, weight=1, **props):
    state = {"Name": "minecraft:" + name}
    if props:
        state["Properties"] = props
    return {"state": state, "weight": weight}

def ring(kind, lo, hi, near, far):
    return {"kind": kind, "min": lo, "max": hi, "near": near, "far": far}

BEDS = ["white_bed", "orange_bed", "red_bed", "cyan_bed"]
JOBS = ["loom", "cartography_table", "stonecutter", "composter", "smoker", "fletching_table", "lectern", "cauldron"]
MUSH = dict(down="false", east="true", north="true", south="true", up="true", west="true")

clay = {
    "wall": [st("terracotta")],
    "texture": [st("packed_mud", 4), st("mud_bricks", 3), st("granite", 2)],
    "crown": [st("mud_bricks", 3), st("packed_mud", 2)],
    "trim_wall": [st("mud_brick_wall")],
    "base": [st("packed_mud", 2), st("mud_bricks", 1)],
    "floor": [st("smooth_sandstone", 3), st("cut_sandstone", 1)],
    "floor_wood": [st("spruce_planks")],
    "band": [st(c + "_terracotta") for c in ("white", "orange", "cyan", "red", "yellow", "green")],
    "cap_slab": [st("mud_brick_slab")],
    "awning": [st(w + "_slab") for w in ("birch", "acacia", "spruce")],
    "shutter": [st("spruce_trapdoor")],
    "bed": [st(b) for b in BEDS],
    "workstation": [st(j) for j in JOBS],
    "pot": [st("decorated_pot", 3), st("potted_dead_bush", 2), st("potted_cactus", 1)],
    "post": [st("mud_brick_wall")],
    "well": [st("calcite", 4), st("smooth_quartz", 1)],
    "well_accent": [st("waxed_cut_copper", 3), st("waxed_exposed_cut_copper", 2)],
    "well_stair": [st("waxed_cut_copper_stairs")],
    "beam": [st("stripped_spruce_log", axis="x")],
    "cloth": [st("white_wool", 3), st("orange_wool", 1)],
    "path": [st("packed_mud", 3), st("mud_bricks", 1), st("smooth_sandstone", 1)],
    "ground": [st("packed_mud", 2), st("coarse_dirt", 1)],
    "fill": [st("sandstone")],
}
shroom = {
    "cap": [st("brown_mushroom_block", **MUSH)],
    "cap_spot": [st("mushroom_stem")],
    "stem": [st("mushroom_stem")],
    "glow": [st("shroomlight")],
    "bowl_rim": [st("grass_block", 3), st("coarse_dirt", 2), st("moss_block", 2)],
    "bowl_wall": [st("packed_mud", 3), st("rooted_dirt", 2), st("coarse_dirt", 1)],
    "bowl_floor": [st("mud", 3), st("muddy_mangrove_roots", 2), st("packed_mud", 2)],
    "plant": [st("fern", 3), st("moss_carpet", 3), st("brown_mushroom", 2), st("red_mushroom", 1)],
    "floor_wood": [st("dark_oak_planks", 3), st("spruce_planks", 1)],
    "seat": [st("spruce_stairs", facing="north")],
    "workstation": [st(j) for j in JOBS],
    "path": [st("coarse_dirt", 2), st("rooted_dirt", 1), st("podzol", 2)],
    "ground": [st("grass_block", 5), st("podzol", 2), st("moss_block", 1)],
    "fill": [st("dirt", 4), st("coarse_dirt", 1)],
    "stream_bed": [st("mud", 4), st("muddy_mangrove_roots", 2), st("clay", 1), st("gravel", 1)],
    "stream_bank": [st("grass_block", 3), st("coarse_dirt", 2), st("mud", 2), st("rooted_dirt", 1), st("moss_block", 1)],
    "stream_plant": [st("short_grass", 4), st("fern", 3)],
    "crossing": [st("dark_oak_slab")],
    "spring_stone": [st("mossy_cobblestone", 5), st("cobblestone", 3), st("mossy_stone_bricks", 1)],
    "spring_slab": [st("mossy_cobblestone_slab", 2), st("cobblestone_slab", 1)],
}

def village(name, centre, rings, palette, paths, minimum, streams=0):
    write(f"data/windcatcher_villages/worldgen/structure/{name}.json", {
        "type": "windcatcher_villages:village", "biomes": f"#windcatcher_villages:has_structure/{name}", "spawn_overrides": {},
        "step": "surface_structures", "terrain_adaptation": "none",
        "centre": centre, "rings": rings, "min_buildings": minimum, "max_slope": 5, "paths": paths, "streams": streams, "palette": palette})

def spread(name, salt):
    write(f"data/windcatcher_villages/worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"windcatcher_villages:{name}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 28, "separation": 12, "salt": salt,
                      # Keep clear of vanilla villages, which share these biomes.
                      "exclusion_zone": {"other_set": "minecraft:villages", "chunk_count": 12}}})

def biomes(name, *values):
    write(f"data/windcatcher_villages/tags/worldgen/biome/has_structure/{name}.json", {"values": list(values)})

village("windcatcher_village", "stepwell", [
    ring("wind_landmark", 1, 1, 28, 33), ring("wind_tower", 3, 4, 24, 33), ring("wind_hut", 4, 6, 40, 52)], clay, True, 6)
village("capwood_hollow", "cap_pond", [
    ring("cap_great", 1, 1, 27, 32), ring("cap_house", 4, 7, 26, 50)], shroom, False, 3, streams=3)
spread("windcatcher_village", 731904423)
spread("capwood_hollow", 1190237751)
biomes("windcatcher_village", "minecraft:desert", "minecraft:badlands", {"id": "#banded_basins:is_basin", "required": False})
biomes("capwood_hollow", "minecraft:swamp", "minecraft:old_growth_spruce_taiga",
       "minecraft:old_growth_pine_taiga", "minecraft:mushroom_fields", {"id": "#banded_basins:is_fen", "required": False})

def item(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": "minecraft:" + name, "weight": weight}
    if hi > 1:
        e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    return e
write("data/windcatcher_villages/loot_table/chests/village_store.json", {"type": "minecraft:chest", "pools": [{
    "rolls": {"type": "minecraft:uniform", "min": 3, "max": 7}, "bonus_rolls": 0, "entries": [
        item("bread", 10, 1, 4), item("clay_ball", 8, 2, 6), item("brown_mushroom", 8, 1, 5), item("string", 6, 1, 4),
        item("copper_ingot", 6, 1, 5), item("emerald", 4, 1, 3), item("lantern", 3), item("iron_ingot", 3, 1, 3), item("spyglass", 1)]}]})
write("pack.mcmeta", {"pack": {"description": "Windcatcher Villages", "pack_format": 48}})
