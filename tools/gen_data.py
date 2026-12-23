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

def rr(modded, fallback, weight=1, props=None, **vanilla):
    """A Rust & Rebar block, or the vanilla one when that mod is missing."""
    e = st(fallback, weight, **vanilla)
    e["prefer"] = {"Name": "rustandrebar:" + modded, **({"Properties": props} if props else {})}
    return e

waste = {
    "stack": [rr("sooty_brick", "deepslate_bricks", 5), rr("sooty_brick", "cracked_deepslate_bricks", 2), rr("firebrick", "polished_blackstone_bricks", 1)],
    "floor": [rr("weathered_concrete", "stone", 4), rr("rebar_concrete", "andesite", 1), st("gravel")],
    "concrete": [rr("weathered_concrete", "light_gray_concrete", 5), rr("rebar_concrete", "andesite", 2), rr("breeze_block", "stone", 1)],
    "stripe": [rr("red_oxide_plating", "orange_terracotta", 3), rr("weathered_concrete", "light_gray_concrete", 1)],
    "column": [rr("rusted_girder", "polished_deepslate", props={"axis": "y"})],
    "leg": [rr("rusted_girder", "polished_deepslate", props={"axis": "y"})],
    "core": [rr("riveted_rusted_plating", "chiseled_deepslate", 3), rr("rusted_plating", "polished_deepslate", 1)],
    "plate": [rr("riveted_rusted_plating", "polished_deepslate", 2), rr("rusted_plating", "brown_terracotta", 1)],
    "step": [rr("tread_plate", "weathered_cut_copper", 3), rr("rusted_plating", "exposed_cut_copper", 1)],
    "hull": [rr("corrugated_rusted_metal", "brown_terracotta", 3), rr("rust_through_plating", "weathered_cut_copper", 2), rr("industrial_blue_plating", "cyan_terracotta", 1)],
    "rebar": [rr("rebar_mesh", "iron_bars")],
    "lattice": [rr("rebar_mesh", "iron_bars")],
    "window": [rr("rebar_mesh", "iron_bars", 1), st("gray_stained_glass_pane", 2)],
    "pipe": [rr("rusted_pipe", "polished_basalt", axis="y")],
    "container": [rr("red_container_wall", "red_terracotta"), rr("blue_container_wall", "cyan_terracotta"), rr("green_container_wall", "green_terracotta")],
    "rubble": [rr("weathered_concrete", "cobblestone", 3), st("gravel", 3), rr("rebar_concrete", "andesite", 1), rr("rusted_plating", "brown_terracotta", 1)],
    "asphalt": [st("gray_concrete", 4), st("black_concrete", 2), st("cyan_terracotta", 1), st("cobbled_deepslate", 1)],
    "slab": [rr("weathered_concrete", "light_gray_concrete", 4), rr("rebar_concrete", "andesite", 1)],
    "yard": [st("packed_mud", 3), st("coarse_dirt", 3), rr("weathered_concrete", "andesite", 1)],
    "siding": [st("white_concrete", 3), st("light_gray_concrete", 2), rr("rusted_plating", "brown_terracotta", 1)],
    "trim": [rr("red_oxide_plating", "red_terracotta", 4), rr("rusted_plating", "orange_terracotta", 1)],
    "fence": [rr("chain_link_fence", "iron_bars")],
    "pump": [rr("industrial_blue_plating", "white_terracotta")],
    "tyre": [st("black_concrete")],
    "car": [rr("industrial_blue_plating", "cyan_terracotta"), rr("olive_drab_plating", "green_terracotta"), rr("red_oxide_plating", "red_terracotta")],
    "sign_board": [rr("rusted_plating", "brown_terracotta", 1), rr("riveted_rusted_plating", "brown_terracotta", 1)],
    "sign_mark": [st("yellow_concrete")],
    "dish": [st("smooth_quartz")],
    "pole": [st("spruce_fence")],
    "awning": [st("orange_wool", 2), st("white_wool", 1)],
    "crate": [rr("rotting_wooden_crate", "spruce_planks")],
    "drum": [rr("rusted_drum", "cauldron", props={"axis": "y"})],
    # Attached blocks: the code sets which way they face, these pick what suits a ceiling, a wall or the ground.
    "lamp_down": [rr("caged_lamp", "lantern", hanging="true")],
    "lamp_up": [rr("caged_lamp", "lantern")],
    "lamp_wall": [rr("caged_lamp", "wall_torch")],
    "ladder_wall": [rr("rusted_rung_ladder", "ladder")],
    "beacon_up": [rr("mast_warning_lamp", "lightning_rod")],
    "fire_up": [rr("burning_barrel", "campfire")],
    "ground": [st("gravel", 2), st("coarse_dirt", 1)],
    "fill": [st("sandstone")],
    "path": [st("gravel")],
}

def vein(name, raw=None, deep=True):
    """Mostly ore, with a few solid raw blocks where the metal has them."""
    return [st(("deepslate_" if deep else "") + name + "_ore", 12)] + ([st(raw, 1)] if raw else [])
pit = {**waste, "spoil": [st("gravel", 1), st("cobblestone", 2), st("coarse_dirt", 1), st("moss_block", 1), st("tuff", 2)]}
for metal, raw in {"coal": None, "copper": "raw_copper_block", "iron": "raw_iron_block", "gold": "raw_gold_block", "redstone": None, "lapis": None, "diamond": None}.items():
    pit[metal + "_ore"] = vein(metal, raw, False)
    pit[metal + "_deep"] = vein(metal, raw)

def village(name, centre, rings, palette, paths, minimum, streams=0, where=None):
    write(f"data/windcatcher_villages/worldgen/structure/{name}.json", {
        "type": "windcatcher_villages:village", "biomes": f"#windcatcher_villages:has_structure/{where or name}", "spawn_overrides": {},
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

RUINS = {"leaning_stack": "waste_stack", "gutted_tower": "waste_tower", "relay_mast": "waste_mast"}
WRECKS = {"lost_containers": "waste_container", "scrap_heap": "waste_scrap"}
STOPS = {"roadside_garage": "waste_garage", "trader_camp": "waste_camp"}
YARD = {"roadside_garage": [ring("waste_container", 0, 1, 27, 34), ring("waste_scrap", 1, 2, 26, 34)]}
for name, kind in {**RUINS, **WRECKS, **STOPS}.items():
    village(name, kind, YARD.get(name, []), waste, False, 0, where="wasteland")
biomes("wasteland", "minecraft:desert", "minecraft:badlands", *({"id": "banded_basins:" + b, "required": False}
       for b in ("tan_basin", "cream_dunes", "ember_flats", "sage_steppe", "blighted_waste")))

def scatter(name, members, spacing, separation, salt, clear):
    write(f"data/windcatcher_villages/worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"windcatcher_villages:{m}", "weight": 1} for m in members],
        "placement": {"type": "windcatcher_villages:clear_spread", "spacing": spacing, "separation": separation, "salt": salt,
                      "keep_clear": [{"set": s, "chunks": n} for s, n in clear.items()]}})
VILLAGES = {"minecraft:villages": 7, "windcatcher_villages:windcatcher_village": 6}
scatter("wasteland_landmarks", RUINS, 20, 9, 548120377, {**VILLAGES, "windcatcher_villages:open_quarry": 7})
write("data/windcatcher_villages/worldgen/structure/open_quarry.json", {
    "type": "windcatcher_villages:quarry", "biomes": "#windcatcher_villages:has_structure/wasteland", "spawn_overrides": {},
    "step": "surface_structures", "terrain_adaptation": "none", "max_depth": 70, "max_slope": 22, "palette": pit})
# The pit reaches down to where trial chambers lie.
scatter("open_quarry", ["open_quarry"], 64, 28, 390417755, {"minecraft:villages": 9, "windcatcher_villages:windcatcher_village": 9, "minecraft:trial_chambers": 9})
NEAR = {**VILLAGES, "windcatcher_villages:open_quarry": 7, "windcatcher_villages:wasteland_landmarks": 3}
scatter("wasteland_stops", STOPS, 26, 10, 66120943, NEAR)
scatter("wasteland_wrecks", WRECKS, 8, 4, 1907745120, {**NEAR, "windcatcher_villages:wasteland_landmarks": 2, "windcatcher_villages:wasteland_stops": 4})

def item(name, weight, lo=1, hi=1):
    e = {"type": "minecraft:item", "name": "minecraft:" + name, "weight": weight}
    if hi > 1:
        e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
    return e
write("data/windcatcher_villages/loot_table/chests/wasteland_cache.json", {"type": "minecraft:chest", "pools": [{
    "rolls": {"type": "minecraft:uniform", "min": 4, "max": 8}, "bonus_rolls": 0, "entries": [
        item("iron_nugget", 10, 4, 14), item("iron_ingot", 8, 1, 5), item("copper_ingot", 8, 2, 8), item("redstone", 7, 2, 8),
        item("coal", 7, 2, 7), item("leather", 5, 1, 3), item("gunpowder", 5, 1, 4), item("dried_kelp", 5, 2, 6), item("glass_bottle", 4, 1, 3),
        item("gold_ingot", 4, 1, 3), item("bucket", 3), item("compass", 2), item("iron_pickaxe", 2), item("diamond", 1, 1, 2)]}]})
write("data/windcatcher_villages/loot_table/chests/quarry_cache.json", {"type": "minecraft:chest", "pools": [{
    "rolls": {"type": "minecraft:uniform", "min": 5, "max": 9}, "bonus_rolls": 0, "entries": [
        item("raw_iron", 9, 4, 12), item("raw_copper", 9, 6, 18), item("raw_gold", 6, 2, 8), item("coal", 8, 6, 16), item("redstone", 6, 4, 14),
        item("rail", 5, 4, 16), item("powered_rail", 3, 2, 6), item("tnt", 4, 1, 4), item("iron_pickaxe", 4), item("diamond", 3, 1, 3),
        item("diamond_pickaxe", 1), item("bread", 5, 1, 4)]}]})
write("data/windcatcher_villages/loot_table/chests/village_store.json", {"type": "minecraft:chest", "pools": [{
    "rolls": {"type": "minecraft:uniform", "min": 3, "max": 7}, "bonus_rolls": 0, "entries": [
        item("bread", 10, 1, 4), item("clay_ball", 8, 2, 6), item("brown_mushroom", 8, 1, 5), item("string", 6, 1, 4),
        item("copper_ingot", 6, 1, 5), item("emerald", 4, 1, 3), item("lantern", 3), item("iron_ingot", 3, 1, 3), item("spyglass", 1)]}]})
write("pack.mcmeta", {"pack": {"description": "Windcatcher Villages", "pack_format": 48}})
