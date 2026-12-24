#!/usr/bin/env python3
"""Draws the textures of the taint structures from the palette of the taint blocks.

Writes, under src/main/resources/assets/thaumcraft/textures:
  blocks/taint_flesh.png, blocks/taint_core.png and blocks/taint_vein.png (animated, one heartbeat)
  entity/taint_structures.png: 4x4 cells of 64 px, each a 16 px texture repeated 4x4, so that a cuboid of the
  structure models can be up to 48 px long without leaving its cell. TaintParts.Tex lists the cells in order.

Usage: python3 tools/gen_taint_structures.py   (needs Pillow)
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "thaumcraft", "textures")


def rnd(i, j=0, k=0):
    x = math.sin(i * 127.1 + j * 311.7 + k * 74.7 + 3.3) * 43758.5453
    return x - math.floor(x)


def mix(a, b, k):
    return tuple(p + (q - p) * k for p, q in zip(a, b))


def paint(f):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = f(x, y)
            img.putpixel((x, y), tuple(max(0, min(255, int(v))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,))
    return img


def palette(colors, k):
    return colors[max(0, min(len(colors) - 1, math.floor(k)))]


def noise(x, y, period, seed):
    """Value noise that repeats every 16 px."""
    n = 16 // period
    gx, gy = x / period, y / period
    ix, iy = math.floor(gx), math.floor(gy)
    fx, fy = gx - ix, gy - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    v = lambda a, b: rnd(a % n, b % n, seed)
    return ((v(ix, iy) * (1 - fx) + v(ix + 1, iy) * fx) * (1 - fy) + (v(ix, iy + 1) * (1 - fx) + v(ix + 1, iy + 1) * fx) * fy)


def cell_edge(x, y, size, seed):
    """Distance between the two nearest cell centres: small on the border of a cell."""
    a = b = 99.0
    n = 16 // size
    for i in range(-1, 2):
        for j in range(-1, 2):
            cx, cy = x // size + i, y // size + j
            u, v = cx % n, cy % n
            d = math.hypot((cx + .2 + .6 * rnd(u, v, seed)) * size - x - .5, (cy + .2 + .6 * rnd(v, u, seed + 3)) * size - y - .5)
            if d < a:
                a, b = d, a
            elif d < b:
                b = d
    return b - a


def flesh():
    src = Image.open(os.path.join(ROOT, "blocks", "taint_geyser_top.png")).convert("RGB")
    step = src.width // 16

    def f(x, y):
        px = [src.getpixel((x * step + a, y * step + b)) for a in range(step) for b in range(step)]
        c = [sum(p[q] for p in px) / len(px) for q in range(3)]
        lum = sum(c) / 3
        return tuple((v * .8 + lum * .2) * k for v, k in zip(c, (1.12, 1.12, 1.06)))
    return paint(f)


def meat(x, y):
    shift = (0, 0, 1, 1, 1, 0, 0, -1, -1, 0, 0, 1, 1, 0, 0, -1)[y]
    q = (x + shift) % 16
    base = (1, 2, 3, 2, 1, 0, 2, 3, 3, 1, 0, 1, 3, 2, 2, 0)[q] + (rnd(x, y >> 1, 3) - .5) * 1.6 + (1.6 if rnd(q, y >> 2, 8) < .12 else 0)
    return palette(((58, 13, 32), (84, 18, 40), (109, 26, 51), (134, 38, 64), (160, 58, 80), (185, 84, 100)), base + 1)


def membrane(x, y):
    if cell_edge(x, y, 8, 9) < 1:
        return 120, 34, 96, 215
    return 176, 80, 150, 130 if rnd(x, y) < .1 else 72


def sclera(x, y):
    return (160, 58, 70) if rnd(x, y, 2) < .16 else mix((186, 172, 150), (220, 210, 190), rnd(x, y))


def iris(x, y):
    a, b = x - 7.5, y - 7.5
    r, c = max(abs(a), abs(b)), abs(a) + abs(b)
    if abs(a) < 1.1 and abs(b) < 4.6:
        return 18, 4, 24
    if r < 5 and c < 7.6:
        return mix((226, 110, 255), (120, 20, 190), (b + 5) / 10 + (rnd(x, y) - .5) * .3)
    if r < 6 and c < 9:
        return 52, 10, 70
    return sclera(x, y)


def bone(x, y):
    k = .55 * noise(x, y, 4, 5) + .45 * rnd(x, y >> 1, 6)
    return mix((176, 166, 138), (232, 226, 204), k)


def vein(k):
    dark = ((44, 12, 32), (84, 18, 40), (124, 28, 52), (156, 48, 70), (180, 74, 88))
    lit = ((106, 28, 96), (176, 60, 160), (224, 106, 208), (246, 164, 236), (255, 216, 250))

    def f(x, y):
        n = (noise(x, y, 4, 7) * .6 + noise(x, y, 2, 2) * .4 + (rnd(x, y, 6) - .5) * .25) * 5
        return mix(palette(dark, n), palette(lit, n), k)
    return f


def spore(x, y):
    return mix((150, 50, 190), (240, 180, 255), 1 - min(1, math.hypot(x - 6, y - 5) / 9) - rnd(x, y) * .15)


def core(base):
    """Flesh with a glowing slit: the weak spot of a structure."""
    def f(x, y):
        a, b = abs(x - 7.5), abs(y - 7.5)
        if a < 1 and b < 5:
            return 255, 226, 255
        if a + b * .45 < 3.4 and b < 6:
            return mix((236, 130, 255), (150, 40, 200), (a + b * .45) / 3.4)
        if a + b * .45 < 4.6 and b < 7:
            return 46, 8, 60
        return base.getpixel((x, y))[:3]
    return paint(f)


def main():
    fl = flesh()
    crust = Image.open(os.path.join(ROOT, "blocks", "taint_crust_0.png")).convert("RGBA").crop((0, 0, 16, 16))
    cells = [fl, paint(meat), paint(membrane), paint(iris), paint(sclera), paint(bone), paint(vein(0)), paint(vein(1)),
             paint(spore), crust, paint(lambda x, y: (255, 255, 255))]
    sheet = Image.new("RGBA", (256, 256))
    for i, c in enumerate(cells):
        for a in range(4):
            for b in range(4):
                sheet.paste(c, (i % 4 * 64 + a * 16, i // 4 * 64 + b * 16))
    sheet.save(os.path.join(ROOT, "entity", "taint_structures.png"))
    fl.save(os.path.join(ROOT, "blocks", "taint_flesh.png"))
    core(fl).save(os.path.join(ROOT, "blocks", "taint_core.png"))
    # Two quick beats and a rest, 30 ticks in all.
    beat = (.0, .45, 1., .5, .2, .6, .85, .4, .15, .05, 0., 0., 0., 0., 0.)
    strip = Image.new("RGBA", (16, 16 * len(beat)))
    for i, k in enumerate(beat):
        strip.paste(paint(vein(k)), (0, i * 16))
    strip.save(os.path.join(ROOT, "blocks", "taint_vein.png"))
    with open(os.path.join(ROOT, "blocks", "taint_vein.png.mcmeta"), "w") as f:
        json.dump({"animation": {"frametime": 2}}, f, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
