"""Builds the infusion guide's textures: the cover and pages of its floating book, and the amber seal of its screen.

Run from the repository root: python3 tools/gen_infusion_guide.py (needs Pillow).
"""
import colorsys
import random

from PIL import Image, ImageDraw

TEXTURES = "src/main/resources/assets/thaumcraft/textures/"

# ---- the book, at twice the size of the 64x32 layout of the vanilla book model ----
random.seed(7)
book = Image.new("RGBA", (128, 64))
draw = ImageDraw.Draw(book)

LEATHER, DARK = (122, 26, 20), (78, 14, 12)
BRASS, BRASS_DARK = (217, 164, 65), (140, 92, 28)
PAPER, PAPER_DARK, INK = (236, 220, 184), (206, 184, 140), (96, 66, 44)


def noise(box, color, spread):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = random.randint(-spread, spread)
            book.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in color) + (255,))


def cover(x):
    noise((x, 0, x + 12, 20), LEATHER, 7)
    draw.rectangle((x, 0, x + 11, 19), outline=DARK)
    for cx, sx in ((x, 1), (x + 11, -1)):
        for cy, sy in ((0, 1), (19, -1)):
            draw.line((cx, cy, cx + 2 * sx, cy), fill=BRASS)
            draw.line((cx, cy, cx, cy + 2 * sy), fill=BRASS)
            draw.point((cx + sx, cy + sy), fill=BRASS_DARK)
    draw.ellipse((x + 3, 7, x + 8, 12), outline=BRASS)
    draw.rectangle((x + 5, 9, x + 6, 10), fill=(190, 110, 235))


def page(x, y, w=10, h=16, drawing=False):
    noise((x, y, x + w, y + h), PAPER, 4)
    draw.line((x, y + h - 1, x + w - 1, y + h - 1), fill=PAPER_DARK)
    if drawing:
        # A small altar: the ring of pedestals around the middle one.
        draw.ellipse((x + 1, y + 2, x + 8, y + 9), outline=(150, 40, 30))
        draw.rectangle((x + 4, y + 5, x + 5, y + 6), fill=(120, 50, 170))
        lines = (11, 13)
    else:
        lines = (2, 4, 6, 9, 11, 13)
    for ly in lines:
        for lx in range(x + 1, x + w - 1 - random.randint(0, 3)):
            if random.random() < 0.8:
                draw.point((lx, y + ly), fill=INK)


for x in (0, 12, 32, 44):
    cover(x)
noise((24, 0, 32, 20), DARK, 5)
for x in (0, 24):
    noise((x, 20, x + 24, 38), PAPER_DARK, 8)
    page(x + 2, 22, drawing=x == 0)
    page(x + 14, 22)
page(48, 20)
page(58, 20)
book.save(TEXTURES + "blocks/infusion_guide_book.png")

# ---- the seal of the thaumonomicon's screens, from red to amber ----
seal = Image.open(TEXTURES + "gui/gui_base.png").convert("RGBA")
out = Image.new("RGBA", seal.size)
for y in range(4, 154):
    for x in range(100, 256):
        r, g, b, a = seal.getpixel((x, y))
        if a:
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            r, g, b = (int(c * 255) for c in colorsys.hsv_to_rgb(0.085, min(1.0, s * 0.95), min(1.0, v * 1.15)))
            out.putpixel((x, y), (r, g, b, a))
out.save(TEXTURES + "gui/gui_infusion_guide_seal.png")
