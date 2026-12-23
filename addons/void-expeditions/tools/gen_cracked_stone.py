"""
Draws the Cracked Ancient Stone textures from Thaumcraft's ancient stone: six stones darkened along their cracks
(cracked_ancient_stone_N.png) and the glowing veins that go over them (cracked_ancient_stone_N_veins.png, which pulse).

Run from the project root (needs Pillow):  python addons/void-expeditions/tools/gen_cracked_stone.py
"""
import json, math, random
from PIL import Image

STONE = 'src/main/resources/assets/thaumcraft/textures/blocks/es_%d.png'
OUT = 'addons/void-expeditions/src/main/resources/assets/voidexpeditions/textures/block/cracked_ancient_stone_%d'
FRAMES = 8
CORE, EDGE = (196, 128, 255), (96, 38, 172)


# Where a crack leaves each side of the block: always the middle, so the cracks of neighbouring blocks meet.
WEST, EAST, TOP, BOTTOM = (0, 7), (15, 7), (7, 0), (7, 15)
CRACKS = [[(WEST, EAST)], [(TOP, BOTTOM)], [(WEST, TOP)], [(EAST, BOTTOM)], [(WEST, BOTTOM), (TOP, EAST)],
          [(WEST, EAST), (TOP, BOTTOM)]]


def crack(rng, ends):
    """Pixels of a jagged crack between two sides of the block, with a twig or two: {(x, y): strength}."""
    px = {}
    (x, y), (tx, ty) = ends
    px[(x, y)] = 1
    while (x, y) != (tx, ty):
        dx, dy = tx - x, ty - y
        far = max(abs(dx), abs(dy))
        # Straight for the other side near it, wandering before.
        if far <= 3 or rng.random() < 0.55:
            x += (dx > 0) - (dx < 0)
            y += (dy > 0) - (dy < 0)
        else:
            x = min(14, max(1, x + rng.choice((-1, 0, 1))))
            y = min(14, max(1, y + rng.choice((-1, 0, 1))))
        px[(x, y)] = 1
        if rng.random() < 0.10:
            a, bx, by = rng.uniform(0, 2 * math.pi), x, y
            for i in range(rng.randint(2, 5)):
                bx, by = bx + math.cos(a), by + math.sin(a)
                q = (round(bx), round(by))
                if 0 <= q[0] < 16 and 0 <= q[1] < 16:
                    px.setdefault(q, 0.5)
    return px


for n, sides in enumerate(CRACKS, 1):
    rng = random.Random(40 + n)
    veins = {}
    for ends in sides:
        for q, strength in crack(rng, ends).items():
            veins[q] = max(strength, veins.get(q, 0))
    stone = Image.open(STONE % ((n - 1) % 4 + 1)).convert('RGB')
    for x in range(16):
        for y in range(16):
            near = max([s / (1 + math.dist((x, y), p)) for p, s in veins.items()])
            r, g, b = stone.getpixel((x, y))
            dark = 1 - 0.55 * near
            stone.putpixel((x, y), (int(r * dark * 0.92), int(g * dark * 0.84), min(255, int(b * dark * 1.05 + 26 * near))))
    stone.save(OUT % n + '.png')
    strip = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        for (x, y), s in veins.items():
            pulse = 0.78 + 0.22 * math.sin(2 * math.pi * (f / FRAMES + (x + y) / 32))
            k = s * pulse
            strip.putpixel((x, y + 16 * f), tuple(int(e + (c - e) * k * k) if k > 0.5 else int(e * (0.5 + k)) for c, e in zip(CORE, EDGE)) + (255,))
    strip.save(OUT % n + '_veins.png')
    with open(OUT % n + '_veins.png.mcmeta', 'w', newline='\n') as m:
        json.dump({"animation": {"frametime": 6, "interpolate": True}}, m, indent=2)
        m.write('\n')
