"""Builds gui_focalmanipulator.png, the focal manipulator's workbench, from the original gui_wandtable textures.

Run from the repository root: python3 tools/gen_focal_gui.py (needs Pillow).
"""
from PIL import Image, ImageDraw, ImageOps

GUI = "src/main/resources/assets/thaumcraft/textures/gui/"
W, H = 456, 262
EDGE = 14

# The metal plate, mirrored so that it repeats without seams.
plate = Image.open(GUI + "gui_wandtable2.png").convert("RGBA").crop((76, 44, 192, 176))
metal = Image.new("RGBA", (W, H))
for row, y in enumerate(range(0, H, plate.height)):
    for col, x in enumerate(range(0, W, plate.width)):
        tile = ImageOps.mirror(plate) if col % 2 else plate
        metal.paste(ImageOps.flip(tile) if row % 2 else tile, (x, y))

# The riveted border: corners as they are, sides repeated.
frame = Image.open(GUI + "gui_wandtable.png").convert("RGBA").crop((7, 7, 225, 225))
size = frame.width
inner = size - 2 * EDGE
border = Image.new("RGBA", (W, H))
for at in range(EDGE, W - EDGE, inner):
    w = min(inner, W - EDGE - at)
    border.paste(frame.crop((EDGE, 0, EDGE + w, EDGE)), (at, 0))
    border.paste(frame.crop((EDGE, size - EDGE, EDGE + w, size)), (at, H - EDGE))
for at in range(EDGE, H - EDGE, inner):
    h = min(inner, H - EDGE - at)
    border.paste(frame.crop((0, EDGE, EDGE, EDGE + h)), (0, at))
    border.paste(frame.crop((size - EDGE, EDGE, size, EDGE + h)), (W - EDGE, at))
for x, sx in ((0, 0), (W - EDGE, size - EDGE)):
    for y, sy in ((0, 0), (H - EDGE, size - EDGE)):
        border.paste(frame.crop((sx, sy, sx + EDGE, sy + EDGE)), (x, y))

bench = Image.new("RGBA", (W, H))
bench.paste(metal.crop((8, 8, W - 8, H - 8)), (8, 8))
bench.alpha_composite(border)

# The sunken panels: focus, name, backpack, list, tree, selected part and costs.
shade = Image.new("RGBA", (W, H))
draw = ImageDraw.Draw(shade)
for x, y, w, h in ((16, 16, 20, 20), (40, 16, 300, 20), (344, 16, 96, 20), (16, 40, 118, 172), (138, 40, 168, 172),
                   (310, 40, 130, 172), (16, 216, 424, 28)):
    draw.rectangle((x, y, x + w - 1, y + h - 1), (8, 12, 13, 184))
    draw.line((x, y + h - 1, x, y, x + w - 1, y), (10, 13, 14, 255))
    draw.line((x, y + h - 1, x + w - 1, y + h - 1, x + w - 1, y), (85, 105, 106, 255))
bench.alpha_composite(shade)

out = Image.new("RGBA", (512, 512))
out.paste(bench, (0, 0))
out.save(GUI + "gui_focalmanipulator.png")
