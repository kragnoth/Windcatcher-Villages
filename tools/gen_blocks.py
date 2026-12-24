#!/usr/bin/env python3
"""Writes models, pictures, names, drops and tags for our decoration blocks.
Most come from Dusty Decorations (MIT, see DUSTY_DECORATIONS_LICENSE.txt in the jar); the clay shingles and painted sheet metal are ours, and the shipping containers
come from Rust & Rebar.
usage: gen_blocks.py <folder of a Dusty Decorations checkout, 1.21.1> <folder of the Rust & Rebar sources>     The block list must match build/Decor.java."""
import json, pathlib, sys, shutil, numpy as np
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"; ID = "windcatcher_villages"
D = pathlib.Path(sys.argv[1]) / "common/src/main"; ROOTS = [D / "resources/assets/dustydecorations", D / "generated/resources/assets/dustydecorations"]
# ours: the Dusty models it picks from at random. A trailing * means every number that exists.
FACING = {
    "scattered_papers": ["scattered_papers_*"], "gold_coins": ["scattered_gold_coins_*"], "cowhide_rug": ["cowhide_rug_*"], "paper_stack": ["paper_stack"],
    "book_stack": ["book_stack_*"], "books": ["books_*"], "jars": ["jars_*"], "burlap_sack": ["burlap_sack_2", "burlap_sack_1"], "burlap_sacks": ["burlap_sack_3"],
    "coiled_rope": ["coiled_rope"], "wicker_basket": ["wicker_basket"], "fish_basket": ["cod_wicker_basket", "salmon_wicker_basket"],
    "produce_basket": ["potato_wicker_basket", "carrot_wicker_basket", "apple_wicker_basket"], "wooden_bowl": ["decorative_bowl"],
    "cutting_board": ["knife_and_cutting_board"], "pots_and_pans": ["pots_and_pans_2", "pots_and_pans_3"], "cooking_pot": ["big_cooking_pot"],
    "open_barrel": ["empty_barrel"], "clay_pot": ["ceramic_pot_1"], "clay_pots": ["ceramic_pot_2", "ceramic_pot_3", "ceramic_pot_4"], "glazed_pots": ["glazed_ceramic_pot_2", "glazed_ceramic_pot_3"],
    "cattle_skull": ["bovine_skull"], "wrapped_meat": ["wrapped_meat_2", "wrapped_meat_3"], "gourds": ["gourd_1", "gourd_2", "gourd_3"], "honey_jars": ["honey_jar_2", "honey_jar_3"], "old_globe": ["vintage_globe"],
    "posters": ["posters_*"], "small_shelf": ["cluttered_small_shelf_1", "cluttered_small_shelf_2", "cluttered_small_shelf_3", "cluttered_small_shelf_4", "cluttered_small_shelf_5"], "book_shelf": ["small_bookshelf_*"],
    "hanging_knives": ["hanging_knives"], "crossed_oars": ["displayed_oars"], "string_lights": ["fairy_lights"],
    "hanging_sausages": ["hanging_sausages"], "hanging_gourds": ["hanging_gourds"], "hanging_fish": ["hanging_cod", "hanging_salmon"],
    "burlap_awning": ["burlap_awning"], "white_awning": ["white_wool_awning"], "red_awning": ["red_wool_awning"], "orange_awning": ["orange_wool_awning"], "cyan_awning": ["cyan_wool_awning"], "brown_awning": ["brown_wool_awning"],
    "metal_roofing": ["corrugated_metal_roofing"], "rusted_metal_roofing": ["rusted_corrugated_metal_roofing"], "plank_shelf": ["spruce_large_shelf"],
    "copper_light": ["shoddy_copper_light_on"], "burlap_cloth": ["burlap_carpet"]}
WALLED = {"fishing_lures": "fishing_lures", "wall_map": "treasure_map"}   # turned upright by the block state
CUBES = {"corrugated_metal": "corrugated_metal_block", "rusted_corrugated_metal": "rusted_corrugated_metal_block", "rusted_metal_grate": "rusted_corrugated_metal_grate"}
PAINT = {"red_corrugated_metal": (124, 54, 46), "blue_corrugated_metal": (72, 92, 104), "green_corrugated_metal": (86, 96, 68)}
NAMES = {"gold_coins": "Scattered Gold Coins", "corrugated_metal": "Corrugated Metal", "string_lights": "String Lights"}
seen, tex = set(), set()

def read(rel):
    for r in ROOTS:
        if (r / rel).exists(): return r / rel
def put(rel, data):
    f = OUT / rel; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps(data, indent=1) + "\n")
def ours(s): return s.replace("dustydecorations:", ID + ":")
def picture(ref):
    p = ref.split(":")[1]
    if p in tex: return
    tex.add(p); src = read(f"textures/{p}.png"); f = OUT / f"assets/{ID}/textures/{p}.png"; f.parent.mkdir(parents=True, exist_ok=True); shutil.copy(src, f)
    if src.with_suffix(".png.mcmeta").exists(): shutil.copy(src.with_suffix(".png.mcmeta"), f.with_suffix(".png.mcmeta"))
def model(name):
    """Copies a block model with its parents and pictures."""
    if name in seen: return
    seen.add(name); src = read(f"models/block/{name}.json"); d = json.loads(src.read_text()); d.pop("groups", None); d.pop("credit", None)
    if d.get("parent", "").startswith("dustydecorations:"): model(d["parent"].split("/")[-1])
    for v in d.get("textures", {}).values():
        if v.startswith("dustydecorations:"): picture(v)
    put(f"assets/{ID}/models/block/{name}.json", json.loads(ours(json.dumps(d))))
def every(names):
    for n in names:
        if n.endswith("*"):
            i = 0
            while read(f"models/block/{n[:-1]}{i}.json"): yield f"{n[:-1]}{i}"; i += 1
        else: yield n
def item(name, like, dusty=None):
    src = read(f"models/item/{dusty}.json") if dusty else None; d = json.loads(src.read_text()) if src else {"parent": f"{ID}:block/{like}"}
    for v in d.get("textures", {}).values():
        if v.startswith("dustydecorations:"): picture(v)
    if d["parent"].startswith("dustydecorations:"): d = {"parent": f"{ID}:block/{like}"}
    put(f"assets/{ID}/models/item/{name}.json", json.loads(ours(json.dumps(d))))
    put(f"assets/{ID}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:item/{name}"}})
    put(f"data/{ID}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
def cube(name, picture_name):
    put(f"assets/{ID}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{ID}:block/{picture_name}"}})
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": {"": {"model": f"{ID}:block/{name}"}}}); item(name, name)

TURN = {"north": 0, "east": 90, "south": 180, "west": 270}
for name, models in FACING.items():
    models = list(every(models)); [model(m) for m in models]
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": {f"facing={f}": [{"model": f"{ID}:block/{m}", **({"y": y} if y else {})} for m in models] for f, y in TURN.items()}})
    item(name, models[0], models[0].rstrip("0123456789").rstrip("_"))
for name, dusty in WALLED.items():
    d = json.loads(read(f"blockstates/{dusty}.json").read_text())["variants"]; v = {}
    for f in TURN:
        v[f"facing={f}"] = [{**e, "model": ours(e["model"])} for k, e in d.items() if f"face=wall,facing={f}" in k and "waterlogged=true" not in k]
        for e in v[f"facing={f}"]: model(e["model"].split("/")[-1])
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": v}); item(name, v["facing=north"][0]["model"].split("/")[-1], dusty)
for name, dusty in CUBES.items():
    if name == "rusted_metal_grate": model(dusty); put(f"assets/{ID}/blockstates/{name}.json", {"variants": {"": {"model": f"{ID}:block/{dusty}"}}}); item(name, dusty)
    else: picture(f"x:block/{dusty}"); cube(name, dusty)
def dull(px, keep): grey = px.mean(axis=2, keepdims=True); return grey + (px - grey) * keep
# Plain sheet covers whole walls, so its ribs are softened.
f = OUT / f"assets/{ID}/textures/block/corrugated_metal_block.png"; im = np.asarray(Image.open(f).convert("RGBA")).astype(float); mid = im[..., :3].mean(axis=(0, 1)); im[..., :3] = mid + (im[..., :3] - mid) * .5 + 14; Image.fromarray(im.astype(np.uint8)).save(f)
# The rust is brighter than anything near it in a ruin, so tone it down wherever it shows.
for f in (OUT / f"assets/{ID}/textures/block").glob("rusted_corrugated*.png"):
    im = np.asarray(Image.open(f).convert("RGBA")).astype(float); im[..., :3] = dull(im[..., :3], .5) * .84; Image.fromarray(im.astype(np.uint8)).save(f)
def paint(px, name): f = OUT / f"assets/{ID}/textures/block/{name}.png"; Image.fromarray(np.clip(px, 0, 255).astype(np.uint8)).save(f)
base = np.asarray(Image.open(read("textures/block/corrugated_metal_block.png")).convert("RGB")).astype(float)[:16, :16]
rust = np.asarray(Image.open(read("textures/block/rusted_corrugated_metal_block.png")).convert("RGB")).astype(float)[:16, :16]
for k, (name, c) in enumerate(PAINT.items()):
    light = base.mean(axis=2, keepdims=True); px = np.array(c) * (light / light.mean()) ** 0.6; px = dull(px, .85)
    # A few chips of rust, thickest at the bottom edge.
    chip = np.random.default_rng(k + 4).random((16, 16)) < np.linspace(0, .16, 16)[:, None]; px[chip] = dull(rust, .5)[chip] * .84; paint(px, name); cube(name, name)
# Clay shingles: four staggered rows of rounded tiles in the tones of plain terracotta.
rng = np.random.default_rng(8); px = np.zeros((16, 16, 3)); clay = np.array((152, 94, 68.))
for row in range(4):
    for col in range(-1, 3):
        x0 = col * 8 + (4 if row % 2 else 0); tone = rng.integers(-7, 8)
        for y in range(4):
            for x in range(8):
                X = x0 + x
                if not 0 <= X < 16: continue
                edge = x == 7 or y == 3 and x in (0, 6); px[row * 4 + y, X] = clay + tone + (11 if y == 0 else 4 if y == 1 else -4 if y == 2 else -13) - (15 if edge else 0) + rng.integers(-2, 3)
paint(px, "clay_shingles"); cube("clay_shingles", "clay_shingles")
# Shipping containers. The steel picture spans 8 x 8 blocks, so each block shows one of a few cuttings of it;
# rails and posts are thin strips along every edge that has no more container next to it.
from shot import turn, VEC
RR = pathlib.Path(sys.argv[2]) / "src/main/resources/assets/rustandrebar"; COLOURS = ("red", "blue", "green"); CUTS = [(4, 6), (10, 8), (2, 12), (12, 2), (6, 4), (8, 12)]
for t in ["rusted_flange", *(f"{c}_container{k}" for c in COLOURS for k in ("", "_ct", "_door"))]: shutil.copy(RR / f"textures/block/{t}.png", OUT / f"assets/{ID}/textures/block/{t}.png")
B = f"{ID}:block/"
for i, (u, v) in enumerate(CUTS):
    put(f"assets/{ID}/models/block/container_cut_{i}.json", {"parent": "minecraft:block/block", "textures": {"particle": "#w"}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16],
        "faces": {s: {"texture": "#w", "uv": [u, v, u + 2, v + 2], "cullface": s} for s in VEC}}]})
put(f"assets/{ID}/models/block/container_rail.json", {"parent": "minecraft:block/block", "elements": [{"from": [0, 13, -0.02], "to": [16, 16, -0.02], "faces": {"north": {"texture": "#ct", "uv": [4, 0, 8, 0.75], "cullface": "north"}}}]})
put(f"assets/{ID}/models/block/container_post.json", {"parent": "minecraft:block/block", "elements": [{"from": [0, 0, -0.04], "to": [3, 16, -0.04], "faces": {"north": {"texture": "#ct", "uv": [12, 1, 12.75, 3], "cullface": "north"}}}]})
strips = []
for face in VEC:
    for edge in VEC:
        if abs(np.dot(VEC[face], VEC[edge])): continue
        for kind, along in (("post", "west"), ("rail", "up")):
            spin = next(((x, y) for x in (0, 90, 180, 270) for y in (0, 90, 180, 270) if all(np.allclose(turn(turn(np.array([VEC[a]], float), "x", -x, (0, 0, 0)), "y", -y, (0, 0, 0))[0], VEC[b]) for a, b in (("north", face), (along, edge)))), None)
            if spin: strips.append((edge, kind, spin)); break
        else: raise SystemExit(f"no turn for {face} {edge}")
flange = json.loads((RR / "models/block/red_container_doors.json").read_text())["elements"]
for c in COLOURS:
    for i in range(len(CUTS)): put(f"assets/{ID}/models/block/{c}_container_{i}.json", {"parent": B + f"container_cut_{i}", "textures": {"w": B + c + "_container"}})
    for kind in ("rail", "post"): put(f"assets/{ID}/models/block/{c}_container_{kind}.json", {"parent": B + f"container_{kind}", "render_type": "minecraft:cutout", "textures": {"ct": B + c + "_container_ct"}})
    frame = [{"when": {edge: "false"}, "apply": {"model": B + f"{c}_container_{kind}", **({"x": x} if x else {}), **({"y": y} if y else {})}} for edge, kind, (x, y) in strips]
    put(f"assets/{ID}/blockstates/{c}_container_wall.json", {"multipart": [{"apply": [{"model": B + f"{c}_container_{i}"} for i in range(len(CUTS))]}, *frame]}); item(f"{c}_container_wall", f"{c}_container_0")
    parts = [e for e in flange if not any(f["texture"] == "#ct" for f in e["faces"].values())]
    for e in parts:
        for f in e["faces"].values():
            if f["texture"] == "#w": f["uv"] = [4, 6, 6, 8]
    put(f"assets/{ID}/models/block/{c}_container_doors.json", {"parent": "minecraft:block/block", "textures": {"particle": B + c + "_container_door", "w": B + c + "_container", "d": B + c + "_container_door", "g": B + "rusted_flange", "h": B + "rusted_flange"}, "elements": parts})
    put(f"assets/{ID}/blockstates/{c}_container_doors.json", {"multipart": [*({"when": {"facing": f}, "apply": {"model": B + f"{c}_container_doors", **({"y": y} if y else {})}} for f, y in TURN.items()), *frame]}); item(f"{c}_container_doors", f"{c}_container_doors")
# Garage things, all our own: tyres, a roller door, tool boards, a tool chest and a petrol pump.
def noisy(c, n=4): return np.array(c, float) + rng.integers(-n, n + 1, (16, 16, 1))
px = noisy((40, 40, 43), 3); px[:, ::3] -= 9; paint(px, "tyre_tread")
px = noisy((50, 50, 53), 3); px[::4] -= 10; paint(px, "tyre_side")
px = noisy((150, 150, 152)); px[4:12, 4:12] -= 45; px[6:10, 6:10] = (190, 190, 190); paint(px, "wheel_hub")
px = noisy((176, 178, 174), 3)
for y in range(0, 16, 4): px[y] += 16; px[y + 3] -= 46
paint(px, "roller_door"); px = noisy((120, 122, 120), 3); px[0] += 20; px[-1] -= 30; paint(px, "roller_box")
wood, steel, red, yellow, dark = (166, 134, 92), (196, 200, 204), (176, 48, 40), (214, 168, 44), (62, 58, 56)
BOARDS = [("..ss......s.....", ".s..s.....s..rr.", ".s........s..rr.", ".s..s.....s..rr.", "..ss.....sss..s.", "..ss.....sss..s.", "..ss......r...s.", "..ss......r...s.", "..ss......r...s.", ".s..s.....r.....", ".s..s.....r.....", "..ss............"),
          ("sssss...........", "sssss..ss..ss...", "..d.....ss.ss...", "..d......sss....", "..d.......s.....", "..d......yyy....", "..d.....yy.yy...", "..d.....y...y...", "..d.....y...y..s", "...............s", "ss.ss.ss.ss....s", "ss.ss.ss.ss....y")]
for i, rows in enumerate(BOARDS):
    px = noisy(wood, 5); px[1::3, 1::3] -= 40; px[0] = px[-1] = px[:, 0] = px[:, -1] = np.array((104, 78, 50))
    for y, r in enumerate(rows):
        for x, k in enumerate(r):
            if k != ".": px[y + 2, min(x, 15)] = {"s": steel, "r": red, "y": yellow, "d": dark}[k]; 
    paint(px, f"tool_board_{i}")
px = noisy((168, 44, 38), 5); paint(px, "tool_chest_side")
for y in (0, 4, 8, 12): px[y] -= 50; px[y + 2, 4:12] = steel
paint(px, "tool_chest_front")
px = noisy((186, 48, 40), 4); px[0] -= 30; px[3:13, 11:13] = dark; px[2:5, 10:14] = steel; px[7:10, 2:8] = (228, 226, 216); paint(px, "pump_front"); paint(noisy((164, 42, 36), 4), "pump_side")
px = noisy((226, 224, 214), 4); px[2:9, 3:13] = (34, 38, 36); px[4, 4:12:2] = px[6, 5:12:2] = (236, 206, 90); px[11:13, 4:12] = (186, 48, 40); paint(px, "pump_head_front"); paint(noisy((214, 212, 202), 4), "pump_head_side")
def box(f, t, tx, rot=None, **per): return {"from": f, "to": t, **({"rotation": {"origin": [8, 8, 8], "axis": rot[0], "angle": rot[1]}} if rot else {}), "faces": {s: {"texture": per.get(s, tx)} for s in VEC}}
def ring(axis, a, b, tx="#t"):
    """Eight thick segments: four straight ones, and the same four turned by half a right angle, a hair thinner so nothing flickers."""
    out = []
    for turned in (0, 45):
        k = .03 if turned else 0
        for lo, hi in (((4.7, 1), (11.3, 4.6)), ((4.7, 11.4), (11.3, 15)), ((1, 4.7), (4.6, 11.3)), ((11.4, 4.7), (15, 11.3))):
            f, t = ([lo[0], a + k, lo[1]], [hi[0], b - k, hi[1]]) if axis == "y" else ([lo[0], lo[1], a + k], [hi[0], hi[1], b - k])
            out.append(box(f, t, tx, (axis, turned) if turned else None, **({"up": "#s", "down": "#s"} if axis == "y" else {"north": "#s", "south": "#s"})))
    return out
T = {"t": B + "tyre_tread", "s": B + "tyre_side", "h": B + "wheel_hub", "particle": B + "tyre_side"}
MADE = {
    "tyre_stack": [({**T}, [e for i in range(3) for e in ring("y", i * 5, i * 5 + 4.7)])],
    "tyre": [({**T}, ring("y", 0, 4.7))],
    "wheel": [({**T}, ring("z", 11.5, 16) + [box([4, 4, 12.6], [12, 12, 15.9], "#h")])],
    "roller_door": [({"d": B + "roller_door", "particle": B + "roller_door"}, [box([0, 0, 12], [16, 16, 14], "#d")])],
    "roller_box": [({"d": B + "roller_box", "particle": B + "roller_box"}, [box([0, 2, 5], [16, 16, 16], "#d")])],
    "tool_board": [({"b": B + f"tool_board_{i}", "w": "minecraft:block/spruce_planks", "particle": B + f"tool_board_{i}"}, [box([0, 0, 15], [16, 16, 16], "#w", north="#b")]) for i in range(2)],
    "tool_chest": [({"f": B + "tool_chest_front", "s": B + "tool_chest_side", "particle": B + "tool_chest_side"}, [box([1, 1, 4], [15, 15, 16], "#s", north="#f"), box([2, 0, 5], [14, 1, 15], "#s")])],
    "fuel_pump": [({"f": B + "pump_front", "s": B + "pump_side", "particle": B + "pump_side"}, [box([2, 0, 4], [14, 16, 12], "#s", north="#f", south="#f")])],
    "fuel_pump_head": [({"f": B + "pump_head_front", "s": B + "pump_head_side", "particle": B + "pump_head_side"}, [box([2, 0, 4], [14, 14, 12], "#s", north="#f", south="#f"), box([1, 14, 3], [15, 16, 13], "#s")])]}
for name, looks in MADE.items():
    for i, (t, e) in enumerate(looks): put(f"assets/{ID}/models/block/{name}_{i}.json", {"parent": "minecraft:block/block", "textures": t, "elements": e})
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": {f"facing={f}": [{"model": B + f"{name}_{i}", **({"y": y} if y else {})} for i in range(len(looks))] for f, y in TURN.items()}}); item(name, f"{name}_0")
# Oil: still, shooting up and falling back. The last two move.
def moving(name, frames, ticks):
    Image.fromarray(np.concatenate(frames).astype(np.uint8)).save(OUT / f"assets/{ID}/textures/block/{name}.png"); put(f"assets/{ID}/textures/block/{name}.png.mcmeta", {"animation": {"frametime": ticks}})
yy, xx = np.mgrid[0:16, 0:16] * 2 * np.pi / 16
def sheen(k): v = np.sin(xx + np.sin(yy + k)) + np.sin(yy * 2 - xx + k); return np.clip(np.array((17, 15, 18)) + np.clip(v - .9, 0, 2)[..., None] * np.array((34, 26, 46)), 0, 255)
moving("tar", [sheen(i * 2 * np.pi / 8) for i in range(8)], 7); cube("tar", "tar")
streak = rng.integers(8, 34, (16, 16, 1)) + np.zeros((1, 1, 3)); streak = (streak + np.roll(streak, 1, 0) + np.roll(streak, 2, 0)) / 3; streak[:, ::5] += 16
moving("oil_jet", [np.roll(streak, -i * 2, 0) for i in range(8)], 1)
drop = np.zeros((16, 16, 4))
for x in range(16):
    for s in rng.choice(16, int(rng.integers(0, 3)), replace=False):
        for k in range(rng.integers(3, 7)): drop[(s + k) % 16, x] = (*(rng.integers(10, 34),) * 3, 255)
moving("oil_spray", [np.roll(drop, i * 2, 0) for i in range(8)], 2)
put(f"assets/{ID}/models/block/oil_jet.json", {"parent": "minecraft:block/block", "textures": {"o": B + "oil_jet", "particle": B + "oil_jet"}, "elements": [box([2, 0, 2], [14, 16, 14], "#o"), box([4, 0, 0], [12, 16, 16], "#o"), box([0, 0, 4], [16, 16, 12], "#o")]})
put(f"assets/{ID}/models/block/oil_spray.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": B + "oil_spray", "particle": B + "oil_jet"}})
for n in ("oil_jet", "oil_spray"): put(f"assets/{ID}/blockstates/{n}.json", {"variants": {"": {"model": B + n}}}); item(n, n)
put("data/neoforge/data_maps/item/furnace_fuels.json", {"values": {f"{ID}:tar": {"burn_time": 3200}}})
# Smokestacks: a slimmer column, with a rim on the topmost one.
px = noisy((92, 90, 90), 5); px[0] += 26; px[15] -= 26; px[7] -= 14
for x in (2, 7, 12): px[2, x] = px[12, x] = (150, 146, 142); px[3, x] = px[13, x] = (52, 50, 50)
for x, n in ((4, 5), (10, 8), (13, 4)): px[16 - n:, x] = (104, 66, 46)
paint(px, "riveted_smokestack"); px = noisy((70, 68, 68), 4); px[4:12, 4:12] = (14, 13, 13); paint(px, "smokestack_flue")
for n, side in (("riveted_smokestack", B + "riveted_smokestack"), ("brick_smokestack", "minecraft:block/bricks")):
    t = {"s": side, "f": B + "smokestack_flue", "particle": side}; column = box([2, 0, 2], [14, 16, 14], "#s", up="#f", down="#f")
    for m, e in ((n, [column]), (n + "_rim", [column, box([1, 11, 1], [15, 16, 15], "#s", up="#f")])): put(f"assets/{ID}/models/block/{m}.json", {"parent": "minecraft:block/block", "textures": t, "elements": e})
    put(f"assets/{ID}/blockstates/{n}.json", {"variants": {"up=true": {"model": B + n}, "up=false": {"model": B + n + "_rim"}}}); item(n, n + "_rim")
# Oil rig steel from Rust & Rebar. Its pictures span 8 x 8 blocks, so blocks show random cuttings of them, in tones that run from oily black to bare steel.
def sheet(src): return np.asarray(Image.open(RR / f"textures/block/{src}.png").convert("RGB")).astype(float)
def tone(src, colour, keep):
    """The picture's own light and dark in a new colour; keep is how much of its own colour stays."""
    px = sheet(src); light = px.mean(axis=2, keepdims=True); light = light / light.mean()
    # Seams are only hinted at: cut up at random they would look like brickwork.
    soft = np.clip(light, .84, 1.4); return (np.array(colour) * soft ** .8 * (1 - keep) + px / light * np.array(colour).mean() / px.mean() * soft * keep)
def painted(src, colour):
    """Paint over the steel, gone where the rust is thickest."""
    px = sheet(src); rust = px[..., 0] - px[..., 2]; bare = np.clip((rust - np.percentile(rust, 88)) / 14, 0, 1)[..., None]; light = px.mean(axis=2, keepdims=True); return np.array(colour) * (light / light.mean()) ** .35 * (1 - bare) + px * 1.5 * bare
STEEL = {"sooty_plating": tone("rusted_plating", (46, 38, 34), .3), "deep_rusted_plating": tone("rusted_plating", (84, 51, 36), .3), "rusted_plating": tone("rusted_plating", (118, 72, 48), .45),
    "worn_plating": tone("rusted_plating", (112, 90, 76), .7), "riveted_steel_plating": tone("riveted_rusted_plating", (122, 114, 105), .7), "tread_plate": tone("tread_plate", (86, 80, 75), .7), "red_oxide_plating": sheet("red_oxide_plating") * 1.15,
    "hazard_plating": sheet("hazard_plating") * 1.1, "weathered_concrete": sheet("weathered_concrete") * 1.1, "white_painted_plating": painted("rusted_plating", (196, 192, 180)), "yellow_painted_plating": painted("rusted_plating", (188, 146, 50)), "green_deck_plate": painted("tread_plate", (70, 92, 70)), "industrial_blue_plating": painted("rusted_plating", (56, 68, 80)),
    "rebar_concrete": sheet("rebar_concrete"), "breeze_block": sheet("breeze_block")}
# Old render: a warm cream with faint stains, the same coming off its bricks in one big flake, and concrete the sun has bleached.
def render(seed):
    r = np.random.default_rng(seed); g = r.normal(0, 1, (16, 16)); soft = sum(np.roll(np.roll(g, i, 0), j, 1) for i in range(-1, 2) for j in range(-1, 2)) / 5
    return np.array((206, 190, 160.)) * (1 + soft[..., None] * .022 + r.normal(0, .008, (16, 16, 1)))
def brickwork():
    r = np.random.default_rng(31); px = np.full((16, 16, 3), (150, 134, 116.))
    for row in range(4):
        for col in range(-1, 3):
            x0 = col * 8 + (row % 2) * 4; tint = np.array((134, 98, 80.)) * r.uniform(.88, 1.08)
            for y in range(row * 4, row * 4 + 3):
                for x in range(x0, x0 + 7): px[y, x % 16] = tint * r.uniform(.95, 1.05)
    return px
yy, xx = np.mgrid[0:16, 0:16]
def flaked(k, cx, cy, size):
    a = np.arctan2(yy - cy, xx - cx); d = np.hypot(yy - cy, (xx - cx) * .8) - size - np.sin(a * 3 + k) * 1.1 - np.sin(a * 5 + k * 2) * .7
    px = render(32 + k); px[d < 0] = brickwork()[d < 0]; px[(d >= 0) & (d < 1) & (yy < cy)] *= 1.06; px[(d < 0) & (d > -1) & (yy < cy)] *= .78
    return px
STEEL["bleached_concrete"] = sheet("weathered_concrete") * np.array((1.5, 1.44, 1.33))
for name, px in STEEL.items():
    paint(px, name)
    for i in range(len(CUTS)): put(f"assets/{ID}/models/block/{name}_{i}.json", {"parent": B + f"container_cut_{i}", "textures": {"w": B + name}})
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": {"": [{"model": B + f"{name}_{i}"} for i in range(len(CUTS))]}}); item(name, name + "_0")
# These pictures are one block in size and must be shown whole, never as a cutting. Several to a block, so that no flake repeats in a row.
WALLS = {"cream_plaster": [render(33), render(43)], "peeling_plaster": [flaked(1, 6, 10, 4.2), flaked(2, 11, 4, 3), flaked(3, 8, 14, 5)], "plaster_brick": [brickwork()],
    "faded_blue_plaster": [render(35) * np.array((.80, .93, 1.04))], "faded_green_plaster": [render(36) * np.array((.80, .92, .86))]}
for name, all_px in WALLS.items():
    for i, px in enumerate(all_px):
        paint(px, f"{name}_{i}"); put(f"assets/{ID}/models/block/{name}_{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + f"{name}_{i}"}})
    put(f"assets/{ID}/blockstates/{name}.json", {"variants": {"": [{"model": B + f"{name}_{i}"} for i in range(len(all_px))]}}); item(name, name + "_0")
paint(tone("rusted_girder", (112, 70, 48), .5), "rusted_girder"); paint(tone("rusted_girder", (116, 106, 98), .7), "steel_girder"); paint(painted("rusted_girder", (188, 146, 50)), "yellow_girder")
for t in ("rusted_rivet", "crane_hook", "mast_insulator", "mast_warning_lamp"): shutil.copy(RR / f"textures/block/{t}.png", OUT / f"assets/{ID}/textures/block/{t}.png")
def spread(f, t, s): return {"north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], "south": [f[0], 16 - t[1], t[0], 16 - f[1]], "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]], "west": [f[2], 16 - t[1], t[2], 16 - f[1]], "up": [f[0], f[2], t[0], t[2]], "down": [f[0], 16 - t[2], t[0], 16 - f[2]]}[s]
def fine(elements, big="#g"):
    """Gives the big pictures the same grain as everything else: one block shows a sixteenth-pixel cutting, not the whole sheet."""
    for e in elements:
        for s, face in e["faces"].items():
            if face["texture"] == big: face["uv"] = [round(min(max(v, 0), 16) / 8 + o, 3) for v, o in zip(face.get("uv") or spread(e["from"], e["to"], s), (4, 6, 4, 6))]
    return elements
def shape(src): d = json.loads((RR / f"models/block/{src}.json").read_text()); return fine(d["elements"], next((k for k, v in (("#" + a, b) for a, b in d["textures"].items()) if v.endswith("rusted_girder") and k != "#particle"), "#g"))
# Brown glaze: lighter where the light catches the rim.
paint(np.array((92, 62, 50.)) * (np.linspace(1.3, .8, 16)[:, None, None] + np.random.default_rng(21).normal(0, .04, (16, 16, 1))), "insulator_glaze")
def solid(name, tx, elements): put(f"assets/{ID}/models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": B + tx, "g": B + tx, "t": B + tx, "f": B + "rusted_flange", "rv": B + "rusted_rivet", "y": B + "crane_hook", "i": B + "mast_insulator", "l": B + "mast_warning_lamp"}, "elements": elements})
def diagonal(a, b, up=45): return fine([{"from": [a, a, -3.3], "to": [b, b, 19.3], "rotation": {"origin": [8, 8, 8], "axis": "x", "angle": up}, "faces": {s: {"texture": "#g", "uv": [0, 0, 16, b - a] if s in ("east", "west") else [0, 0, b - a, 16]} for s in VEC}}])
AXES = {"axis=y": {}, "axis=z": {"x": 90}, "axis=x": {"x": 90, "y": 90}}
LONG = {"rusted_girder": ("rusted_girder", shape("rusted_girder")), "steel_girder": ("steel_girder", shape("rusted_girder")), "yellow_girder": ("yellow_girder", shape("rusted_girder")),
    "ceramic_insulator": ("insulator_glaze", fine([box([6, 0, 6], [10, 16, 10], "#g")] + [box([3, y, 3], [13, y + 2, 13], "#g") for y in (1, 5, 9, 13)])),
    "power_cable": ("sooty_plating", fine([box([7, 0, 7], [9, 16, 9], "#g")])),
    "steel_pipe": ("steel_girder", fine([box([4, 0, 4], [12, 16, 12], "#g")]) + [box([3, 0, 3], [13, 1.5, 13], "#f")])}
for name, (tx, e) in LONG.items(): solid(name, tx, e); put(f"assets/{ID}/blockstates/{name}.json", {"variants": {k: {"model": B + name, **v} for k, v in AXES.items()}}); item(name, name)
# Each of these faces north: rails stand on that edge, braces climb that way.
TURNED = {"steel_strut": ("rusted_girder", diagonal(5, 11)), "yellow_strut": ("yellow_girder", diagonal(5, 11)), "steel_bracing": ("rusted_girder", diagonal(6.8, 9.2)), "steel_cross_bracing": ("rusted_girder", diagonal(6.8, 9.2) + diagonal(6.7, 9.1, -45)),
    "steel_guardrail": ("steel_girder", shape("rusted_railing")), "crane_hook": ("steel_girder", shape("crane_hook")), "warning_lamp": ("steel_girder", shape("mast_warning_lamp")), "rung_ladder": ("steel_girder", shape("rusted_rung_ladder"))}
for name, (tx, e) in TURNED.items(): solid(name, tx, e); put(f"assets/{ID}/blockstates/{name}.json", {"variants": {f"facing={f}": {"model": B + name, **({"y": y} if y else {})} for f, y in TURN.items()}}); item(name, name)
solid("steel_lattice", "rusted_girder", shape("rusted_lattice_mast")); put(f"assets/{ID}/blockstates/steel_lattice.json", {"variants": {"": {"model": B + "steel_lattice"}}}); item("steel_lattice", "steel_lattice")
put("data/minecraft/tags/block/climbable.json", {"values": [f"{ID}:rung_ladder"]})
# Lifeboats: sun-bleached fibreglass, with stairs and slabs for the round of the hull.
HULLS = []
for n, colour in (("orange_hull", (186, 98, 48)), ("white_hull", (198, 194, 182))):
    paint(tone("weathered_concrete", colour, 0)[40:56, 40:56], n); cube(n, n); t = {k: B + n for k in ("bottom", "top", "side")}
    for m, like in (("_stairs", "stairs"), ("_stairs_inner", "inner_stairs"), ("_stairs_outer", "outer_stairs"), ("_slab", "slab"), ("_slab_top", "slab_top")): put(f"assets/{ID}/models/block/{n}{m}.json", {"parent": f"minecraft:block/{like}", "textures": t})
    v = {}
    for f, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half in ("bottom", "top"):
            for form in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                a = (y + (0 if form == "straight" else -90 * form.endswith("left") if half == "bottom" else 90 * form.endswith("right"))) % 360; x = 180 * (half == "top")
                v[f"facing={f},half={half},shape={form}"] = {"model": B + n + "_stairs" + ("" if form == "straight" else "_" + form.split("_")[0]), **({"x": x} if x else {}), **({"y": a} if a else {}), **({"uvlock": True} if a or x else {})}
    put(f"assets/{ID}/blockstates/{n}_stairs.json", {"variants": v}); item(n + "_stairs", n + "_stairs")
    put(f"assets/{ID}/blockstates/{n}_slab.json", {"variants": {"type=bottom": {"model": B + n + "_slab"}, "type=top": {"model": B + n + "_slab_top"}, "type=double": {"model": B + n}}}); item(n + "_slab", n + "_slab")
    put(f"data/{ID}/loot_table/blocks/{n}_slab.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{n}_slab", "functions": [{"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": f"{ID}:{n}_slab", "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]}]}]})
    HULLS += [n, n + "_stairs", n + "_slab"]
for kind in ("stairs", "slabs"):
    for where in ("block", "item"): put(f"data/minecraft/tags/{where}/{kind}.json", {"values": [f"{ID}:{n}" for n in HULLS if n.endswith(kind.rstrip("s") if kind == "slabs" else kind)]})
RIG = [*STEEL, *WALLS, *LONG, *TURNED, "steel_lattice", *HULLS]
BOXES = [f"{c}_container_{k}" for c in COLOURS for k in ("wall", "doors")]
allnames = [*FACING, *WALLED, *CUBES, *PAINT, "clay_shingles", *BOXES, *MADE, "tar", "oil_jet", "oil_spray", "riveted_smokestack", "brick_smokestack", *RIG]
put(f"assets/{ID}/lang/en_us.json", {f"itemGroup.{ID}": "Windcatcher Villages", **{f"block.{ID}.{n}": NAMES.get(n, n.replace("_", " ").title()) for n in allnames}})
metal = [n for n in allnames if "metal" in n and n not in RIG]; put("data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{ID}:{n}" for n in metal + BOXES + RIG + ["clay_shingles", "riveted_smokestack", "brick_smokestack", "cooking_pot", "pots_and_pans", "copper_light", "roller_door", "roller_box", "tool_chest", "fuel_pump", "fuel_pump_head"]]})
put("data/minecraft/tags/block/mineable/axe.json", {"values": [f"{ID}:{n}" for n in ("open_barrel", "plank_shelf", "small_shelf", "book_shelf", "crossed_oars", "wicker_basket", "fish_basket", "produce_basket")]})
shutil.copy(sys.argv[1] + "/LICENSE", OUT / "DUSTY_DECORATIONS_LICENSE.txt"); print(len(allnames), "blocks,", len(seen), "models,", len(tex), "pictures")
