"""
Paints the shared texture of the tainted hosts (src/main/resources/assets/thaumcraft/textures/entity/tainted_flesh.png)
and the icon of the Held effect. One region per material; the regions match ModelTaintedHost.Mat.

Run from the project root:  python tools/gen_tainted_flesh.py   (needs Pillow)
"""
import os
import random

from PIL import Image

ASSETS = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "thaumcraft", "textures")
rnd = random.Random(13)
img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))


def rgb(h):
    return (h >> 16 & 255, h >> 8 & 255, h & 255, 255)


def blotches(x0, y0, w, h, palette, seeds, streak=1):
    """Fills a region with irregular patches of a few tones, longer downwards when streak is over 1."""
    pts = [(rnd.uniform(0, w), rnd.uniform(0, h), rnd.randrange(len(palette))) for _ in range(seeds)]
    for y in range(h):
        for x in range(w):
            best = min(pts, key=lambda p: (p[0] - x) ** 2 + ((p[1] - y) / streak) ** 2 + rnd.uniform(0, 2.5))
            img.putpixel((x0 + x, y0 + y), rgb(palette[best[2]]))


def specks(x0, y0, w, h, color, n, size=1):
    for _ in range(n):
        x, y = rnd.randrange(w - size), rnd.randrange(h - size)
        for i in range(size):
            for j in range(size):
                if size == 1 or rnd.random() < 0.8:
                    img.putpixel((x0 + x + i, y0 + y + j), rgb(color))


# Meat: wet reds and purples with pale fat.
blotches(0, 0, 64, 40, [0x5E1430, 0x7C1D3C, 0x942A49, 0x6A1848, 0x48102C], 330, 1.8)
specks(0, 0, 64, 40, 0xC4567A, 90)
specks(0, 0, 64, 40, 0xD98FA0, 30)
specks(0, 0, 64, 40, 0x2E0A20, 60)
# Taint crust: dark purple with violet pits, like the taint blocks.
blotches(64, 0, 64, 40, [0x3A2050, 0x4B2A66, 0x5E387C, 0x2C1840, 0x6E4590], 260)
specks(64, 0, 64, 40, 0xA45CC8, 55)
specks(64, 0, 64, 40, 0xD98BF0, 16)
specks(64, 0, 64, 40, 0x1E1030, 50, 2)
# Bone.
blotches(0, 40, 64, 24, [0xE6DCC0, 0xD4C6A4, 0xC2B08C, 0xEFE8D4], 220, 2.5)
specks(0, 40, 64, 24, 0x9A8462, 40)
# Finger skin.
blotches(64, 40, 64, 24, [0xC79A88, 0xB5857A, 0xD4AB98, 0xA87272], 200)
specks(64, 40, 64, 24, 0x8A4C62, 40)
# Dead green skin.
blotches(0, 64, 64, 32, [0x5B8A4A, 0x4C7A3E, 0x6A9A56, 0x3F6A38], 230)
specks(0, 64, 64, 32, 0x7A3F8C, 40)
specks(0, 64, 64, 32, 0x2F5030, 40)
# Eyes: a pale ball, lit by the renderer.
for y in range(32):
    for x in range(64):
        img.putpixel((64 + x, 64 + y), rgb(0xF7A8FF if (x + y) % 3 else 0xFFD8FF))
# Veins: thin crawling lines on a clear ground, for the cubes laid over the skin.
for _ in range(34):
    x, y = rnd.randrange(128), rnd.randrange(32)
    for step in range(rnd.randrange(8, 24)):
        img.putpixel((x % 128, 96 + y), rgb(rnd.choice([0x5E387C, 0x7A3F8C, 0x4B2A66])))
        if step % 7 == 6:
            img.putpixel(((x + 1) % 128, 96 + y), rgb(0xC070E0))
        if rnd.random() < 0.55:
            y = min(31, max(0, y + rnd.choice([-1, 1, 1])))
        else:
            x += rnd.choice([-1, 1])
img.save(os.path.join(ASSETS, "entity", "tainted_flesh.png"))

# The icon: a ring of teeth closing on a small figure.
icon = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
RING = [(x, y) for x in range(18) for y in range(18) if 49 <= (x - 8.5) ** 2 + (y - 8.5) ** 2 <= 74]
for x, y in RING:
    icon.putpixel((x, y), rgb(0x7C1D3C if (x * 7 + y * 3) % 4 else 0x942A49))
for x, y in [(8, 3), (9, 3), (8, 14), (9, 14), (3, 8), (3, 9), (14, 8), (14, 9), (5, 5), (12, 5), (5, 12), (12, 12)]:
    icon.putpixel((x, y), rgb(0xE6DCC0))
for x, y in [(8, 5), (9, 5), (8, 6), (9, 6), (7, 7), (8, 7), (9, 7), (10, 7), (7, 8), (8, 8), (9, 8), (10, 8), (8, 9), (9, 9), (8, 10), (9, 10), (8, 11), (9, 11)]:
    icon.putpixel((x, y), rgb(0xD98BF0))
icon.save(os.path.join(ASSETS, "mob_effect", "taint_hold.png"))
