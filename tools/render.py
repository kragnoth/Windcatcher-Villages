#!/usr/bin/env python3
"""Isometric picture of a .vox.gz from the world check.
usage: render.py in.vox.gz out.png [--scale 6] [--box x0,z0,x1,z1] [--cut z] [--turn 0-3] [--top y]"""
import argparse, gzip, hashlib, numpy as np
from PIL import Image, ImageDraw
C = {"grass_block": (104,150,66), "sandstone": (216,203,155), "sand": (219,207,163), "red_sand": (190,102,33), "dirt": (134,96,67),
 "coarse_dirt": (119,85,59), "rooted_dirt": (144,103,76), "podzol": (91,63,24), "moss": (89,109,45), "packed_mud": (142,106,79), "mud_brick": (137,103,79),
 "muddy": (68,58,48), "mud": (60,57,60), "granite": (149,103,85), "water": (50,90,200), "stone": (125,125,125), "calcite": (223,224,220),
 "quartz": (235,229,222), "copper": (192,107,79), "brown_mushroom_block": (149,111,81), "mushroom_stem": (203,196,185), "shroomlight": (250,170,80),
 "white_terracotta": (209,178,161), "orange_terracotta": (161,83,37), "cyan_terracotta": (86,91,91), "red_terracotta": (143,61,46),
 "yellow_terracotta": (186,133,35), "green_terracotta": (76,83,42), "terracotta": (152,94,67), "white_wool": (233,236,236), "orange_wool": (240,118,19),
 "lantern": (255,220,90), "spruce": (114,84,48), "dark_oak": (66,43,20), "birch": (192,175,121), "acacia": (168,90,50), "chain": (60,65,80),
 "leaves": (58,95,30), "log": (90,70,42), "decorated_pot": (135,65,50), "barrel": (134,100,58), "bed": (190,60,60), "cactus": (85,127,43),
 "lily_pad": (32,128,48), "campfire": (240,140,40), "sooty_brick": (84,62,56), "firebrick": (150,96,66), "weathered_concrete": (140,138,130), "rebar_concrete": (128,120,110), "breeze_block": (150,148,142),
 "rusted": (122,72,46), "rust_through": (112,64,40), "red_oxide": (134,56,42), "industrial_blue": (62,92,110), "tread_plate": (96,88,82), "red_container": (150,48,42), "blue_container": (46,84,128),
 "green_container": (62,102,66), "rebar_mesh": (96,60,44), "caged_lamp": (255,214,120), "mast_warning_lamp": (230,50,40), "burning_barrel": (240,140,40), "wooden_crate": (110,84,52),
 "deepslate": (76,76,80), "gray_concrete": (142,142,135), "andesite": (136,136,137), "gravel": (131,127,126), "cobblestone": (122,122,122), "iron_bars": (110,112,110), "blackstone": (52,48,56), "ladder": (150,115,65), "fern": (80,130,60), "short_grass": (120,160,80), "dead_bush": (130,95,50), "snow": (245,250,250)}
KEYS = sorted(C, key=len, reverse=True)
def colour(name):
    n = name.split("[")[0].replace("minecraft:", "")
    if "leaves" in n: return C["leaves"]
    for k in KEYS:
        if k in n: return C[k]
    h = hashlib.md5(n.encode()).digest(); return (90 + h[0] % 90, 90 + h[1] % 90, 90 + h[2] % 90)
THIN = ("air", "short_grass", "tall_grass", "dead_bush", "fern", "seagrass", "vine", "flower", "poppy", "dandelion", "moss_carpet", "rail", "sugar_cane", "glow_lichen", "bush", "leaf_litter", "wildflowers", "short_dry_grass", "tall_dry_grass")
def load(path):
    f = gzip.open(path); d = list(map(int, f.readline().split())); names = f.readline().decode().rstrip("\n").split("\t")
    v = np.frombuffer(f.read(), ">u2").reshape(d[2], d[1], d[0])  # z, y, x
    return v, names, d
if __name__ == "__main__":
    a = argparse.ArgumentParser(); a.add_argument("src"); a.add_argument("out"); a.add_argument("--scale", type=int, default=6)
    a.add_argument("--box"); a.add_argument("--cut", type=int); a.add_argument("--turn", type=int, default=0); a.add_argument("--top", type=int); o = a.parse_args()
    v, names, d = load(o.src)
    if o.box:
        x0, z0, x1, z1 = (int(q) for q in o.box.split(",")); v = v[z0:z1, :, x0:x1]
    if o.cut is not None: v = v[:o.cut]
    if o.top is not None: v = v[:, :o.top]
    v = np.rot90(v, o.turn, axes=(0, 2))
    solid = np.array([not any(n.split("[")[0].endswith(t) for t in THIN) for n in names])
    slab = np.array(["_slab" in n and "type=bottom" in n for n in names]); small = np.array([any(t in n for t in ("lantern", "chain", "iron_bars", "rebar_mesh", "pane", "pipe", "lamp", "lightning_rod", "fence", "torch", "pot", "_wall", "campfire")) for n in names])
    s = solid[v]; full = s & ~slab[v] & ~small[v]
    Z, Y, X = v.shape; k = o.scale
    top = np.ones_like(s); top[:, :-1] = ~full[:, 1:]; front = np.ones_like(s); front[:-1] = ~full[1:]; side = np.ones_like(s); side[:, :, :-1] = ~full[:, :, 1:]
    vis = s & (top | front | side)
    img = Image.new("RGB", ((X + Z) * k + 8, (X + Z) * k // 2 + Y * k + 8), (150, 185, 225)); dr = ImageDraw.Draw(img)
    zs, ys, xs = np.nonzero(vis); order = np.lexsort((ys, xs + zs))
    cols = [colour(n) for n in names]; rng = np.random.default_rng(1).integers(-7, 8, len(zs))
    for q in order:
        z, y, x = zs[q], ys[q], xs[q]; i = v[z, y, x]; r = int(rng[q]); c = [max(0, min(255, w + r)) for w in cols[i]]
        cx = (x - z + Z) * k + 4; cy = (x + z) * k // 2 + (Y - y) * k + 4
        h = k // 2 if slab[i] else k; w = k; e = k // 2
        if small[i]: w = max(2, k // 2); e = w // 2; cy += k // 4
        t = cy - h
        if top[z, y, x]: dr.polygon([(cx, t), (cx + w, t + e), (cx, t + 2 * e), (cx - w, t + e)], fill=tuple(c))
        if front[z, y, x]: dr.polygon([(cx - w, t + e), (cx, t + 2 * e), (cx, t + 2 * e + h), (cx - w, t + e + h)], fill=tuple(int(p * .8) for p in c))
        if side[z, y, x]: dr.polygon([(cx + w, t + e), (cx, t + 2 * e), (cx, t + 2 * e + h), (cx + w, t + e + h)], fill=tuple(int(p * .62) for p in c))
    img.save(o.out); print(o.out, img.size)
