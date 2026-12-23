"""
Draws the addon's item textures: the void sigil, Thaumcraft's runed tablet with its runes lit violet instead of orange
(it keeps the tablet's animation), and the void shard, a splinter of crystal.

Run from the project root (needs Pillow):  python addons/void-expeditions/tools/gen_item_textures.py
"""
import colorsys, os, shutil
from PIL import Image

TABLET = 'src/main/resources/assets/thaumcraft/textures/items/eldritch_object_2.png'
OUT = 'addons/void-expeditions/src/main/resources/assets/voidexpeditions/textures/item/'

SHARD = """
................
...........##...
..........#ab#..
.........#abc#..
........#abbc#..
.......#aabcd#..
......#aabbcd#..
.....#aabbcd#...
....#aabbccd#...
...#eabbccd#....
...#eebccdd#....
..#eebbcdd#.....
..#ebbcdd#......
..#bccd##.......
...####.........
................
"""
COLORS = {'#': (38, 14, 66), 'a': (240, 214, 255), 'b': (198, 132, 255), 'c': (146, 74, 226), 'd': (92, 38, 160), 'e': (218, 170, 255)}

os.makedirs(OUT, exist_ok=True)
sigil = Image.open(TABLET).convert('RGBA')
for x in range(sigil.width):
    for y in range(sigil.height):
        r, g, b, a = sigil.getpixel((x, y))
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        # The runes are the warm, saturated pixels; the stone is greyish mauve and only cools a little.
        if s > 0.45 and h < 0.18:
            h, s = 0.76 + (h - 0.08) * 0.5, s * 0.8
        else:
            h, s, v = 0.72, min(1, s * 1.1 + 0.08), v * 0.72
        sigil.putpixel((x, y), tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v)) + (a,))
sigil.save(OUT + 'void_sigil.png')
shutil.copyfile(TABLET + '.mcmeta', OUT + 'void_sigil.png.mcmeta')

shard = Image.new('RGBA', (16, 16))
for y, row in enumerate(SHARD.split()):
    for x, c in enumerate(row):
        if c != '.':
            shard.putpixel((x, y), COLORS[c] + (255,))
shard.save(OUT + 'void_shard.png')
