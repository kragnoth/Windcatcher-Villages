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

def own(name, weight=1, props=None):
    """A block of this mod."""
    return {"state": {"Name": "windcatcher_villages:" + name, **({"Properties": props} if props else {})}, "weight": weight}
def mix(**weights):
    return [own(n, w) for n, w in weights.items()]

def ring(kind, lo, hi, near, far):
    return {"kind": kind, "min": lo, "max": hi, "near": near, "far": far}

BEDS = ["white_bed", "orange_bed", "red_bed", "cyan_bed"]
JOBS = ["loom", "cartography_table", "stonecutter", "composter", "smoker", "fletching_table", "lectern", "cauldron"]

clay = {
    "wall": [st("terracotta")],
    "texture": [own("clay_shingles", 5), st("packed_mud", 2), st("mud_bricks", 2)],
    "crown": [own("clay_shingles", 5), st("mud_bricks", 1)],
    "crown_stair": [st("mud_brick_stairs")],
    "grille": [st("waxed_copper_grate")], "sill": [st("spruce_slab")],
    "cloth_awning": mix(white_awning=1, orange_awning=1, cyan_awning=1, red_awning=1),
    "rug": mix(cowhide_rug=2, burlap_cloth=1),
    "clay_up": mix(clay_pots=5, jars=4, burlap_sack=2, burlap_sacks=1, wicker_basket=2, produce_basket=2, open_barrel=1, glazed_pots=3, book_stack=1, cooking_pot=1, pots_and_pans=1, gourds=1, coiled_rope=1),
    "clay_wall": mix(small_shelf=6, posters=2, hanging_knives=1, wall_map=1, book_shelf=2),
    "clay_down": mix(hanging_sausages=1, hanging_gourds=2),
    "yard_up": mix(clay_pots=5, clay_pot=2, glazed_pots=3, burlap_sacks=1, wicker_basket=1, cattle_skull=1, open_barrel=1),
    "sill_up": mix(clay_pot=1),
    "goods_up": mix(produce_basket=3, jars=2, glazed_pots=2, wrapped_meat=1, gourds=2, honey_jars=1),
    "stall_wood": [st("spruce_planks")], "stall_post": [st("spruce_fence")], "stall_counter": [st("stripped_spruce_log", axis="x")],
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
OWN = {f.stem for f in (ROOT / "assets/windcatcher_villages/blockstates").glob("*.json")}
def rr(modded, fallback, weight=1, props=None, **vanilla):
    """A Rust & Rebar block, or the vanilla one when that mod is missing."""
    e = own(fallback, weight) if fallback in OWN else st(fallback, weight, **vanilla)
    e["prefer"] = {"Name": "rustandrebar:" + modded, **({"Properties": props} if props else {})}
    return e

waste = {
    "stack": [rr("sooty_brick", "deepslate_bricks", 5), rr("sooty_brick", "cracked_deepslate_bricks", 2), rr("firebrick", "polished_blackstone_bricks", 1)],
    "floor": [rr("weathered_concrete", "stone", 4), rr("rebar_concrete", "andesite", 1), st("gravel")],
    "concrete": [rr("weathered_concrete", "light_gray_concrete", 5), rr("rebar_concrete", "andesite", 2), rr("breeze_block", "stone", 1), rr("breeze_screen_block", "tuff_bricks", 1)],
    "stripe": [rr("red_oxide_plating", "orange_terracotta", 3), rr("weathered_concrete", "light_gray_concrete", 1)],
    "column": [rr("rusted_girder", "polished_deepslate", props={"axis": "y"})],
    "leg": [rr("rusted_girder", "polished_deepslate", props={"axis": "y"})],
    "core": [rr("riveted_rusted_plating", "chiseled_deepslate", 3), rr("rusted_plating", "polished_deepslate", 1)],
    "plate": [rr("riveted_rusted_plating", "rusted_corrugated_metal", 2), rr("salvaged_steel_planks", "polished_deepslate", 1)],
    "step": [rr("tread_plate", "weathered_cut_copper", 3), rr("rusted_plating", "exposed_cut_copper", 1)],
    "hull": [rr("corrugated_rusted_metal", "rusted_corrugated_metal", 4), rr("rust_through_plating", "rusted_metal_grate", 1), rr("industrial_blue_plating", "blue_corrugated_metal", 1), rr("rusted_casing", "corrugated_metal", 1)],
    "rebar": [rr("rebar_bundle", "iron_bars", 2, {"axis": "y"}), rr("rebar_cage", "iron_bars", 1)],
    "lattice": [rr("rusted_bars", "iron_bars", 2), rr("rusted_truss", "iron_bars", 1)],
    "window": [rr("broken_factory_window", "iron_bars", 2), rr("steel_factory_window", "gray_stained_glass_pane", 3)],
    "pipe": [rr("rusted_pipe", "polished_basalt", axis="y")],
    # Both mods have the same container steel, so ours stands in when Rust & Rebar is missing.
    "container": [rr(f"{c}_container_wall", f"{c}_container_wall") for c in ("red", "blue", "green")],
    "container_door": [rr(f"{c}_container_doors", f"{c}_container_doors") for c in ("red", "blue", "green")],
    "footing": [rr("girder_base_plate", "chiseled_deepslate")],
    "concrete_low": [rr("weathered_concrete", "tuff_bricks", 3), rr("breeze_block", "cobbled_deepslate", 2), rr("rebar_concrete", "stone", 1)],
    "beam": [rr("salvaged_steel_block", "polished_basalt", props={"axis": "x"}, axis="x")],
    "joist": [rr("rusted_beam", "stripped_spruce_log", props={"axis": "x"}, axis="x")],
    "splay": [rr("weathered_concrete_stairs", "andesite_stairs", props={"half": "top"}, half="top")],
    "siding_low": [rr("corrugated_rusted_metal", "rusted_corrugated_metal", 2), rr("breeze_block", "corrugated_metal", 1)],
    "trim_light": [rr("weathered_concrete", "white_concrete")],
    "lip": [rr("rusted_hatch", "mangrove_trapdoor")],
    "hazard_block": [rr("hazard_plating", "yellow_terracotta")],
    "roller_door": mix(roller_door=1), "roller_box": mix(roller_box=1), "pump": mix(fuel_pump=1), "pump_head": mix(fuel_pump_head=1),
    "tyres_up": mix(tyre_stack=4, tyre=1), "tyre_wall": mix(wheel=1), "board_wall": mix(tool_board=1), "chest_up": mix(tool_chest=1),
    "jamb": [st("yellow_concrete")], "jamb_dark": [st("black_concrete")], "roof_deck": [rr("corrugated_rusted_metal", "corrugated_metal")],
    "lift": [rr("salvaged_steel_block", "blue_corrugated_metal", props={"axis": "y"})], "cab": [st("gray_stained_glass")], "headlamp_wall": [rr("caged_lamp", "birch_button", face="wall")],
    "car": [rr("industrial_blue_plating", "blue_corrugated_metal"), rr("olive_drab_plating", "green_corrugated_metal"), rr("red_oxide_plating", "red_corrugated_metal")],
    # Real oil wherever a mod has some, so it can be pumped.
    "oil": [{**own("tar"), "prefer": [{"Name": f"{m}:crude_oil"} for m in ("slagworks", "create_minamalism_extras", "tfmg")]}],
    "well_head": [{**own("rusted_corrugated_metal"), "prefer": [{"Name": "create_minamalism_extras:well_head"}, {"Name": "slagworks:wellhead"}]}],
    # The oil rig, in our own copies of the Rust & Rebar steel, so it looks the same with or without that mod.
    "rig_hull": [own(n) for n in ("sooty_plating", "deep_rusted_plating", "rusted_plating", "worn_plating", "riveted_steel_plating")],
    "rig_girder_x": [own("rusted_girder", props={"axis": "x"})], "rig_girder_y": [own("rusted_girder", props={"axis": "y"})], "rig_girder_z": [own("rusted_girder", props={"axis": "z"})],
    "rig_steel_x": [own("steel_girder", props={"axis": "x"})], "rig_steel_y": [own("steel_girder", props={"axis": "y"})], "rig_steel_z": [own("steel_girder", props={"axis": "z"})],
    "rig_jib_x": [own("yellow_girder", props={"axis": "x"})], "rig_jib_y": [own("yellow_girder", props={"axis": "y"})], "rig_jib_z": [own("yellow_girder", props={"axis": "z"})],
    "rig_pipe_x": [own("steel_pipe", props={"axis": "x"})], "rig_pipe_y": [own("steel_pipe", props={"axis": "y"})], "rig_pipe_z": [own("steel_pipe", props={"axis": "z"})],
    "rig_strut": mix(steel_strut=1), "rig_jib_strut": mix(yellow_strut=1), "rig_brace": mix(steel_bracing=1), "rig_cross": mix(steel_cross_bracing=1), "rig_lattice": mix(steel_lattice=1), "rig_rail": mix(steel_guardrail=1), "rig_hook": mix(crane_hook=1), "rig_lamp_up": mix(warning_lamp=1), "rig_rungs_wall": mix(rung_ladder=1),
    "rig_deck": mix(tread_plate=1), "rig_trim": mix(red_oxide_plating=1), "rig_hazard": mix(hazard_plating=1), "rig_concrete": mix(weathered_concrete=1), "rig_white": mix(white_painted_plating=1), "rig_yellow": mix(yellow_painted_plating=1), "rig_green": mix(green_deck_plate=1),
    "ship_hull": mix(industrial_blue_plating=1), "ship_trim": mix(industrial_blue_plating=1), "helm": [st("grindstone", face="floor", facing="east")],
    "insulator_y": [own("ceramic_insulator", props={"axis": "y"})], "wire_y": [own("power_cable", props={"axis": "y"})],
    # Masonry of the older ruins, one block per tone: the code lays them in broad patches.
    "old_brick": [st("bricks"), st("nether_bricks"), st("deepslate_bricks")], "old_concrete": [own(n) for n in ("weathered_concrete", "rebar_concrete", "breeze_block")], "tin_deck": mix(corrugated_metal=1),
    "hotel_concrete": [own("bleached_concrete")], "hotel_plaster": [own("cream_plaster")], "hotel_plaster_worn": [own("peeling_plaster")],
    "hotel_brick": [own("plaster_brick")], "hotel_rubble": [st("gravel", 2), st("cobblestone", 1), own("rebar_concrete", 1)], "hotel_glass": [st("glass_pane")],
    "hotel_sill": [st("smooth_stone_slab", type="top")], "hotel_cap": [st("smooth_stone_slab", type="bottom")], "hotel_bracket": [st("andesite_stairs", half="top")],
    "hotel_name": [own("red_oxide_plating")], "hotel_room": [own("faded_blue_plaster"), own("cream_plaster"), own("faded_green_plaster"), own("cream_plaster")],
    "hotel_tank": [st("spruce_planks", 3), st("stripped_spruce_wood", 1)], "hotel_tank_iron": [own("deep_rusted_plating")], "hotel_bush": [st("dead_bush")],
    "rig_chain": [st("chain", axis="y")], "oily": [st("black_terracotta", 5), st("coal_block", 1)], "rig_ground_edge": [st("coarse_dirt")], "rig_ground": [st("gravel"), st("coarse_dirt")],
    "boat": mix(orange_hull=1), "boat_side": mix(orange_hull_stairs=1), "boat_roof": [own("orange_hull_slab", props={"type": "bottom"})], "boat_keel": mix(white_hull=1), "boat_bilge": [own("white_hull_stairs", props={"half": "top"})], "boat_glass": [st("gray_stained_glass")],
    "stack_iron": [own("riveted_smokestack", props={"lit": "true"})], "stack_brick": [own("brick_smokestack", props={"lit": "true"})],
    "tar": mix(tar=1), "jet": mix(oil_jet=1), "spray": mix(oil_spray=1), "scorch": [st("black_terracotta", 2), st("gravel", 2), st("coarse_dirt", 2), st("coal_block", 1)],
    "copper": [st("waxed_weathered_copper", 4), st("waxed_oxidized_copper", 3), st("waxed_exposed_copper", 1)], "wheel_rim": [rr("red_oxide_plating", "red_corrugated_metal")],
    "brace": [rr("rusted_beam", "polished_deepslate", props={"axis": "y"})], "rail": [rr("rusted_bars", "iron_bars")], "cable": [rr("rusted_bars", "iron_bars")],
    "pipe_x": [rr("rusted_pipe", "polished_basalt", props={"axis": "x"}, axis="x")], "pipe_z": [rr("rusted_pipe", "polished_basalt", props={"axis": "z"}, axis="z")],
    "tank_white": [st("white_concrete", 6), st("light_gray_concrete", 1)],
    "tin_roof": mix(rusted_metal_roofing=1), "burlap_awning": mix(burlap_awning=1), "rug_up": mix(cowhide_rug=1, burlap_cloth=1),
    "roof_up": [own("burlap_sacks", 1), own("coiled_rope", 1), rr("wooden_pallet", "open_barrel", 2), rr("rusted_steel_crate", "burlap_sacks", 1), rr("amber_beacon", "coiled_rope", 1)],
    "goods_up": mix(jars=2, wrapped_meat=2, gold_coins=1, pots_and_pans=1),
    "kitchen_up": mix(cooking_pot=2, cutting_board=1, pots_and_pans=1, wooden_bowl=1),
    "waste_up": [own("tyre", 2), own("scattered_papers", 3), own("burlap_sacks", 2), own("burlap_sack", 2), own("open_barrel", 1), own("coiled_rope", 2), own("jars", 1), own("cattle_skull", 1), own("paper_stack", 1),
                 rr("gas_cylinders", "open_barrel", 2, {"count": "3"}), rr("wooden_pallet", "burlap_sacks", 2, {"count": "2"}), rr("rusted_drum", "open_barrel", 2, {"axis": "y"}),
                 rr("wire_mesh_crate", "jars", 1), rr("weathered_wooden_crate", "wicker_basket", 1), rr("tar_leaking_drum", "coiled_rope", 1), rr("oil_puddle", "scattered_papers", 1)],
    "waste_wall": [own("posters", 4), own("small_shelf", 3), own("hanging_knives", 1), own("wall_map", 1), rr("sign_no_entry", "posters", 1), rr("sign_danger", "posters", 1)],
    "waste_down": [rr("hanging_bulb", "copper_light")],
    "office_up": [own("scattered_papers", 6), own("paper_stack", 2), own("books", 2), own("book_stack", 2), rr("gas_cylinders", "burlap_sacks", 1, {"count": "2"}), rr("rusted_steel_crate", "open_barrel", 1)],
    "office_wall": [own("posters", 4), own("book_shelf", 3), own("wall_map", 1), rr("sign_high_voltage", "posters", 1)],
    "office_down": [rr("hanging_bulb", "copper_light")],
    "garage_up": [own("tyre_stack", 3), own("tool_chest", 2), rr("gas_cylinders", "open_barrel", 3, {"count": "4"}), rr("tar_leaking_drum", "coiled_rope", 2), rr("rusted_drum", "open_barrel", 2, {"axis": "y"}), rr("wire_mesh_crate", "jars", 2), own("scattered_papers", 2), rr("oil_puddle", "scattered_papers", 2), own("coiled_rope", 1)],
    "garage_wall": [own("tool_board", 4), own("hanging_knives", 3), own("small_shelf", 3), own("posters", 2), rr("sign_flammable", "posters", 1)],
    "garage_down": [rr("crane_hook", "copper_light", 1), rr("hanging_bulb", "copper_light", 1)],
    "strip_down": [rr("fluorescent_batten", "copper_light", props={"axis": "x"})],
    "bulb_down": [rr("hanging_bulb", "copper_light")],
    "sign_wall": [rr("sign_danger", "posters"), rr("sign_no_entry", "posters"), rr("sign_high_voltage", "posters"), rr("sign_flammable", "posters")],
    "hazard_up": [rr("bund_wall", "stone_brick_wall")],
    "wire_up": [rr("barbed_wire", "iron_bars")],
    "spill_up": [rr("oil_puddle", "scattered_papers")],
    "rubble": [rr("weathered_concrete", "cobblestone", 3), st("gravel", 3), rr("rebar_concrete", "andesite", 1), rr("rusted_plating", "brown_terracotta", 1)],
    "asphalt": [st("gray_concrete", 14), st("cyan_terracotta", 2), st("cobbled_deepslate", 1)],
    "slab": [rr("weathered_concrete", "light_gray_concrete", 4), rr("rebar_concrete", "andesite", 1)],
    "yard": [st("packed_mud", 3), st("coarse_dirt", 3), rr("weathered_concrete", "andesite", 1)],
    "siding": [own("corrugated_metal", 6), rr("corrugated_rusted_metal", "rusted_corrugated_metal", 1)],
    "trim": [rr("red_oxide_plating", "red_corrugated_metal", 6), rr("rusted_plating", "rusted_corrugated_metal", 1)],
    "fence": [rr("chain_link_fence", "iron_bars")],
    "cactus_skin": [st("green_concrete", 5), st("lime_terracotta", 1)], "eye": [st("black_concrete")], "hat": [st("brown_wool")], "hat_band": [st("red_wool")],
    "dough": [st("honeycomb_block", 3), st("yellow_terracotta", 1)], "icing": [st("pink_concrete")], "sprinkle": [st("yellow_wool"), st("light_blue_wool"), st("white_wool"), st("lime_wool")],
    "bone_long": [st("bone_block", axis="x")], "bone_side": [st("bone_block", axis="z")], "bone_up": [st("bone_block", axis="y")],
    "sign_board": [rr("rusted_plating", "brown_terracotta", 1), rr("riveted_rusted_plating", "brown_terracotta", 1)],
    "sign_mark": [st("yellow_concrete")],
    "dish": [st("smooth_quartz")],
    "pole": [st("spruce_fence")],
    "awning": [st("brown_wool", 1), st("orange_wool", 3), st("white_wool", 2)],
    "crate": [rr("rotting_wooden_crate", "spruce_planks", 2), rr("weathered_wooden_crate", "stripped_spruce_wood", 2), rr("rusted_steel_crate", "rusted_corrugated_metal", 1)],
    "drum": [rr("rusted_drum", "cauldron", props={"axis": "y"})],
    # Attached blocks: the code sets which way they face, these pick what suits a ceiling, a wall or the ground.
    "lamp_down": [rr("caged_lamp", "lantern", hanging="true")],
    "lamp_up": [rr("caged_lamp", "lantern")],
    "lamp_wall": [rr("caged_lamp", "wall_torch", 2), rr("sodium_floodlight", "wall_torch", 1)],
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
spread("windcatcher_village", 731904423)
biomes("windcatcher_village", "minecraft:desert", "minecraft:badlands", {"id": "#banded_basins:is_basin", "required": False})

RUINS = {"leaning_stack": "waste_stack", "gutted_tower": "waste_tower", "relay_mast": "waste_mast", "lost_pumping_station": "waste_pump", "stranded_rig": "waste_rig", "stranded_ship": "waste_ship"}
WRECKS = {"lost_containers": "waste_container", "scrap_heap": "waste_scrap", "roadside_oddity": "waste_oddity", "oil_seep": "waste_seep"}
STOPS = {"roadside_garage": "waste_garage", "trader_camp": "waste_camp", "oil_spout": "waste_spout"}
YARD = {"roadside_garage": [ring("waste_container", 0, 1, 27, 34), ring("waste_scrap", 1, 2, 26, 34)]}
for name, kind in {**RUINS, **WRECKS, **STOPS}.items():
    village(name, kind, YARD.get(name, []), waste, False, 0, where="wasteland")
biomes("wasteland", "minecraft:desert", "minecraft:badlands", *({"id": "banded_basins:" + b, "required": False}
       for b in ("tan_basin", "cream_dunes", "ember_flats", "sage_steppe", "blighted_waste")))

# The big ones find room less often. Where one does not fit, the game tries another of the set, so nothing is lost.
BIG = {"stranded_rig": 2, "stranded_ship": 2}
def scatter(name, members, spacing, separation, salt, clear):
    write(f"data/windcatcher_villages/worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"windcatcher_villages:{m}", "weight": BIG.get(m, 1)} for m in members],
        "placement": {"type": "windcatcher_villages:clear_spread", "spacing": spacing, "separation": separation, "salt": salt,
                      "keep_clear": [{"set": s, "chunks": n} for s, n in clear.items()]}})
VILLAGES = {"minecraft:villages": 7, "windcatcher_villages:windcatcher_village": 6}
# Ruins make room for the power line, not the other way round, or most of it would be missing.
scatter("wasteland_landmarks", RUINS, 18, 8, 548120377, {**VILLAGES, "windcatcher_villages:open_quarry": 7, "windcatcher_villages:power_line": 4})
write("data/windcatcher_villages/worldgen/structure/open_quarry.json", {
    "type": "windcatcher_villages:quarry", "biomes": "#windcatcher_villages:has_structure/wasteland", "spawn_overrides": {},
    "step": "surface_structures", "terrain_adaptation": "none", "max_depth": 70, "max_slope": 22, "palette": pit})
# The pit reaches down to where trial chambers lie.
scatter("open_quarry", ["open_quarry"], 64, 28, 390417755, {"minecraft:villages": 9, "windcatcher_villages:windcatcher_village": 9, "minecraft:trial_chambers": 9})
NEAR = {**VILLAGES, "windcatcher_villages:open_quarry": 7, "windcatcher_villages:wasteland_landmarks": 3}
# A line of dead pylons right across the country, with a substation here and there.
for name, kind in {"dead_pylon": "waste_pylon", "substation": "waste_substation"}.items():
    write(f"data/windcatcher_villages/worldgen/structure/{name}.json", {
        "type": "windcatcher_villages:power_line", "biomes": "#windcatcher_villages:has_structure/wasteland", "spawn_overrides": {},
        "step": "surface_structures", "terrain_adaptation": "none", "kind": kind, "max_slope": 7 if kind == "waste_substation" else 12, "palette": waste})
write("data/windcatcher_villages/worldgen/structure_set/power_line.json", {
    "structures": [{"structure": f"windcatcher_villages:{m}", "weight": 1} for m in ("dead_pylon", "substation")],
    "placement": {"type": "windcatcher_villages:line", "salt": 73019442,
                  "keep_clear": [{"set": s, "chunks": n} for s, n in {"minecraft:villages": 5, "windcatcher_villages:windcatcher_village": 5, "windcatcher_villages:open_quarry": 6}.items()]}})
NEAR["windcatcher_villages:power_line"] = 3
scatter("wasteland_stops", STOPS, 22, 9, 66120943, NEAR)
scatter("wasteland_wrecks", WRECKS, 8, 4, 1907745120, {**NEAR, "windcatcher_villages:wasteland_landmarks": 5, "windcatcher_villages:wasteland_stops": 4})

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
        item("bread", 10, 1, 4), item("clay_ball", 8, 2, 6), item("dried_kelp", 6, 1, 5), item("string", 6, 1, 4),
        item("copper_ingot", 6, 1, 5), item("emerald", 4, 1, 3), item("lantern", 3), item("iron_ingot", 3, 1, 3), item("spyglass", 1)]}]})
write("pack.mcmeta", {"pack": {"description": "Windcatcher Villages", "pack_format": 48}})
