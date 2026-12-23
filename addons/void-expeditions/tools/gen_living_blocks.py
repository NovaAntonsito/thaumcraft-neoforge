"""
Draws the textures of the living labyrinths' blocks: void flesh (void_flesh_N.png) and the pulsing veins that go over it (void_flesh_veins_N.png),
void bone and the void nodule, which beats.

Run from the project root (needs Pillow):  python addons/void-expeditions/tools/gen_living_blocks.py
"""
import json, math, random
from PIL import Image

OUT = 'addons/void-expeditions/src/main/resources/assets/voidexpeditions/textures/block/'
FRAMES = 8


def mix(a, b, t):
    t = min(1, max(0, t))
    return tuple(int(p + (q - p) * t) for p, q in zip(a, b))


def lumps(seed, count):
    """Rounded lumps packed over a tile that repeats: for each pixel, (how near its lump's middle, light from above)."""
    rng = random.Random(seed)
    mids = []
    while len(mids) < count:
        # The best of a few tries keeps them evenly apart.
        mids.append(max(((rng.uniform(0, 16), rng.uniform(0, 16)) for _ in range(12)),
                        key=lambda m: min([wrap(m, o)[0] for o in mids], default=0)))
    out = {}
    for x in range(16):
        for y in range(16):
            near = sorted(wrap((x + 0.5, y + 0.5), m) for m in mids)
            out[x, y] = (near[1][0] - near[0][0], -(near[0][1] + near[0][2]))
    return out


def wrap(a, b):
    dx, dy = ((p - q + 8) % 16 - 8 for p, q in zip(a, b))
    return math.hypot(dx, dy), dx, dy


def skin(seed, count, dark, mid, light):
    rng = random.Random(seed)
    img = Image.new('RGB', (16, 16))
    for (x, y), (edge, lit) in lumps(seed, count).items():
        c = mix(dark, mid, edge / 2.2)
        c = mix(c, light, max(0, lit) * 0.22 * min(1, edge / 1.5))
        img.putpixel((x, y), mix(c, dark, rng.uniform(0, 0.16)))
    return img


def strip(name, draw, frametime):
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        for (x, y), c in draw(f / FRAMES):
            img.putpixel((x, y + 16 * f), c)
    img.save(OUT + name + '.png')
    with open(OUT + name + '.png.mcmeta', 'w', newline='\n') as m:
        json.dump({"animation": {"frametime": frametime, "interpolate": True}}, m, indent=2)
        m.write('\n')


def web(rng):
    """Veins from a knot near the middle to the middle of each side, so those of neighbouring blocks meet."""
    knot = rng.uniform(5.5, 9.5), rng.uniform(5.5, 9.5)
    px = {}
    for end in ((0, 7.5), (15, 7.5), (7.5, 0), (7.5, 15)):
        bend = rng.uniform(-2.2, 2.2)
        for i in range(33):
            t = i / 32
            x, y = (k + (e - k) * t for k, e in zip(knot, end))
            side = bend * math.sin(t * math.pi)
            q = (round(x + side), round(y)) if end[0] == 7.5 else (round(x), round(y + side))
            # Thinner towards the sides, so a vein that ends there fades out.
            px[q] = max(px.get(q, 0), 1 - 0.45 * t)
    return px


for n in range(1, 5):
    skin(70 + n, 11, (30, 16, 48), (74, 42, 104), (128, 84, 158)).save(OUT + 'void_flesh_%d.png' % n)
for n in range(1, 4):
    veins = web(random.Random(30 + n))

    def pulse(t):
        for (x, y), s in veins.items():
            k = 0.5 + 0.5 * math.sin(2 * math.pi * (t - (x + y) / 16))
            yield (x, y), mix((66, 24, 84), mix((150, 44, 150), (232, 92, 214), k), s) + (255,)
    strip('void_flesh_veins_%d' % n, pulse, 5)
skin(90, 7, (150, 130, 128), (202, 186, 172), (238, 228, 212)).save(OUT + 'void_bone.png')


def beat(t):
    k = 0.5 + 0.5 * math.sin(2 * math.pi * t)
    for x in range(16):
        for y in range(16):
            # A round bulb, brightest above and to the left of its middle.
            r = math.hypot(x - 7.5, y - 7.5) / 8.5
            lit = 1 - math.hypot(x - 6, y - 6) / 9
            c = mix((214, 84, 204), (112, 28, 124), (r - 0.55) * 2.2)
            yield (x, y), mix(c, (255, 214, 250), lit * (0.75 + 0.45 * k)) + (255,)


strip('void_nodule', beat, 5)
