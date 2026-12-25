"""Builds the icon of the dream journal: the Thaumonomicon in violet leather, with three vis crystals on its cover.

Run from the repository root: python3 tools/gen_dream_journal.py (needs Pillow).
"""
from PIL import Image, ImageDraw

ITEMS = "src/main/resources/assets/thaumcraft/textures/items/"

LEATHER, GOLD = (104, 64, 132), (236, 196, 96)
CRYSTALS = ((11, (255, 255, 126)), (15, (255, 120, 40)), (19, (60, 212, 252)))


def shade(color, factor):
    return tuple(min(255, int(c * factor)) for c in color) + (255,)


book = Image.open(ITEMS + "thaumonomicon.png").convert("RGBA")
px = book.load()
for y in range(book.height):
    for x in range(book.width):
        r, g, b, a = px[x, y]
        if a == 0:
            continue
        light = (r + g + b) / 3
        gilded = r > 150 and g > 100 and b < 130 and 6 <= x <= 24 and 2 <= y <= 23
        ribbon = y >= 25 and x >= 11
        if gilded:
            px[x, y] = shade(GOLD, min(1.2, light / 150))
        elif r > b * 1.35 and not ribbon:
            px[x, y] = shade(LEATHER, min(1.35, light / 68) * 0.85)

draw = ImageDraw.Draw(book)
for x, color in CRYSTALS:
    draw.line((x, 12, x, 17), fill=color)
    draw.line((x + 1, 13, x + 1, 16), fill=shade(color, 0.6))
book.save(ITEMS + "dream_journal.png")
