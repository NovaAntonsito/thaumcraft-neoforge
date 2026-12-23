"""Draws the essentia transfuser's textures and writes its models and block states. Needs Pillow."""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/thaumcraftcreate"
IRON = [(38, 38, 42), (52, 52, 57), (66, 66, 72), (84, 84, 91)]
BRASS = [(110, 72, 20), (176, 122, 36), (220, 164, 60), (247, 208, 110)]
COPPER = [(104, 50, 36), (154, 78, 54), (190, 104, 74), (226, 146, 108)]
DARK = (14, 12, 16)


def plate(pal, seed, w=16, h=16):
    """A riveted metal plate: light above and left, dark below and right."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            c = pal[2] if rnd.random() < 0.25 else pal[1]
            if x == 0 or y == 0:
                c = pal[3]
            if x == w - 1 or y == h - 1:
                c = pal[0]
            im.putpixel((x, y), c + (255,))
    return im


def end(pal, port, seed):
    """An end: a plate of 14 pixels with a round port in the middle."""
    im = plate(pal, seed)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        im.putpixel((x, y), pal[3] + (255,))
        im.putpixel((x, y + 1 if y < 8 else y - 1), pal[0] + (255,))
    for y in range(4, 12):
        for x in range(4, 12):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 3 and (x in (4, 11)) and (y in (4, 11)):
                continue
            c = DARK if d < 2 else port[2] if d < 3 else port[3] if x + y < 15 else port[1]
            im.putpixel((x, y), c + (255,))
    return im


def band(pal, trim, seed, arrow_up, lit):
    """The side of an end, in the top four rows: a plate with a lamp that points where the essentia goes."""
    im = Image.new("RGBA", (16, 16))
    im.paste(plate(pal, seed, 16, 4), (0, 0))
    lamp = (120, 255, 214) if lit else tuple(c // 2 for c in trim[0])
    edge = trim[2] if lit else trim[1]
    rows = [(7, 8), (6, 7, 8, 9)] if arrow_up else [(6, 7, 8, 9), (7, 8)]
    for x in range(5, 11):
        for y in (1, 2):
            im.putpixel((x, y), (edge if x in (5, 10) else DARK) + (255,))
    for i, xs in enumerate(rows):
        for x in xs:
            im.putpixel((x, 1 + i), lamp + (255,))
    return im


def glass():
    """The window between the ends, rows 4 to 11: brass posts, clear glass with a glint."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in (2, 13):
            im.putpixel((x, y), BRASS[2 if x == 2 else 1] + (255,))
    for x, y in ((4, 6), (5, 5), (11, 9), (10, 10)):
        im.putpixel((x, y), (176, 200, 204, 255))
    return im


def box(lo, hi, faces):
    return {"from": lo, "to": hi, "faces": faces}


def sides(texture, uv):
    return {d: {"uv": uv, "texture": texture} for d in ("north", "south", "west", "east")}


def model(liquefying):
    essentia = "essentia_band" + ("" if liquefying else "_lit")
    fluid = "fluid_band" + ("_lit" if liquefying else "")
    t = "thaumcraftcreate:block/transfuser/"
    top = sides("#essentia_band", [1, 0, 15, 4])
    top["up"] = {"uv": [1, 1, 15, 15], "texture": "#essentia_end", "cullface": "up"}
    top["down"] = {"uv": [1, 1, 15, 15], "texture": "#essentia_plate"}
    bottom = sides("#fluid_band", [1, 0, 15, 4])
    bottom["down"] = {"uv": [1, 1, 15, 15], "texture": "#fluid_end", "cullface": "down"}
    bottom["up"] = {"uv": [1, 1, 15, 15], "texture": "#fluid_plate"}
    return {
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "textures": {
            "particle": t + "fluid_end",
            "essentia_end": t + "essentia_end", "fluid_end": t + "fluid_end",
            "essentia_plate": t + "essentia_plate", "fluid_plate": t + "fluid_plate",
            "essentia_band": t + essentia, "fluid_band": t + fluid, "glass": t + "glass",
        },
        "elements": [
            box([1, 12, 1], [15, 16, 15], top),
            box([1, 0, 1], [15, 4, 15], bottom),
            box([2, 4, 2], [14, 12, 14], sides("#glass", [2, 4, 14, 12])),
        ],
    }


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def main():
    textures = {
        "essentia_end": end(IRON, BRASS, 1), "fluid_end": end(COPPER, IRON, 2),
        "essentia_plate": plate(IRON, 3), "fluid_plate": plate(COPPER, 4),
        "essentia_band": band(IRON, BRASS, 5, True, False), "essentia_band_lit": band(IRON, BRASS, 5, True, True),
        "fluid_band": band(COPPER, IRON, 6, False, False), "fluid_band_lit": band(COPPER, IRON, 6, False, True),
        "glass": glass(),
    }
    out = ROOT / "textures/block/transfuser"
    out.mkdir(parents=True, exist_ok=True)
    for name, im in textures.items():
        im.save(out / (name + ".png"))
    write(ROOT / "models/block/essentia_transfuser_liquefying.json", model(True))
    write(ROOT / "models/block/essentia_transfuser_precipitating.json", model(False))
    write(ROOT / "models/item/essentia_transfuser.json", {"parent": "thaumcraftcreate:block/essentia_transfuser_liquefying"})
    # The models stand with the essentia end up.
    turns = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}
    write(ROOT / "blockstates/essentia_transfuser.json", {"variants": {
        f"facing={facing},liquefying={str(liq).lower()}":
            {"model": "thaumcraftcreate:block/essentia_transfuser_" + ("liquefying" if liq else "precipitating"), **turn}
        for facing, turn in turns.items() for liq in (True, False)}})


main()
