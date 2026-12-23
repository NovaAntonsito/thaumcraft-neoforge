"""Builds gui_essentia_terminal.png, the essentia terminal's screen, from the mod's own block textures.

Run from the repository root: python3 tools/gen_terminal_gui.py (needs Pillow).
"""
from PIL import Image, ImageDraw

TEXTURES = "src/main/resources/assets/thaumcraft/textures/"
W, H = 444, 250
JAR_W, JAR_H, CORK = 92, 122, 15

out = Image.new("RGBA", (512, 512))

# The plate: thaumium, each block at twice its size.
plate = Image.open(TEXTURES + "blocks/metal_thaumium.png").convert("RGBA").resize((32, 32), Image.NEAREST)
screen = Image.new("RGBA", (W, H))
for y in range(0, H, 32):
    for x in range(0, W, 32):
        screen.paste(plate, (x, y))
draw = ImageDraw.Draw(screen)

# The brass border and its corners.
BRASS = ((74, 45, 8), (240, 207, 124), (201, 145, 56), (160, 108, 30), (74, 45, 8))
for i, color in enumerate(BRASS):
    draw.line((0, i, W, i), fill=color)
    draw.line((0, H - 5 + i, W, H - 5 + i), fill=color)
for i, color in enumerate(BRASS):
    draw.line((i, 4, i, H - 5), fill=color)
    draw.line((W - 5 + i, 4, W - 5 + i, H - 5), fill=color)
for x in (0, W - 10):
    for y in (0, H - 10):
        draw.rectangle((x, y, x + 9, y + 9), fill=(217, 164, 65), outline=(74, 45, 8))
        draw.rectangle((x + 3, y + 3, x + 6, y + 6), fill=(122, 77, 16))


def panel(x, y, w, h, alpha=158):
    shade = Image.new("RGBA", (w, h), (10, 6, 12, alpha))
    screen.alpha_composite(shade, (x, y))
    draw.line((x, y, x + w - 1, y), fill=(18, 10, 14))
    draw.line((x, y, x, y + h - 1), fill=(18, 10, 14))
    draw.line((x + w - 1, y + 1, x + w - 1, y + h - 1), fill=(107, 76, 54))
    draw.line((x + 1, y + h - 1, x + w - 1, y + h - 1), fill=(107, 76, 54))


panel(12, 10, 128, 228)  # essences
panel(18, 29, 116, 14)  # search
panel(146, 10, 146, 228, 176)  # the great jar
panel(298, 10, 134, 120)  # fill
panel(298, 136, 134, 102)  # empty
panel(324, 84, 28, 16)  # count
# The pipe above the jar and the brass foot under it.
for i, c in enumerate((85, 85, 74, 66, 58, 50, 42, 42, 42)):
    draw.line((215 + i, 44, 215 + i, 56), fill=(c, c, c + 8))
for x, y, w in ((211, 56, 17), (164, 183, 110)):
    draw.rectangle((x, y, x + w - 1, y + 5), fill=(192, 138, 44), outline=(74, 45, 8))
    draw.line((x + 1, y + 1, x + w - 2, y + 1), fill=(240, 207, 124))
out.paste(screen, (0, 0))

# The great jar, drawn over its essentia.
jar = Image.new("RGBA", (JAR_W, JAR_H))
d = ImageDraw.Draw(jar)
right, bottom = JAR_W - 1, JAR_H - 1
d.rectangle((1, CORK + 1, right - 1, bottom - 1), fill=(150, 175, 205, 34))
d.rectangle((right - 14, CORK + 2, right - 2, bottom - 2), fill=(0, 0, 0, 52))
d.rectangle((2, bottom - 4, right - 15, bottom - 2), fill=(0, 0, 0, 40))
d.rectangle((3, CORK + 3, 9, bottom - 7), fill=(255, 255, 255, 105))
d.line((2, CORK + 1, right - 2, CORK + 1), fill=(255, 255, 255, 80))
OUTLINE = (38, 52, 74, 255)
d.line((2, CORK, right - 2, CORK), fill=OUTLINE)
d.line((2, bottom, right - 2, bottom), fill=OUTLINE)
d.line((0, CORK + 2, 0, bottom - 2), fill=OUTLINE)
d.line((right, CORK + 2, right, bottom - 2), fill=OUTLINE)
for p in ((1, CORK + 1), (right - 1, CORK + 1), (1, bottom - 1), (right - 1, bottom - 1)):
    d.point(p, fill=OUTLINE)
d.rectangle((23, 0, 68, CORK), fill=(84, 58, 36), outline=(44, 29, 18))
d.line((24, 1, 67, 1), fill=(128, 92, 58))
for i in range(1, 10):
    y = bottom - 1 - round((JAR_H - CORK - 4) * i / 10)
    d.line((right - (11 if i % 5 == 0 else 7), y, right - 2, y), fill=(20, 28, 42, 220))
out.paste(jar, (0, 256))

# Its label, and the knob of the slider.
d = ImageDraw.Draw(out)
d.rectangle((96, 256, 125, 285), fill=(234, 217, 164), outline=(138, 106, 52))
d.rectangle((128, 256, 134, 267), fill=(201, 145, 56), outline=(74, 45, 8))
d.line((129, 257, 129, 266), fill=(240, 207, 124))

# The glow behind the jar, white: the screen gives it the color of the essentia.
glow = Image.new("RGBA", (144, 226))
px = glow.load()
for y in range(226):
    for x in range(144):
        r = (((x - 71.5) / 78) ** 2 + ((y - 120) / 100) ** 2) ** 0.5
        px[x, y] = (255, 255, 255, int(70 * max(0.0, 1 - r)))
out.paste(glow, (144, 256))
out.save(TEXTURES + "gui/gui_essentia_terminal.png")
