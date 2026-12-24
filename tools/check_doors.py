#!/usr/bin/env python3
"""Walks from open ground into every gallery building, using player rules (2 tall, 1 block steps, ladders)."""
import sys, collections; from render import load
v, names, d = load(sys.argv[1]); Z, Y, X = v.shape
OPEN = ("air", "carpet", "fern", "mushroom", "dead_bush", "grass", "ladder", "potted", "rail")
DECOR = ("papers", "coins", "_rug", "burlap_cloth", "posters", "wall_map", "lures", "hanging_knives", "oars", "string_lights", "hanging_sausages", "hanging_gourds", "hanging_fish")
def soft(n):
    if n.startswith("windcatcher_villages:") and any(t in n for t in DECOR): return True
    b = n.split("[")[0]; return b.endswith(("air", "carpet", "fern", "_mushroom", "dead_bush", "short_grass", "ladder")) or ("trapdoor" in b and "open=true" in n)
free = [soft(n) or "water" in n for n in names]; ladder = ["ladder" in n for n in names]; water = ["water" in n for n in names]
f = lambda x, y, z: 0 <= x < X and 0 <= y < Y and 0 <= z < Z and free[v[z, y, x]]
fits = lambda x, y, z: f(x, y, z) and f(x, y + 1, z)
holds = lambda x, y, z: (y > 0 and not free[v[z, y - 1, x]]) or ladder[v[z, y, x]] or water[v[z, y, x]] or (y > 0 and ladder[v[z, y - 1, x]])
start = (2, 7, 2); assert fits(*start) and holds(*start); seen = {start}; q = collections.deque([start])
while q:
    x, y, z = q.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0)):
        for dy in (0, 1, -1, -2, -3):
            n = (x + dx, y + dy, z + dz)
            if n in seen or not fits(*n) or not holds(*n): continue
            if dy == 1 and dx | dz and not f(x, y + 2, z): continue
            if dy < 0 and dx | dz and not all(f(n[0], k, n[2]) for k in range(n[1], y + 2)): continue
            seen.add(n); q.append(n)
KINDS = [("stepwell", [(0, -4, 0)]), ("wind_landmark", [(-6, 1, 0), (6, 1, 0), (-6, 10, 1), (6, 10, 1), (0, 10, 0)]), ("wind_tower", [(0, 1, 0)]), ("wind_hut", [(0, 1, 0)])]
bad = 0
for r, (k, spots) in enumerate(KINDS):
    for i in range(4):
        for sx, sy, sz in spots:
            x, y, z = 20 + i * 34 + sx, 6 + sy, 20 + r * 38 + sz
            ok = any((x + a, y + b, z + c) in seen for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1))
            if not ok: bad += 1; print("UNREACHABLE", k, i, (sx, sy, sz))
print("reachable check:", "all good" if not bad else f"{bad} problems")
