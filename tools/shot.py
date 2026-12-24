#!/usr/bin/env python3
"""Textured picture of a .vox.gz from the world check, drawn with the game's own block models. Shows what a player would see.
usage: shot.py in.vox.gz out.png --eye x,y,z --at x,y,z [--box x0,y0,z0,x1,y1,z1] [--fov 60] [--size 960x600] [--jar client.jar ...]
Coordinates count from the corner of the file. --box leaves out everything outside it, which opens up interiors."""
import argparse, glob, io, json, math, os, pathlib, zipfile, numpy as np
from PIL import Image
from render import load, colour
HERE = pathlib.Path(__file__).resolve().parent.parent
CLIENT = os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar")
GREEN = (0.57, 0.74, 0.35); LEAF = (0.47, 0.67, 0.18); WATER = (0.25, 0.46, 0.89)
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}
VEC = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}

class Assets:
    def __init__(self, jars):
        self.zips = [zipfile.ZipFile(j) for j in jars]; self.names = [set(z.namelist()) for z in self.zips]
        self.tex, self.mod, self.st = {}, {}, {}
    def read(self, path):
        f = HERE / "src/main/resources" / path
        if f.exists(): return f.read_bytes()
        for z, n in zip(self.zips, self.names):
            if path in n: return z.read(path)
    @staticmethod
    def split(n): return n.split(":") if ":" in n else ("minecraft", n)
    def texture(self, name):
        if name not in self.tex:
            ns, p = self.split(name); b = self.read(f"assets/{ns}/textures/{p}.png")
            if b is None: self.tex[name] = None
            else:
                im = Image.open(io.BytesIO(b)).convert("RGBA")
                if im.height > im.width and im.height % im.width == 0: im = im.crop((0, 0, im.width, im.width))
                self.tex[name] = np.asarray(im).astype(np.float32)
        return self.tex[name]
    def model(self, name):
        if name not in self.mod:
            ns, p = self.split(name); b = self.read(f"assets/{ns}/models/{p}.json"); out = {"textures": {}, "elements": None}
            if b:
                d = json.loads(b); up = self.model(d["parent"]) if "parent" in d and "builtin" not in d["parent"] else out
                out = {"textures": {**up["textures"], **d.get("textures", {})}, "elements": d.get("elements", up["elements"])}
            self.mod[name] = out
        return self.mod[name]
    def state(self, full, salt):
        """Models and turns for a block state."""
        name, _, rest = full.partition("["); props = dict(q.split("=") for q in rest.rstrip("]").split(",") if q)
        if name not in self.st:
            ns, p = self.split(name); b = self.read(f"assets/{ns}/blockstates/{p}.json"); self.st[name] = json.loads(b) if b else None
        d = self.st[name]; pick = lambda a: a[salt % len(a)] if isinstance(a, list) else a
        if d is None: return []
        fits = lambda w: any(fits(k) for k in w["OR"]) if "OR" in w else all(fits(k) for k in w["AND"]) if "AND" in w else all(props.get(k) in str(v).lower().split("|") for k, v in w.items())
        if "multipart" in d: return [pick(m["apply"]) for m in d["multipart"] if "when" not in m or fits(m["when"])]
        for k, v in d["variants"].items():
            if all(props.get(q.split("=")[0]) == q.split("=")[1] for q in k.split(",") if q): return [pick(v)]
        return []

def turn(p, axis, deg, about=(.5, .5, .5)):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a); q = p - about; i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    r = q.copy(); r[:, i] = q[:, i] * c - q[:, j] * s; r[:, j] = q[:, i] * s + q[:, j] * c; return r + about

def box_faces(f, t):
    (a, b, c), (d, e, g) = f, t
    return {"up": [(a, e, c), (a, e, g), (d, e, g), (d, e, c)], "down": [(a, b, g), (a, b, c), (d, b, c), (d, b, g)],
            "north": [(d, e, c), (d, b, c), (a, b, c), (a, e, c)], "south": [(a, e, g), (a, b, g), (d, b, g), (d, e, g)],
            "west": [(a, e, c), (a, b, c), (a, b, g), (a, e, g)], "east": [(d, e, g), (d, b, g), (d, b, c), (d, e, c)]}
def auto_uv(side, f, t):
    (a, b, c), (d, e, g) = f, t
    return {"up": (a, c, d, g), "down": (a, 16 - g, d, 16 - c), "north": (16 - d, 16 - e, 16 - a, 16 - b), "south": (a, 16 - e, d, 16 - b),
            "west": (c, 16 - e, g, 16 - b), "east": (16 - g, 16 - e, 16 - c, 16 - b)}[side]

def quads(A, full, salt):
    """(corners 4x3, uv 4x2, texture, shade, tint, side it may be hidden on)"""
    out = []; name = full.split("[")[0].split(":")[1]
    if name in ("water", "lava"): return [(np.array(q, float), np.array([(0, 0), (0, 16), (16, 16), (16, 0)], float), A.texture(f"block/{name}_still"), SHADE[s], WATER if name == "water" else None, s) for s, q in box_faces((0, 0, 0), (1, 1 if "falling" in full else .89, 1)).items()]
    tint_all = LEAF if "leaves" in name or name == "vine" else GREEN
    for m in A.state(full, salt):
        model = A.model(m["model"]); tx = model["textures"]
        for el in model["elements"] or []:
            f, t = el["from"], el["to"]; rot = el.get("rotation")
            for side, pts in box_faces(f, t).items():
                face = el.get("faces", {}).get(side)
                if not face: continue
                n = face["texture"]; hops = 0
                while isinstance(n, str) and (n.startswith("#") or n in tx) and hops < 9: n = tx.get(n.lstrip("#"), "missing"); n = n["sprite"] if isinstance(n, dict) else n; hops += 1
                tex = A.texture(n)
                if tex is None: continue
                p = np.array(pts, float) / 16; k = np.array(VEC[side], float)[None]
                if rot:
                    ang = -rot["angle"] if rot["axis"] == "y" and False else rot["angle"]; o = np.array(rot["origin"]) / 16
                    if rot.get("rescale"):
                        z = 1 / math.cos(math.radians(abs(ang))); w = np.array([1 if x == rot["axis"] else z for x in "xyz"]); p = (p - o) * w + o
                    p = turn(p, rot["axis"], ang, o); k = turn(k, rot["axis"], ang, (0, 0, 0))
                for ax in "xy":
                    if m.get(ax): p = turn(p, ax, -m[ax]); k = turn(k, ax, -m[ax], (0, 0, 0))
                u0, v0, u1, v1 = face.get("uv") or auto_uv(side, f, t); uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]; r = face.get("rotation", 0) // 90
                uv = uv[r:] + uv[:r]; k = k[0]; ks = np.abs(k); shade = SHADE["up"] if k[1] > .7 else SHADE["down"] if k[1] < -.7 else .62 * ks[0] + .8 * ks[2] + .3 * ks[1]
                hide = next((s for s, w in VEC.items() if np.dot(w, k) > .99), None) if "cullface" in face else None
                if hide and "uvlock" in m and m["uvlock"] and side in ("up", "down") and m.get("y"): uv = uv[m["y"] // 90 % 4:] + uv[:m["y"] // 90 % 4]
                out.append((p, np.array(uv, float), tex, shade if el.get("shade", True) else 1, tint_all if "tintindex" in face else None, hide))
    if not out:  # Chests, beds, pots and signs have no plain model: a coloured block of about the right size.
        c = np.zeros((1, 1, 4), np.float32); c[0, 0] = (*colour(full), 255); a, h = (.12, 1) if "pot" in name else (0, .56) if "bed" in name else (.06, .88)
        out = [(np.array(q, float), np.zeros((4, 2)), c, SHADE[s], None, None) for s, q in box_faces((a, 0, a), (1 - a, h, 1 - a)).items()]
    return out

def shoot(src, out, eye, at, box=None, fov=60, size=(960, 600), jars=()):
    v, names, d = load(src); A = src_assets(tuple(jars)); eye, at = np.array(eye, float), np.array(at, float)
    if box: x0, y0, z0, x1, y1, z1 = box
    else: x0, y0, z0, x1, y1, z1 = 0, 0, 0, v.shape[2], v.shape[1], v.shape[0]
    air = np.array([n.split("[")[0].endswith("air") for n in names]); W, H = size
    solid = np.zeros(len(names), bool)
    for i, n in enumerate(names):
        if air[i]: continue
        q = quads(A, n, 0); hid = {s for p, _, t, _, _, s in q if s and t[..., 3].min() > 250 and np.ptp(p, axis=0).max() > .99}
        solid[i] = len(hid) == 6 and "water" not in n.split("[")[0]
    keep = np.zeros(v.shape, bool); keep[max(0, z0):z1, max(0, y0):y1, max(0, x0):x1] = True
    s = solid[v] & keep; there = ~air[v] & keep; buried = np.ones_like(s)
    for ax in range(3):
        for step in (1, -1):
            n = np.roll(s, step, ax); i = [slice(None)] * 3; i[ax] = 0 if step == 1 else -1; n[tuple(i)] = False; buried &= n
    fwd = at - eye; fwd /= np.linalg.norm(fwd); right = np.cross(fwd, (0, 1, 0)); right /= np.linalg.norm(right); up = np.cross(right, fwd); foc = W / 2 / math.tan(math.radians(fov / 2))
    sky = np.linspace(0, 1, H)[:, None, None]; img = np.ones((H, W, 1)) * (np.array([120, 167, 255]) * (1 - sky) + np.array([192, 216, 255]) * sky); zb = np.zeros((H, W)); late = []
    zs, ys, xs = np.nonzero(there & ~buried); order = np.argsort((xs - eye[0]) ** 2 + (ys - eye[1]) ** 2 + (zs - eye[2]) ** 2); cache = {}
    water = np.array(["water" in n.split("[")[0] for n in names])
    def draw(p, uv, tex, shade, tint, blend):
        c = p - eye; z = c @ fwd
        if z.min() < .05: return
        sx, sy = W / 2 + foc * (c @ right) / z, H / 2 - foc * (c @ up) / z
        ax, bx, ay, by = max(0, int(sx.min())), min(W, int(sx.max()) + 2), max(0, int(sy.min())), min(H, int(sy.max()) + 2)
        if ax >= bx or ay >= by: return
        # Solve for the point on the quad's plane that each pixel looks at.
        e1, e2 = p[3] - p[0], p[1] - p[0]; n = np.cross(e1, e2); den0 = n @ c[0]
        if abs(den0) < 1e-9: return
        gx, gy = np.meshgrid(np.arange(ax, bx) + .5, np.arange(ay, by) + .5); ray = fwd + ((gx - W / 2) / foc)[..., None] * right - ((gy - H / 2) / foc)[..., None] * up
        den = ray @ n
        with np.errstate(divide="ignore", invalid="ignore"):
            t = den0 / den; h = ray * t[..., None] - c[0]; a, b = h @ e1 / (e1 @ e1), h @ e2 / (e2 @ e2)
        ok = (t > 0) & (a >= 0) & (a <= 1) & (b >= 0) & (b <= 1); inv = np.where(ok, 1 / np.where(ok, t, 1), 0); old = zb[ay:by, ax:bx]; ok &= inv > old * 1.00001
        if not ok.any(): return
        a, b = np.where(ok, a, 0), np.where(ok, b, 0); q = uv[0] + a[..., None] * (uv[3] - uv[0]) + b[..., None] * (uv[1] - uv[0]); th, tw = tex.shape[:2]
        px = tex[np.clip(q[..., 1] * th / 16, 0, th - 1).astype(int), np.clip(q[..., 0] * tw / 16, 0, tw - 1).astype(int)]; ok &= px[..., 3] > (20 if blend else 100)
        rgb = px[..., :3] * shade * (np.array(tint) if tint else 1); part = img[ay:by, ax:bx]
        if blend: part[ok] = part[ok] * .45 + rgb[ok] * .55
        else: part[ok] = rgb[ok]; old[ok] = inv[ok]
    for x, y, z in zip(xs[order], ys[order], zs[order]):
        i = v[z, y, x]; salt = (int(x) * 7 + int(y) * 13 + int(z) * 31) & 63; key = (i, salt)
        if key not in cache: cache[key] = quads(A, names[i], salt)
        for p, uv, tex, shade, tint, hide in cache[key]:
            if hide:
                dx, dy, dz = VEC[hide]; a, b, c = x + dx, y + dy, z + dz
                if 0 <= a < v.shape[2] and 0 <= b < v.shape[1] and 0 <= c < v.shape[0] and keep[c, b, a] and (solid[v[c, b, a]] or water[i] and water[v[c, b, a]]): continue
            glass = water[i] or "stained_glass" in names[i]
            (late.append if glass else lambda q: draw(*q, False))((p + (x, y, z), uv, tex, shade, tint))
    for q in reversed(late): draw(*q, True)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(out)
_A = {}
def src_assets(jars):
    if jars not in _A: _A[jars] = Assets([CLIENT, *jars])
    return _A[jars]
if __name__ == "__main__":
    a = argparse.ArgumentParser(); a.add_argument("src"); a.add_argument("out"); a.add_argument("--eye", required=True); a.add_argument("--at", required=True); a.add_argument("--box"); a.add_argument("--fov", type=float, default=60)
    a.add_argument("--size", default="960x600"); a.add_argument("--jar", action="append", default=[]); o = a.parse_args(); nums = lambda s: [float(q) for q in s.split(",")]
    shoot(o.src, o.out, nums(o.eye), nums(o.at), [int(q) for q in nums(o.box)] if o.box else None, o.fov, tuple(int(q) for q in o.size.split("x")), o.jar)
