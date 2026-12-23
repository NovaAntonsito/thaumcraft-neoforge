"""
Writes the textures of the round void gate and its terminal (textures/gate) from Thaumcraft's own: brighter obsidian
and ancient stone, the grey-violet crystal of its energy, and the sixteen perk aspects as one 4x4 sheet of glyphs. Also
the blocks the gate is built from (textures/block).

Run from the project root:  python addons/void-expeditions/tools/gen_gate_textures.py
"""
import math
import os
from PIL import Image

TC = 'src/main/resources/assets/thaumcraft/textures/'
OUT = 'addons/void-expeditions/src/main/resources/assets/voidexpeditions/textures/gate/'
# The perks that can be bought to start with, in the order of the terminal's ring.
GLYPHS = ['victus', 'praemunio', 'motus', 'aversio', 'terra', 'desiderium', 'ordo', 'potentia', 'volatus', 'auram',
          'vitium', 'cognitio', 'spiritus', 'lux', 'sensus', 'vacuos']


def tinted(name, out, mul):
    im = Image.open(TC + 'blocks/' + name + '.png').convert('RGB')
    im.putdata([tuple(min(255, round(c * m)) for c, m in zip(p, mul)) for p in im.get_flattened_data()])
    im.save(OUT + out + '.png')


os.makedirs(OUT, exist_ok=True)
tinted('obsidiantile', 'obsidian', (1.7, 1.55, 2.0))
tinted('es_1', 'stone', (1.35, 1.35, 1.4))
tinted('es_2', 'stone_dark', (1.2, 1.2, 1.25))
tinted('es_p', 'stone_band', (1.3, 1.3, 1.35))
tinted('es_5', 'stone_swirl', (1.35, 1.35, 1.4))
tinted('crystal', 'energy', (1.0, 1.0, 1.0))

sheet = Image.new('RGBA', (128, 128))
for i, a in enumerate(GLYPHS):
    icon = Image.open(TC + 'aspects/' + a + '.png').convert('RGBA')
    # Hard edges: half see-through pixels would show as a dark rim.
    icon.putdata([(r, g, b, 255) if al > 96 else (0, 0, 0, 0) for r, g, b, al in icon.get_flattened_data()])
    sheet.paste(icon, (i % 4 * 32, i // 4 * 32))
sheet.save(OUT + 'glyphs.png')


# ---------------------------------------------------------------- the blocks the gate is built from (textures/block)
BLOCKS = OUT.replace('textures/gate', 'textures/block')
LIGHT, MIDDLE, DARK = (226, 218, 238), (168, 154, 192), (104, 92, 130)


def pixels(name, mul):
    im = Image.open(TC + 'blocks/' + name + '.png').convert('RGB')
    return [[times(im.getpixel((x, y)), *mul) for x in range(16)] for y in range(16)]


def times(c, *mul):
    mul = mul * 3 if len(mul) == 1 else mul
    return tuple(min(255, int(v * m)) for v, m in zip(c, mul))


def stone():
    return pixels('es_1', (1.45, 1.45, 1.5))


def save(g, name):
    im = Image.new('RGB', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), g[y][x])
    im.save(BLOCKS + name + '.png')


def bevel(g, a, b, light, dark):
    for i in range(a, b + 1):
        g[a][i], g[b][i] = times(g[a][i], light), times(g[b][i], dark)
    for i in range(a, b + 1):
        g[i][a], g[i][b] = times(g[i][a], light), times(g[i][b], dark)


# The frame of both blocks: beams of ancient stone, riveted at the corners.
g = stone()
bevel(g, 0, 15, 1.35, 0.62)
bevel(g, 2, 13, 0.62, 1.3)
for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
    g[y][x] = times(g[y][x], 0.5)
save(g, 'void_gate_frame')

# The sunken panel behind the runes.
save(pixels('obsidiantile', (2.0, 1.8, 2.4)), 'void_gate_panel')

# The energy of the runes: Thaumcraft's crystal in grey with a touch of violet.
save(pixels('crystal', (0.80, 0.74, 0.90)), 'void_gate_core')

# The terminal's top: a small dial of sixteen keys around a crystal.
obsidian = pixels('obsidiantile', (1.8, 1.65, 2.1))
g = stone()
for y in range(16):
    for x in range(16):
        r, a = math.hypot(x - 7.5, y - 7.5), math.atan2(y - 7.5, x - 7.5) / (2 * math.pi) * 16 % 16
        if r <= 2.6:
            g[y][x] = LIGHT if r < 1.2 else MIDDLE
        elif r <= 4.4:
            g[y][x] = times(obsidian[y][x], 0.6)
        elif r < 6.9:
            g[y][x] = times(obsidian[y][x], 1.25) if int(a + 0.5) % 2 else DARK
        elif r < 7.6:
            g[y][x] = times(g[y][x], 1.35)
save(g, 'expedition_terminal_top')
